package com.example.data.ai

import com.example.data.model.CustomAiProvider
import com.example.data.model.ResolvedCustomModelRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class CustomChatMessage(
    val role: String, // "system", "user", "assistant"
    val content: String
)

/**
 * Lightweight, HTTPS-enforced streaming, completion, and live model discovery client for BYOK providers:
 * - Google Gemini REST API (SSE + generateContent + models list)
 * - OpenAI, xAI Grok, Groq, OpenRouter, and custom OpenAI-compatible Chat Completions endpoints
 */
object CustomAiModelClient {

    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val testHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(12, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    fun validateHttpsBaseUrl(rawUrl: String): String {
        val cleaned = rawUrl.trim().trimEnd('/')
        if (cleaned.isEmpty()) {
            throw IllegalArgumentException("Enter a valid HTTPS base URL (e.g., https://api.groq.com/openai/v1).")
        }
        val parsed = cleaned.toHttpUrlOrNull()
            ?: throw IllegalArgumentException("Base URL is not a valid web address.")
        if (!parsed.isHttps) {
            throw IllegalArgumentException("For security, custom endpoints must use https:// so API keys are never sent in cleartext.")
        }
        if (parsed.host.isBlank()) {
            throw IllegalArgumentException("Base URL must include a valid host.")
        }
        return cleaned
    }

    fun validateConfig(config: ResolvedCustomModelRequest) {
        if (config.modelId.isBlank()) {
            throw AiEngineUnavailableException(
                "Choose or enter a model ID for ${config.provider.displayName} in Custom AI Model settings.",
                suggestCustomSetup = true
            )
        }
        if (!config.provider.requiresCustomBaseUrl && config.apiKey.isBlank()) {
            throw AiEngineUnavailableException(
                "Add your ${config.provider.displayName} API key in Settings → AI Reflection Engine → Custom AI Model.",
                suggestCustomSetup = true
            )
        }
        validateHttpsBaseUrl(config.baseUrl)
    }

    /**
     * Fetches the live catalog of selectable models from the provider's /models REST endpoint
     * using the user's API key, prioritizing chat/generation-capable models.
     */
    suspend fun fetchAvailableModels(
        provider: CustomAiProvider,
        baseUrl: String,
        apiKey: String
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        try {
            val cleanBase = validateHttpsBaseUrl(
                if (provider.requiresCustomBaseUrl) baseUrl else provider.defaultBaseUrl
            )
            val cleanKey = apiKey.trim()
            if (!provider.requiresCustomBaseUrl && provider != CustomAiProvider.OPENROUTER && cleanKey.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter your ${provider.displayName} API key first to load available models.")
                )
            }

            val request = if (provider.isGeminiRest) {
                Request.Builder()
                    .url("$cleanBase/models?pageSize=100")
                    .header("x-goog-api-key", cleanKey)
                    .get()
                    .build()
            } else {
                val modelsUrl = when {
                    cleanBase.endsWith("/chat/completions") ->
                        cleanBase.removeSuffix("/chat/completions") + "/models"
                    cleanBase.endsWith("/models") -> cleanBase
                    else -> "$cleanBase/models"
                }
                val builder = Request.Builder()
                    .url(modelsUrl)
                    .get()
                if (cleanKey.isNotEmpty()) {
                    builder.header("Authorization", "Bearer $cleanKey")
                }
                if (provider == CustomAiProvider.OPENROUTER) {
                    builder.header("HTTP-Referer", "https://sonder.app")
                    builder.header("X-Title", "Sonder")
                }
                builder.build()
            }

            testHttpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(formatHttpError(provider, response.code, rawBody))
                    )
                }
                val parsed = if (provider.isGeminiRest) {
                    parseGeminiModelList(rawBody)
                } else {
                    parseOpenAiModelList(rawBody, provider)
                }
                if (parsed.isEmpty()) {
                    Result.failure(IllegalStateException("No compatible chat models were returned by ${provider.displayName}."))
                } else {
                    Result.success(parsed)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseGeminiModelList(rawJson: String): List<String> = runCatching {
        val obj = JSONObject(rawJson)
        val models = obj.optJSONArray("models") ?: return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until models.length()) {
            val item = models.optJSONObject(i) ?: continue
            val name = item.optString("name").removePrefix("models/").trim()
            if (name.isBlank()) continue
            val methods = item.optJSONArray("supportedGenerationMethods")
            var supportsGenerate = methods == null
            if (methods != null) {
                for (m in 0 until methods.length()) {
                    if (methods.optString(m) == "generateContent") {
                        supportsGenerate = true
                        break
                    }
                }
            }
            if (supportsGenerate && !name.contains("embedding", ignoreCase = true) &&
                !name.contains("aqa", ignoreCase = true) &&
                !name.contains("imagen", ignoreCase = true) &&
                !name.contains("veo", ignoreCase = true)
            ) {
                result.add(name)
            }
        }
        result.distinct().sortedDescending()
    }.getOrDefault(emptyList())

