package com.example.data.backup

import com.example.data.local.PreferencesRepository
import com.example.data.local.SonderDao
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.data.model.AiEngineSource
import com.example.data.model.AssessmentType
import com.example.data.model.BackupEnvelopeHeader
import com.example.data.model.BackupRestoreConflictMode
import com.example.data.model.CustomAiProvider
import com.example.data.model.CustomItem
import com.example.data.model.CustomItemType
import com.example.data.model.DailyEntry
import com.example.data.model.JournalChatMessage
import com.example.data.model.JournalEntry
import com.example.data.model.JournalPromptResponse
import com.example.data.model.JournalStyle
import com.example.data.model.TemperatureCheck
import com.example.data.model.WellnessAssessment
import com.example.data.security.EncryptedPayloadBlob
import com.example.data.security.KeyCryptoManager
import org.json.JSONArray
import org.json.JSONObject

data class BackupRestoreSummary(
    val checkInsRestored: Int,
    val dailyEntriesRestored: Int,
    val journalEntriesRestored: Int,
    val chatMessagesRestored: Int,
    val assessmentsRestored: Int,
    val customItemsRestored: Int,
    val apiKeysRestored: Int,
    val preferencesRestored: Boolean
) {
    val totalRecords: Int
        get() = checkInsRestored + dailyEntriesRestored + journalEntriesRestored +
            chatMessagesRestored + assessmentsRestored + customItemsRestored
}

/**
 * Unified local Backup & Restore engine for Sonder v0.0.5:
 * - Exports all Room data (temperature checks, daily entries, multi-style journal entries,
 *   journal conversations, PHQ-9/GAD-7 screenings, custom items), all user preferences,
 *   and (only if explicitly opted in) BYOK API keys.
 * - Supports both Unencrypted JSON and PBKDF2-HMAC-SHA256 + AES-256-GCM Encrypted backup files (.sonderbackup).
 * - Restores v2 (.sonderbackup), legacy v1 (.sonderbackup), and legacy .sonderkeys files seamlessly.
 */
object BackupManager {

    private const val FORMAT_FULL_BACKUP = "sonder_full_backup"
    private const val FORMAT_LEGACY_KEYS = "sonder_encrypted_key_vault"
    private const val CURRENT_VERSION = 2