    private fun parseOpenAiModelList(rawJson: String, provider: CustomAiProvider): List<String> = runCatching {
        val obj = JSONObject(rawJson)
        val data = obj.optJSONArray("data") ?: return emptyList()
        val result = mutableListOf<String>()
        val excludedKeywords = listOf(
            "embedding", "whisper", "tts", "dall-e", "moderation", "audio-preview",
            "realtime", "transcribe", "image-1", "sora", "babbage", "davinci"
        )
        for (i in 0 until data.length()) {
            val item = data.optJSONObject(i) ?: continue
            val id = item.optString("id").trim()
            if (id.isBlank()) continue
            val lower = id.lowercase()
            if (provider == CustomAiProvider.OPENAI && excludedKeywords.any { it in lower }) continue
            if (provider == CustomAiProvider.GROQ && (lower.contains("whisper") || lower.contains("playai-tts"))) continue
            result.add(id)
        }
        val distinct = result.distinct()
        if (provider == CustomAiProvider.OPENROUTER) {
            // Surface free & popular chat models cleanly first
            val freeModels = distinct.filter { it.endsWith(":free") }.sorted()
            val otherModels = distinct.filterNot { it.endsWith(":free") }.sorted()
            (freeModels + otherModels).take(120)
        } else {
            distinct.sorted()
        }
    }.getOrDefault(emptyList())

    fun streamChat(
        config: ResolvedCustomModelRequest,
        systemPrompt: String,
        messages: List<CustomChatMessage>
    ): Flow<String> = flow {
        validateConfig(config)
        val request = if (config.provider.isGeminiRest) {
            buildGeminiRequest(
                config = config,
                systemPrompt = systemPrompt,
                messages = messages,
                streaming = true,
                expectJson = false
            )
        } else {
            buildOpenAiCompatibleRequest(
                config = config,
                systemPrompt = systemPrompt,
                messages = messages,
                streaming = true,
                expectJson = false
            )
        }

        val call = httpClient.newCall(request)
        call.execute().use { response ->
            if (!response.isSuccessful) {
                val errBody = runCatching { response.body?.string().orEmpty() }.getOrDefault("")
                throw IllegalStateException(formatHttpError(config.provider, response.code, errBody))
            }
            val contentType = response.header("Content-Type").orEmpty().lowercase()
            val body = response.body ?: throw IllegalStateException("Empty response from ${config.provider.displayName}.")

            // Fallback gracefully if a provider ignores stream=true and returns plain application/json
            if (contentType.contains("application/json") && !contentType.contains("event-stream")) {
                val raw = body.string()
                val text = if (config.provider.isGeminiRest) {
                    extractGeminiNonStreamingText(raw, allowReasoningFallback = false)
                } else {
                    extractOpenAiNonStreamingText(raw, allowReasoningFallback = false)
                }
                if (text.isBlank()) {
                    throw IllegalStateException("${config.provider.displayName} returned an empty response.")
                }
                emit(text)
                return@use
            }

            val accumulated = StringBuilder()
            val rawLines = StringBuilder()
            val reader = BufferedReader(InputStreamReader(body.byteStream(), Charsets.UTF_8))
            reader.useLines { lines ->
                for (rawLine in lines) {
                    currentCoroutineContext().ensureActive()
                    val line = rawLine.trim()
                    if (line.isEmpty()) continue
                    if (rawLines.length < 16_000) rawLines.appendLine(line)
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data.isEmpty() || data == "[DONE]") continue
                    val delta = if (config.provider.isGeminiRest) {
                        extractGeminiDelta(data)
                    } else {
                        extractOpenAiDelta(data)
                    }
                    if (delta.isNotEmpty()) {
                        accumulated.append(delta)
                        emit(accumulated.toString())
                    }
                }
            }
            if (accumulated.isBlank()) {
                // Attempt parsing raw payload in case the endpoint sent non-SSE JSON
                val fallback = rawLines.toString().trim()
                val recovered = if (fallback.startsWith("{")) {
                    if (config.provider.isGeminiRest) {
                        extractGeminiNonStreamingText(fallback, allowReasoningFallback = false)
                    } else {
                        extractOpenAiNonStreamingText(fallback, allowReasoningFallback = false)
                    }
                } else ""
                if (recovered.isNotBlank()) {
                    emit(recovered)
                } else {
                    throw IllegalStateException("${config.provider.displayName} returned an empty response. Try another model or check your key quota.")
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun completeText(
        config: ResolvedCustomModelRequest,
        systemPrompt: String,
        messages: List<CustomChatMessage>,
        expectJson: Boolean = false,
        maxTokens: Int? = null,
        useTestClient: Boolean = false,
        allowReasoningFallback: Boolean = false
    ): String = withContext(Dispatchers.IO) {
        validateConfig(config)
        val request = if (config.provider.isGeminiRest) {
            buildGeminiRequest(
                config = config,
                systemPrompt = systemPrompt,
                messages = messages,
                streaming = false,
                expectJson = expectJson,
                maxTokens = maxTokens
            )
        } else {
            buildOpenAiCompatibleRequest(
                config = config,
                systemPrompt = systemPrompt,
                messages = messages,
                streaming = false,
                expectJson = expectJson,
                maxTokens = maxTokens
            )
        }

        val client = if (useTestClient) testHttpClient else httpClient
        client.newCall(request).execute().use { response ->
            val rawBody = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException(formatHttpError(config.provider, response.code, rawBody))
            }
            val text = if (config.provider.isGeminiRest) {
                extractGeminiNonStreamingText(rawBody, allowReasoningFallback = allowReasoningFallback)
            } else {
                extractOpenAiNonStreamingText(rawBody, allowReasoningFallback = allowReasoningFallback)
            }
            if (text.isBlank()) {
                val diagnostic = extractEmptyResponseReason(rawBody, config.provider.isGeminiRest)
                throw IllegalStateException(
                    diagnostic ?: "${config.provider.displayName} (${config.modelId}) returned no visible text. Try selecting a chat model from the list."
                )
            }
            text
        }
    }

    /**
     * Tests connectivity cleanly without starving modern thinking/reasoning models of output tokens.
     * Deliberately omits tiny max_tokens caps (which caused reasoning models to spend all tokens
     * on internal thoughts and emit an empty text field) and handles reasoning/guard models gracefully.
     */
    suspend fun testConnection(config: ResolvedCustomModelRequest): Result<String> {
        return try {
            val started = System.currentTimeMillis()
            val reply = completeText(
                config = config,
                systemPrompt = "You are a concise connection check.",
                messages = listOf(CustomChatMessage("user", "Say OK.")),
                expectJson = false,
                maxTokens = null,
                useTestClient = true,
                allowReasoningFallback = true
            )
            val elapsedMs = (System.currentTimeMillis() - started).coerceAtLeast(1L)
            val preview = reply.replace("\n", " ").trim().take(40)
            Result.success("Connected to ${config.provider.displayName} (${config.modelId}) in ${elapsedMs}ms · \"$preview\"")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildGeminiRequest(
        config: ResolvedCustomModelRequest,
        systemPrompt: String,
        messages: List<CustomChatMessage>,
        streaming: Boolean,
        expectJson: Boolean,
        maxTokens: Int? = null
    ): Request {
        val base = validateHttpsBaseUrl(config.baseUrl)
        val cleanModel = config.modelId.trim().removePrefix("models/")
        val encodedModel = URLEncoder.encode(cleanModel, "UTF-8")
        val action = if (streaming) "streamGenerateContent?alt=sse" else "generateContent"
        val url = "$base/models/$encodedModel:$action"

        val contents = JSONArray()
        messages.forEach { msg ->
            val role = if (msg.role == "assistant") "model" else "user"
            contents.put(
                JSONObject().apply {
                    put("role", role)
                    put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", msg.content))
                    )
                }
            )
        }

        val genConfig = JSONObject().apply {
            if (expectJson) put("responseMimeType", "application/json")
            if (maxTokens != null) put("maxOutputTokens", maxTokens)
        }

        val bodyObj = JSONObject().apply {
            if (systemPrompt.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemPrompt))
                    )
                )
            }
            put("contents", contents)
            if (genConfig.length() > 0) {
                put("generationConfig", genConfig)
            }
        }