    suspend fun createBackupJson(
        dao: SonderDao,
        prefsRepository: PreferencesRepository,
        encrypted: Boolean,
        passphrase: String?,
        includeApiKeys: Boolean
    ): String {
        val checkIns = dao.getAllCheckIns().map { it.toDomain() }
        val dailyEntries = dao.getAllDailyEntries().map { it.toDomain() }
        val journalEntries = dao.getAllJournalEntries().map { it.toDomain() }
        val chatMessages = dao.getAllChatMessages().map { it.toDomain() }
        val assessments = dao.getAllAssessments().map { it.toDomain() }
        val customItems = dao.getAllCustomItems().map { it.toDomain() }
        val prefsJson = prefsRepository.exportPreferencesForBackup(includeApiKeys = includeApiKeys)

        val innerPayload = JSONObject().apply {
            put("includesApiKeys", includeApiKeys)
            put("preferences", prefsJson)
            put("checkIns", JSONArray().apply {
                checkIns.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("dateKey", c.dateKey)
                        put("moodLevel", c.moodLevel)
                        put("temperature", c.temperature)
                        put("feelings", JSONArray(c.feelings))
                        put("factors", JSONArray(c.factors))
                        put("note", c.note)
                        put("loggedAtMillis", c.loggedAtMillis)
                    })
                }
            })
            put("dailyEntries", JSONArray().apply {
                dailyEntries.forEach { d ->
                    put(JSONObject().apply {
                        put("dateKey", d.dateKey)
                        put("overallMoodLevel", d.overallMoodLevel)
                        put("overallFeelings", JSONArray(d.overallFeelings))
                        put("factors", JSONArray(d.factors))
                        put("reflectionNote", d.reflectionNote)
                        put("aiSummary", d.aiSummary)
                        put("createdAtMillis", d.createdAtMillis)
                        put("updatedAtMillis", d.updatedAtMillis)
                    })
                }
            })
            put("journalEntries", JSONArray().apply {
                journalEntries.forEach { j ->
                    put(JSONObject().apply {
                        put("id", j.id)
                        put("dateKey", j.dateKey)
                        put("style", j.style.name)
                        put("title", j.title)
                        put("bodyText", j.bodyText)
                        put("promptResponses", JSONArray().apply {
                            j.promptResponses.forEach { pr ->
                                put(JSONObject().apply {
                                    put("promptId", pr.promptId)
                                    put("category", pr.category)
                                    put("promptText", pr.promptText)
                                    put("answerText", pr.answerText)
                                })
                            }
                        })
                        put("createdAtMillis", j.createdAtMillis)
                        put("updatedAtMillis", j.updatedAtMillis)
                    })
                }
            })
            put("chatMessages", JSONArray().apply {
                chatMessages.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("entryId", m.entryId)
                        put("dateKey", m.dateKey)
                        put("role", m.role)
                        put("engineSource", m.engineSource.name)
                        if (m.modelLabel.isNotBlank()) put("modelLabel", m.modelLabel)
                        put("text", m.text)
                        put("createdAtMillis", m.createdAtMillis)
                    })
                }
            })
            put("assessments", JSONArray().apply {
                assessments.forEach { a ->
                    put(JSONObject().apply {
                        put("id", a.id)
                        put("type", a.type.name)
                        put("answers", JSONArray(a.answers))
                        if (a.difficultyAnswer != null) put("difficultyAnswer", a.difficultyAnswer)
                        put("totalScore", a.totalScore)
                        put("severityBand", a.severityBand)
                        put("completedAtMillis", a.completedAtMillis)
                    })
                }
            })
            put("customItems", JSONArray().apply {
                customItems.forEach { item ->
                    put(JSONObject().apply {
                        put("id", item.id)
                        put("itemType", item.itemType.name)
                        put("name", item.name)
                        put("definition", item.definition)
                        put("createdAtMillis", item.createdAtMillis)
                    })
                }
            })
        }

        val countsObj = JSONObject().apply {
            put("checkIns", checkIns.size)
            put("dailyEntries", dailyEntries.size)
            put("journalEntries", journalEntries.size)
            put("chatMessages", chatMessages.size)
            put("assessments", assessments.size)
            put("customItems", customItems.size)
        }

        val envelope = JSONObject().apply {
            put("app", "Sonder")
            put("format", FORMAT_FULL_BACKUP)
            put("version", CURRENT_VERSION)
            put("encrypted", encrypted)
            put("includesApiKeys", includeApiKeys)
            put("createdAtMillis", System.currentTimeMillis())
            put("counts", countsObj)
            if (encrypted) {
                val pass = passphrase?.trim().orEmpty()
                val blob = KeyCryptoManager.encryptTextWithPassphrase(innerPayload.toString(), pass)
                put("saltBase64", blob.saltBase64)
                put("ivBase64", blob.ivBase64)
                put("ciphertextBase64", blob.ciphertextBase64)
            } else {
                put("payload", innerPayload)
            }
        }
        return envelope.toString(2)
    }

    fun inspectBackupHeader(rawJson: String): BackupEnvelopeHeader {
        val root = runCatching { JSONObject(rawJson) }
            .getOrElse { throw IllegalArgumentException("Selected file is not a valid JSON backup.") }
        val format = root.optString("format")
        return when (format) {
            FORMAT_FULL_BACKUP -> {
                val counts = root.optJSONObject("counts")
                val payload = root.optJSONObject("payload")
                BackupEnvelopeHeader(
                    version = root.optInt("version", 1),
                    encrypted = root.optBoolean("encrypted", false),
                    includesApiKeys = root.optBoolean("includesApiKeys", false),
                    createdAtMillis = root.optLong("createdAtMillis", System.currentTimeMillis()),
                    checkInsCount = counts?.optInt("checkIns")
                        ?: payload?.optJSONArray("checkIns")?.length() ?: 0,
                    dailyEntriesCount = counts?.optInt("dailyEntries")
                        ?: payload?.optJSONArray("dailyEntries")?.length() ?: 0,
                    journalEntriesCount = counts?.optInt("journalEntries")
                        ?: payload?.optJSONArray("journalEntries")?.length() ?: 0,
                    chatMessagesCount = counts?.optInt("chatMessages")
                        ?: payload?.optJSONArray("chatMessages")?.length() ?: 0,
                    assessmentsCount = counts?.optInt("assessments")
                        ?: payload?.optJSONArray("assessments")?.length() ?: 0,
                    customItemsCount = counts?.optInt("customItems")
                        ?: payload?.optJSONArray("customItems")?.length() ?: 0
                )
            }
            FORMAT_LEGACY_KEYS -> {
                BackupEnvelopeHeader(
                    version = root.optInt("version", 1),
                    encrypted = true,
                    includesApiKeys = true,
                    createdAtMillis = root.optLong("updatedAtMillis", System.currentTimeMillis()),
                    checkInsCount = 0,
                    dailyEntriesCount = 0,
                    journalEntriesCount = 0,
                    chatMessagesCount = 0,
                    assessmentsCount = 0,
                    customItemsCount = 0
                )
            }
            else -> throw IllegalArgumentException("Selected file is not a valid Sonder backup file.")
        }
    }

    suspend fun restoreBackup(
        rawJson: String,
        passphrase: String?,
        conflictMode: BackupRestoreConflictMode,
        dao: SonderDao,
        prefsRepository: PreferencesRepository
    ): BackupRestoreSummary {
        val root = JSONObject(rawJson)
        val format = root.optString("format")

        if (format == FORMAT_LEGACY_KEYS) {
            val blob = EncryptedPayloadBlob(
                saltBase64 = root.optString("saltBase64"),
                ivBase64 = root.optString("ivBase64"),
                ciphertextBase64 = root.optString("ciphertextBase64")
            )
            val plaintext = KeyCryptoManager.decryptTextWithPassphrase(blob, passphrase.orEmpty())
            val legacyRoot = JSONObject(plaintext)
            val providersObj = legacyRoot.optJSONObject("providers") ?: JSONObject()
            val mappedPrefs = JSONObject().apply {
                put("activeCustomProvider", legacyRoot.optString("activeProvider", CustomAiProvider.GEMINI.name))
                put("customProviders", providersObj)
            }
            val keysRestored = prefsRepository.restorePreferencesFromBackup(
                prefsObj = mappedPrefs,
                replaceAll = false
            )
            return BackupRestoreSummary(
                checkInsRestored = 0,
                dailyEntriesRestored = 0,
                journalEntriesRestored = 0,
                chatMessagesRestored = 0,
                assessmentsRestored = 0,
                customItemsRestored = 0,
                apiKeysRestored = keysRestored,
                preferencesRestored = true
            )
        }

        require(format == FORMAT_FULL_BACKUP) {
            "Selected file is not a recognized Sonder backup."
        }

        val encrypted = root.optBoolean("encrypted", false)
        val payloadObj: JSONObject = if (encrypted) {
            val salt = root.optString("saltBase64")
            val iv = root.optString("ivBase64")
            val ct = root.optString("ciphertextBase64")
            require(salt.isNotBlank() && iv.isNotBlank() && ct.isNotBlank()) {
                "Encrypted backup file is missing required cryptographic fields."
            }
            val decrypted = KeyCryptoManager.decryptTextWithPassphrase(
                EncryptedPayloadBlob(salt, iv, ct),
                passphrase.orEmpty()
            )
            JSONObject(decrypted)
        } else {
            root.optJSONObject("payload")
                ?: throw IllegalArgumentException("Unencrypted backup file is missing its data payload.")
        }

        val replaceAll = conflictMode == BackupRestoreConflictMode.REPLACE_ALL
        if (replaceAll) {
            dao.clearAllCheckIns()
            dao.clearAllDailyEntries()
            dao.clearAllJournalEntries()
            dao.clearAllChatMessages()
            dao.clearAllAssessments()
            dao.clearAllCustomItems()
        }

        var checkInsCount = 0
        payloadObj.optJSONArray("checkIns")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val dateKey = o.optString("dateKey").trim()
                if (id.isBlank() || dateKey.isBlank()) continue
                val item = TemperatureCheck(
                    id = id,
                    dateKey = dateKey,
                    moodLevel = o.optInt("moodLevel", 3).coerceIn(1, 5),
                    temperature = o.optInt("temperature", 5).coerceIn(1, 10),
                    feelings = o.optJSONArray("feelings").toStrings(),
                    factors = o.optJSONArray("factors").toStrings(),
                    note = o.optString("note"),
                    loggedAtMillis = o.optLong("loggedAtMillis", System.currentTimeMillis())
                )
                dao.upsertCheckIn(item.toEntity())
                checkInsCount++
            }
        }

        var dailyEntriesCount = 0
        payloadObj.optJSONArray("dailyEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val dateKey = o.optString("dateKey").trim()
                if (dateKey.isBlank()) continue
                val item = DailyEntry(
                    dateKey = dateKey,
                    overallMoodLevel = o.optInt("overallMoodLevel", 3).coerceIn(1, 5),
                    overallFeelings = o.optJSONArray("overallFeelings").toStrings(),
                    factors = o.optJSONArray("factors").toStrings(),
                    reflectionNote = o.optString("reflectionNote"),
                    aiSummary = o.optString("aiSummary"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
                dao.upsertDailyEntry(item.toEntity())
                dailyEntriesCount++
            }
        }

        var journalEntriesCount = 0
        val knownEntryIds = mutableSetOf<String>()
        payloadObj.optJSONArray("journalEntries")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val dateKey = o.optString("dateKey").trim()
                if (id.isBlank() || dateKey.isBlank()) continue
                val prompts = buildList {
                    val pArr = o.optJSONArray("promptResponses")
                    if (pArr != null) {
                        for (j in 0 until pArr.length()) {
                            val po = pArr.optJSONObject(j) ?: continue
                            val pText = po.optString("promptText").trim()
                            if (pText.isBlank()) continue
                            add(
                                JournalPromptResponse(
                                    promptId = po.optString("promptId").ifBlank { "p_$j" },
                                    category = po.optString("category"),
                                    promptText = pText,
                                    answerText = po.optString("answerText")
                                )
                            )
                        }
                    }
                }
                val item = JournalEntry(
                    id = id,
                    dateKey = dateKey,
                    style = JournalStyle.fromName(o.optString("style")),
                    title = o.optString("title"),
                    bodyText = o.optString("bodyText"),
                    promptResponses = prompts,
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis()),
                    updatedAtMillis = o.optLong("updatedAtMillis", System.currentTimeMillis())
                )
                dao.upsertJournalEntry(item.toEntity())
                knownEntryIds.add(id)
                journalEntriesCount++
            }
        }

        var chatMessagesCount = 0
        val legacyMessagesByDate = mutableMapOf<String, MutableList<JournalChatMessage>>()
        payloadObj.optJSONArray("chatMessages")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val dateKey = o.optString("dateKey").trim()
                if (id.isBlank() || dateKey.isBlank()) continue
                val rawEntryId = o.optString("entryId").trim()
                val resolvedEntryId = if (rawEntryId.isNotBlank() && rawEntryId in knownEntryIds) {
                    rawEntryId
                } else if (rawEntryId.isNotBlank() && dao.getJournalEntry(rawEntryId) != null) {
                    knownEntryIds.add(rawEntryId)
                    rawEntryId
                } else {
                    "je_legacy_$dateKey"
                }
                val item = JournalChatMessage(
                    id = id,
                    entryId = resolvedEntryId,
                    dateKey = dateKey,
                    role = o.optString("role", "user"),
                    engineSource = AiEngineSource.fromName(o.optString("engineSource")),
                    modelLabel = o.optString("modelLabel"),
                    text = o.optString("text"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                dao.upsertChatMessage(item.toEntity())
                chatMessagesCount++
                if (resolvedEntryId !in knownEntryIds) {
                    legacyMessagesByDate.getOrPut(dateKey) { mutableListOf() }.add(item)
                }
            }
        }

        // Synthesize parent CONVERSATIONAL journal entries for any v1 legacy chat threads
        legacyMessagesByDate.forEach { (dateKey, msgs) ->
            val legacyId = "je_legacy_$dateKey"
            if (legacyId !in knownEntryIds && dao.getJournalEntry(legacyId) == null) {
                val firstAt = msgs.minOfOrNull { it.createdAtMillis } ?: System.currentTimeMillis()
                val lastAt = msgs.maxOfOrNull { it.createdAtMillis } ?: firstAt
                val synthetic = JournalEntry(
                    id = legacyId,
                    dateKey = dateKey,
                    style = JournalStyle.CONVERSATIONAL,
                    title = "Guided Reflection",
                    bodyText = "",
                    promptResponses = emptyList(),
                    createdAtMillis = firstAt,
                    updatedAtMillis = lastAt
                )
                dao.upsertJournalEntry(synthetic.toEntity())
                knownEntryIds.add(legacyId)
                journalEntriesCount++
            }
        }

        var assessmentsCount = 0
        payloadObj.optJSONArray("assessments")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                if (id.isBlank()) continue
                val item = WellnessAssessment(
                    id = id,
                    type = AssessmentType.fromName(o.optString("type")),
                    answers = o.optJSONArray("answers").toInts(),
                    difficultyAnswer = if (o.has("difficultyAnswer") && !o.isNull("difficultyAnswer")) {
                        o.optInt("difficultyAnswer")
                    } else null,
                    totalScore = o.optInt("totalScore", 0),
                    severityBand = o.optString("severityBand"),
                    completedAtMillis = o.optLong("completedAtMillis", System.currentTimeMillis())
                )
                dao.upsertAssessment(item.toEntity())
                assessmentsCount++
            }
        }

        var customItemsCount = 0
        payloadObj.optJSONArray("customItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val name = o.optString("name").trim()
                if (id.isBlank() || name.isBlank()) continue
                val item = CustomItem(
                    id = id,
                    itemType = CustomItemType.fromName(o.optString("itemType")),
                    name = name,
                    definition = o.optString("definition"),
                    createdAtMillis = o.optLong("createdAtMillis", System.currentTimeMillis())
                )
                dao.upsertCustomItem(item.toEntity())
                customItemsCount++
            }
        }

        val prefsObj = payloadObj.optJSONObject("preferences")
        var keysRestored = 0
        var prefsRestored = false
        if (prefsObj != null) {
            keysRestored = prefsRepository.restorePreferencesFromBackup(
                prefsObj = prefsObj,
                replaceAll = replaceAll
            )
            prefsRestored = true
        }

        return BackupRestoreSummary(
            checkInsRestored = checkInsCount,
            dailyEntriesRestored = dailyEntriesCount,
            journalEntriesRestored = journalEntriesCount,
            chatMessagesRestored = chatMessagesCount,
            assessmentsRestored = assessmentsCount,
            customItemsRestored = customItemsCount,
            apiKeysRestored = keysRestored,
            preferencesRestored = prefsRestored
        )
    }

    private fun JSONArray?.toStrings(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { optString(it) }.filter { it.isNotBlank() }
    }

    private fun JSONArray?.toInts(): List<Int> {
        if (this == null) return emptyList()
        return List(length()) { optInt(it) }
    }
}