        return Request.Builder()
            .url(url)
            .header("x-goog-api-key", config.apiKey.trim())
            .header("Content-Type", "application/json")
            .post(bodyObj.toString().toRequestBody(JSON_MEDIA))
            .build()
    }

    private fun buildOpenAiCompatibleRequest(
        config: ResolvedCustomModelRequest,
        systemPrompt: String,
        messages: List<CustomChatMessage>,
        streaming: Boolean,
        expectJson: Boolean,
        maxTokens: Int? = null
    ): Request {
        val base = validateHttpsBaseUrl(config.baseUrl)
        val url = if (base.endsWith("/chat/completions")) {
            base
        } else {
            "$base/chat/completions"
        }

        val msgArray = JSONArray()
        if (systemPrompt.isNotBlank()) {
            msgArray.put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                }
            )
        }
        messages.forEach { msg ->
            val role = when (msg.role) {
                "assistant", "model" -> "assistant"
                "system" -> "system"
                else -> "user"
            }
            msgArray.put(
                JSONObject().apply {
                    put("role", role)
                    put("content", msg.content)
                }
            )
        }

        val bodyObj = JSONObject().apply {
            put("model", config.modelId.trim())
            put("messages", msgArray)
            put("stream", streaming)
            if (maxTokens != null) {
                // Newer OpenAI models use max_completion_tokens; others use max_tokens
                if (config.provider == CustomAiProvider.OPENAI) {
                    put("max_completion_tokens", maxTokens)
                } else {
                    put("max_tokens", maxTokens)
                }
            }
            if (expectJson && (
                    config.provider == CustomAiProvider.OPENAI ||
                        config.provider == CustomAiProvider.GROK ||
                        config.provider == CustomAiProvider.GROQ
                    )
            ) {
                put("response_format", JSONObject().put("type", "json_object"))
            }
        }

        val builder = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(bodyObj.toString().toRequestBody(JSON_MEDIA))

        if (config.apiKey.isNotBlank()) {
            builder.header("Authorization", "Bearer ${config.apiKey.trim()}")
        }
        if (config.provider == CustomAiProvider.OPENROUTER) {
            builder.header("HTTP-Referer", "https://sonder.app")
            builder.header("X-Title", "Sonder")
        }
        return builder.build()
    }

    private fun extractContentField(rawValue: Any?): String {
        return when (rawValue) {
            null, JSONObject.NULL -> ""
            is String -> rawValue
            is JSONArray -> buildString {
                for (i in 0 until rawValue.length()) {
                    val part = rawValue.opt(i)
                    when (part) {
                        is String -> append(part)
                        is JSONObject -> {
                            val text = part.optString("text").ifEmpty { part.optString("content") }
                            if (text.isNotEmpty()) append(text)
                        }
                    }
                }
            }
            else -> ""
        }
    }

    private fun extractOpenAiDelta(jsonStr: String): String = runCatching {
        val obj = JSONObject(jsonStr)
        val choices = obj.optJSONArray("choices") ?: return ""
        if (choices.length() == 0) return ""
        val first = choices.optJSONObject(0) ?: return ""
        val delta = first.optJSONObject("delta")
        val deltaContent = extractContentField(delta?.opt("content"))
        if (deltaContent.isNotEmpty()) return deltaContent
        // Some providers emit complete message in final chunk
        val message = first.optJSONObject("message")
        extractContentField(message?.opt("content"))
    }.getOrDefault("")

    private fun extractOpenAiNonStreamingText(
        jsonStr: String,
        allowReasoningFallback: Boolean
    ): String = runCatching {
        val obj = JSONObject(jsonStr)
        // Standard Chat Completions format
        val choices = obj.optJSONArray("choices")
        if (choices != null && choices.length() > 0) {
            val first = choices.optJSONObject(0)
            val msg = first?.optJSONObject("message")
            val content = extractContentField(msg?.opt("content")).trim()
            if (content.isNotEmpty()) return content

            // Legacy text completion fallback
            val choiceText = first?.optString("text").orEmpty().trim()
            if (choiceText.isNotEmpty()) return choiceText

            // Reasoning/thinking-only fallback during connection checks
            if (allowReasoningFallback && msg != null) {
                val reasoning = msg.optString("reasoning_content").ifBlank {
                    msg.optString("reasoning")
                }.trim()
                if (reasoning.isNotEmpty()) return reasoning
            }
        }
        // OpenAI Responses API style fallback (output_text)
        val outputText = obj.optString("output_text").trim()
        if (outputText.isNotEmpty()) return outputText

        ""
    }.getOrDefault("")

    private fun extractGeminiDelta(jsonStr: String): String =
        extractGeminiNonStreamingText(jsonStr, allowReasoningFallback = false)

    private fun extractGeminiNonStreamingText(
        jsonStr: String,
        allowReasoningFallback: Boolean
    ): String = runCatching {
        val obj = JSONObject(jsonStr)
        val candidates = obj.optJSONArray("candidates") ?: return ""
        if (candidates.length() == 0) return ""
        val content = candidates.optJSONObject(0)?.optJSONObject("content") ?: return ""
        val parts = content.optJSONArray("parts") ?: return ""

        val visible = StringBuilder()
        val thoughts = StringBuilder()
        for (i in 0 until parts.length()) {
            val part = parts.optJSONObject(i) ?: continue
            val partText = part.optString("text").orEmpty()
            if (partText.isEmpty()) continue
            if (part.optBoolean("thought", false)) {
                thoughts.append(partText)
            } else {
                visible.append(partText)
            }
        }
        val visibleStr = visible.toString()
        if (visibleStr.isNotBlank()) return visibleStr
        if (allowReasoningFallback && thoughts.isNotBlank()) return thoughts.toString().trim()
        ""
    }.getOrDefault("")

    private fun extractEmptyResponseReason(rawBody: String, isGemini: Boolean): String? = runCatching {
        val obj = JSONObject(rawBody)
        if (isGemini) {
            val blockReason = obj.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
            if (blockReason.isNotBlank()) {
                return "Gemini blocked the request ($blockReason)."
            }
            val finishReason = obj.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optString("finishReason")
                .orEmpty()
            if (finishReason.isNotBlank() && finishReason != "STOP") {
                return "Gemini stopped early ($finishReason) without returning text. Try another model."
            }
        } else {
            val errMsg = obj.optJSONObject("error")?.optString("message").orEmpty()
            if (errMsg.isNotBlank()) return errMsg.take(180)
            val finishReason = obj.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optString("finish_reason")
                .orEmpty()
            if (finishReason == "length") {
                return "Model reached its token limit before replying. Try selecting a different model."
            }
        }
        null
    }.getOrNull()

    private fun formatHttpError(provider: CustomAiProvider, code: Int, rawBody: String): String {
        val parsedDetail = runCatching {
            val obj = JSONObject(rawBody)
            obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()

        return when (code) {
            401, 403 -> "${provider.displayName} rejected the API key ($code). Double-check your key."
            404 -> "${provider.displayName} couldn't find that model or endpoint (404). Verify the Model ID and Base URL."
            429 -> "${provider.displayName} rate limit or quota reached (429). Try again shortly or switch models."
            else -> parsedDetail?.let { "${provider.displayName} error ($code): ${it.take(160)}" }
                ?: "${provider.displayName} request failed (HTTP $code)."
        }
    }
}
