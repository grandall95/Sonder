package com.example.data.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.core.content.FileProvider
import com.example.data.model.AppUpdateInfo
import com.example.data.model.UpdateChannel
import com.google.android.play.core.appupdate.AppUpdateInfo as PlayAppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager as PlayAppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.math.max

const val GITHUB_RELEASES_URL = "https://github.com/grandall95/Sonder/releases"
private const val GITHUB_RELEASES_API_LIST = "https://api.github.com/repos/grandall95/Sonder/releases"
private const val GITHUB_RELEASES_API_LATEST = "https://api.github.com/repos/grandall95/Sonder/releases/latest"
private const val PLAY_STORE_PACKAGE = "com.android.vending"
private const val MAX_JSON_BYTES = 2 * 1024 * 1024 // 2 MB cap for release metadata
private const val MAX_APK_BYTES = 250L * 1024L * 1024L // 250 MB cap for APK download
private const val UPDATES_CACHE_DIR = "updates"

/**
 * Determines whether Sonder was installed from Google Play or an external source (GitHub / sideload / debug).
 */
object InstallerDetector {
    fun detectChannel(context: Context): UpdateChannel {
        val installer = runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(pkg).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(pkg)
            }
        }.getOrNull()
        return channelForInstaller(installer)
    }

    fun channelForInstaller(installerPackageName: String?): UpdateChannel =
        if (installerPackageName == PLAY_STORE_PACKAGE) UpdateChannel.PLAY_STORE else UpdateChannel.GITHUB
}

/**
 * Lightweight Semantic Version parser and comparator for release tag checks (e.g. "v0.0.12", "0.0.13-beta.1").
 */
object VersionComparator {

    data class SemVer(
        val major: Int,
        val minor: Int,
        val patch: Int,
        val preReleaseParts: List<String> = emptyList()
    ) : Comparable<SemVer> {
        override fun compareTo(other: SemVer): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            if (patch != other.patch) return patch.compareTo(other.patch)
            val thisPre = preReleaseParts
            val otherPre = other.preReleaseParts
            if (thisPre.isEmpty() && otherPre.isEmpty()) return 0
            if (thisPre.isEmpty()) return 1 // Stable > pre-release
            if (otherPre.isEmpty()) return -1
            val limit = max(thisPre.size, otherPre.size)
            for (i in 0 until limit) {
                if (i >= thisPre.size) return -1
                if (i >= otherPre.size) return 1
                val a = thisPre[i]
                val b = otherPre[i]
                val aNum = a.toIntOrNull()
                val bNum = b.toIntOrNull()
                val cmp = when {
                    aNum != null && bNum != null -> aNum.compareTo(bNum)
                    aNum != null -> -1 // Numeric identifiers have lower precedence than non-numeric
                    bNum != null -> 1
                    else -> a.lowercase(Locale.US).compareTo(b.lowercase(Locale.US))
                }
                if (cmp != 0) return cmp
            }
            return 0
        }
    }

    private val semVerRegex = Regex("""^[vV]?(\d+)(?:\.(\d+))?(?:\.(\d+))?(?:-([0-9A-Za-z.\-]+))?(?:\+[0-9A-Za-z.\-]+)?$""")

    fun parse(raw: String?): SemVer? {
        val cleaned = raw?.trim().orEmpty()
        if (cleaned.isEmpty()) return null
        val match = semVerRegex.matchEntire(cleaned) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: 0
        val patch = match.groupValues[3].toIntOrNull() ?: 0
        val preRaw = match.groupValues[4]
        val preParts = if (preRaw.isNotBlank()) preRaw.split('.').filter { it.isNotBlank() } else emptyList()
        return SemVer(major, minor, patch, preParts)
    }

    fun isNewer(candidateVersion: String?, currentVersion: String?): Boolean {
        val cand = parse(candidateVersion) ?: return false
        val curr = parse(currentVersion) ?: return false
        return cand > curr
    }
}

sealed interface GitHubDownloadResult {
    data class Success(val apkFile: File, val sha256Verified: Boolean, val computedSha256: String) : GitHubDownloadResult
    data class Failure(val message: String) : GitHubDownloadResult
}

/**
 * Native GitHub Releases update checker, HTTPS APK downloader, SHA-256 verifier, and installer launcher.
 */
object GitHubUpdateClient {

    private val sha256BodyRegex = Regex("""(?i)sha[-_\s]?256[:\s`]+([a-f0-9]{64})""")
    private val sha256PlainRegex = Regex("""\b([a-fA-F0-9]{64})\b""")

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(true)
            .build()
    }

    fun isAllowedHttpsUrl(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val parsed = runCatching { java.net.URI(url.trim()) }.getOrNull() ?: return false
        return parsed.scheme.equals("https", ignoreCase = true) && !parsed.host.isNullOrBlank()
    }

    fun sanitizeFileName(rawName: String): String {
        val base = rawName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .ifBlank { "Sonder-update.apk" }
        return if (base.endsWith(".apk", ignoreCase = true)) base else "$base.apk"
    }

    fun updatesCacheDir(context: Context): File =
        File(context.cacheDir, UPDATES_CACHE_DIR).apply { mkdirs() }

    fun cleanupStaleApks(context: Context, maxAgeMillis: Long = 7L * 24L * 60L * 60L * 1000L) {
        runCatching {
            val dir = File(context.cacheDir, UPDATES_CACHE_DIR)
            if (!dir.exists()) return
            val cutoff = System.currentTimeMillis() - maxAgeMillis
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.lastModified() < cutoff) {
                    file.delete()
                }
            }
        }
    }

    /**
     * Parses a GitHub release JSON object into [AppUpdateInfo] if it contains a valid HTTPS APK asset.
     */
    fun parseReleaseObject(releaseObj: JSONObject): AppUpdateInfo? {
        if (releaseObj.optBoolean("draft", false)) return null
        val tagName = releaseObj.optString("tag_name").trim()
        if (tagName.isBlank()) return null
        val isPreRelease = releaseObj.optBoolean("prerelease", false)
        val releaseTitle = releaseObj.optString("name").trim().ifBlank { tagName }
        val body = releaseObj.optString("body").trim()
        val htmlUrl = releaseObj.optString("html_url").trim()
            .takeIf(::isAllowedHttpsUrl)
            ?: GITHUB_RELEASES_URL

        val assets = releaseObj.optJSONArray("assets") ?: JSONArray()
        val apkAssets = mutableListOf<JSONObject>()
        var shaAssetUrl: String? = null
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name").trim()
            val dlUrl = asset.optString("browser_download_url").trim()
            if (!isAllowedHttpsUrl(dlUrl)) continue
            val lower = name.lowercase(Locale.US)
            when {
                lower.endsWith(".apk") -> apkAssets.add(asset)
                lower.endsWith(".sha256") || lower.endsWith(".sha256sum") -> {
                    if (shaAssetUrl == null) shaAssetUrl = dlUrl
                }
            }
        }

        val chosenApk = pickPreferredApkAsset(apkAssets) ?: return null
        val assetName = chosenApk.optString("name").trim()
        val downloadUrl = chosenApk.optString("browser_download_url").trim()
        val sizeBytes = chosenApk.optLong("size", 0L).coerceAtLeast(0L)

        // Extract SHA-256 from asset digest field ("sha256:<hex>") or release notes body
        val digestField = chosenApk.optString("digest").trim()
        val shaFromAsset = if (digestField.startsWith("sha256:", ignoreCase = true)) {
            digestField.substringAfter(":").trim().lowercase(Locale.US)
                .takeIf { it.length == 64 && it.all { ch -> ch in '0'..'9' || ch in 'a'..'f' } }
        } else null
        val shaFromBody = extractSha256FromText(body)

        return AppUpdateInfo(
            versionName = tagName.removePrefix("v").removePrefix("V").trim(),
            tagName = tagName,
            releaseTitle = releaseTitle,
            releaseNotes = body,
            downloadUrl = downloadUrl,
            assetFileName = assetName,
            assetSizeBytes = sizeBytes,
            sha256Hex = shaFromAsset ?: shaFromBody ?: shaAssetUrl, // sentinel URL resolved during download if needed
            isPreRelease = isPreRelease,
            htmlUrl = htmlUrl,
            channel = UpdateChannel.GITHUB
        )
    }

    internal fun pickPreferredApkAsset(apkAssets: List<JSONObject>): JSONObject? {
        if (apkAssets.isEmpty()) return null
        if (apkAssets.size == 1) return apkAssets.first()
        val preferredOrder = listOf(
            { name: String -> "universal" in name && "debug" !in name },
            { name: String -> "arm64" in name && "debug" !in name },
            { name: String -> "release" in name && "debug" !in name },
            { name: String -> "debug" !in name }
        )
        for (matcher in preferredOrder) {
            apkAssets.firstOrNull { matcher(it.optString("name").lowercase(Locale.US)) }?.let { return it }
        }
        return apkAssets.first()
    }

    internal fun extractSha256FromText(text: String?): String? {
        if (text.isNullOrBlank()) return null
        sha256BodyRegex.find(text)?.groupValues?.getOrNull(1)?.lowercase(Locale.US)?.let { return it }
        return null
    }

    internal fun selectLatestUpdate(
        releasesJson: JSONArray,
        currentVersionName: String,
        includePreReleases: Boolean
    ): AppUpdateInfo? {
        var best: AppUpdateInfo? = null
        var bestSemVer: VersionComparator.SemVer? = null
        for (i in 0 until releasesJson.length()) {
            val obj = releasesJson.optJSONObject(i) ?: continue
            val parsed = parseReleaseObject(obj) ?: continue
            if (parsed.isPreRelease && !includePreReleases) continue
            val candSemVer = VersionComparator.parse(parsed.versionName) ?: continue
            if (!VersionComparator.isNewer(parsed.versionName, currentVersionName)) continue
            if (bestSemVer == null || candSemVer > bestSemVer) {
                best = parsed
                bestSemVer = candSemVer
            }
        }
        return best
    }

    suspend fun checkForUpdate(
        currentVersionName: String,
        includePreReleases: Boolean
    ): Result<AppUpdateInfo?> = withContext(Dispatchers.IO) {
        runCatching {
            val endpoint = if (includePreReleases) GITHUB_RELEASES_API_LIST else GITHUB_RELEASES_API_LATEST
            val bodyText = fetchHttpsText(endpoint)
            if (includePreReleases) {
                val arr = JSONArray(bodyText)
                selectLatestUpdate(arr, currentVersionName, includePreReleases = true)
            } else {
                val obj = JSONObject(bodyText)
                val info = parseReleaseObject(obj)
                if (info != null && VersionComparator.isNewer(info.versionName, currentVersionName)) {
                    info
                } else {
                    null
                }
            }
        }
    }

    suspend fun downloadAndVerifyApk(
        context: Context,
        updateInfo: AppUpdateInfo,
        onProgress: (progressPercent: Int, downloadedBytes: Long, totalBytes: Long) -> Unit,
        isCancelled: () -> Boolean = { false }
    ): GitHubDownloadResult = withContext(Dispatchers.IO) {
        if (!isAllowedHttpsUrl(updateInfo.downloadUrl)) {
            return@withContext GitHubDownloadResult.Failure("Update URL rejected: HTTPS is required.")
        }

        // Resolve expected SHA-256 if stored as a companion .sha256 asset URL
        val expectedSha256: String? = when {
            updateInfo.sha256Hex.isNullOrBlank() -> null
            updateInfo.sha256Hex.startsWith("https://", ignoreCase = true) -> {
                runCatching {
                    val raw = fetchHttpsText(updateInfo.sha256Hex)
                    sha256PlainRegex.find(raw)?.groupValues?.getOrNull(1)?.lowercase(Locale.US)
                }.getOrNull()
            }
            updateInfo.sha256Hex.length == 64 -> updateInfo.sha256Hex.lowercase(Locale.US)
            else -> null
        }

        val dir = updatesCacheDir(context)
        val safeName = sanitizeFileName(updateInfo.assetFileName.ifBlank { "Sonder-${updateInfo.versionName}.apk" })
        val partFile = File(dir, "$safeName.part")
        val finalFile = File(dir, safeName)
        runCatching { partFile.delete() }

        try {
            val request = Request.Builder()
                .url(updateInfo.downloadUrl)
                .header("Accept", "application/vnd.android.package-archive, application/octet-stream")
                .header("User-Agent", "Sonder-Android-Updater")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext GitHubDownloadResult.Failure("Download failed (HTTP ${response.code}).")
                }
                val finalUrl = response.request.url.toString()
                if (!isAllowedHttpsUrl(finalUrl)) {
                    return@withContext GitHubDownloadResult.Failure("Redirect to insecure URL blocked.")
                }
                val body = response.body
                    ?: return@withContext GitHubDownloadResult.Failure("Empty response from server.")
                val contentLen = body.contentLength()
                if (contentLen > MAX_APK_BYTES) {
                    return@withContext GitHubDownloadResult.Failure("Update APK exceeds maximum allowed size.")
                }
                val expectedTotal = if (contentLen > 0L) contentLen else updateInfo.assetSizeBytes

                val digest = MessageDigest.getInstance("SHA-256")
                var totalRead = 0L
                var lastReportedPct = -1

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            if (isCancelled()) {
                                partFile.delete()
                                return@withContext GitHubDownloadResult.Failure("Download cancelled.")
                            }
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalRead += read
                            if (totalRead > MAX_APK_BYTES) {
                                partFile.delete()
                                return@withContext GitHubDownloadResult.Failure("Update APK exceeded safety size limit.")
                            }
                            digest.update(buffer, 0, read)
                            output.write(buffer, 0, read)
                            if (expectedTotal > 0L) {
                                val pct = ((totalRead * 100L) / expectedTotal).toInt().coerceIn(0, 99)
                                if (pct != lastReportedPct) {
                                    lastReportedPct = pct
                                    onProgress(pct, totalRead, expectedTotal)
                                }
                            }
                        }
                        output.flush()
                    }
                }

                val computedHex = digest.digest().joinToString("") { "%02x".format(it) }
                if (expectedSha256 != null && !computedHex.equals(expectedSha256, ignoreCase = true)) {
                    partFile.delete()
                    return@withContext GitHubDownloadResult.Failure(
                        "SHA-256 checksum mismatch. Download discarded for your security."
                    )
                }

                if (finalFile.exists()) finalFile.delete()
                if (!partFile.renameTo(finalFile)) {
                    partFile.copyTo(finalFile, overwrite = true)
                    partFile.delete()
                }
                onProgress(100, totalRead, if (expectedTotal > 0L) expectedTotal else totalRead)
                GitHubDownloadResult.Success(
                    apkFile = finalFile,
                    sha256Verified = expectedSha256 != null,
                    computedSha256 = computedHex
                )
            }
        } catch (e: Exception) {
            runCatching { partFile.delete() }
            GitHubDownloadResult.Failure(e.localizedMessage ?: "Failed to download update.")
        }
    }

    fun canRequestPackageInstalls(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else true

    fun openUnknownAppSourcesSettings(context: Context): Boolean = runCatching {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    fun launchApkInstaller(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0L) { "Downloaded update file not found." }
        val apkUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(apkUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun fetchHttpsText(url: String): String {
        require(isAllowedHttpsUrl(url)) { "Only HTTPS URLs are allowed for updates." }
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "Sonder-Android-Updater")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("GitHub API returned HTTP ${response.code}")
            }
            if (!isAllowedHttpsUrl(response.request.url.toString())) {
                error("Blocked non-HTTPS redirect from update server")
            }
            val body = response.body ?: error("Empty response body")
            val bytes = body.byteStream().use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(8192)
                var total = 0
                while (total < MAX_JSON_BYTES) {
                    val read = input.read(buf, 0, minOf(buf.size, MAX_JSON_BYTES - total))
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    total += read
                }
                out.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        }
    }
}

/**
 * Wrapper around Google Play Core [PlayAppUpdateManager] supporting Flexible (default)
 * and Immediate (high priority ≥ 4 or staleness ≥ 7 days) update flows.
 */
class PlayStoreUpdateClient(context: Context) {

    private val manager: PlayAppUpdateManager = AppUpdateManagerFactory.create(context.applicationContext)
    private var lastPlayInfo: PlayAppUpdateInfo? = null

    suspend fun checkForUpdate(): Result<PlayAppUpdateInfo> = suspendCancellableCoroutine { cont ->
        manager.appUpdateInfo
            .addOnSuccessListener { info ->
                lastPlayInfo = info
                if (cont.isActive) cont.resume(Result.success(info))
            }
            .addOnFailureListener { err ->
                if (cont.isActive) cont.resume(Result.failure(err))
            }
    }

    fun selectPreferredFlow(info: PlayAppUpdateInfo): Int? {
        val priority = info.updatePriority()
        val staleness = info.clientVersionStalenessDays() ?: 0
        val preferImmediate = priority >= 4 || staleness >= 7
        return when {
            preferImmediate && info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
            info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
            else -> null
        }
    }

    fun toDomainInfo(info: PlayAppUpdateInfo): AppUpdateInfo = AppUpdateInfo(
        versionName = "Build ${info.availableVersionCode()}",
        versionCode = info.availableVersionCode(),
        releaseTitle = "Google Play Update Available",
        playPriority = info.updatePriority(),
        playStalenessDays = info.clientVersionStalenessDays() ?: 0,
        htmlUrl = "https://play.google.com/store/apps/details?id=com.aistudio.sonder.kvnqmr",
        channel = UpdateChannel.PLAY_STORE
    )

    fun isUpdateAvailable(info: PlayAppUpdateInfo): Boolean =
        info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ||
            info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS

    fun isFlexibleDownloaded(info: PlayAppUpdateInfo): Boolean =
        info.installStatus() == InstallStatus.DOWNLOADED

    fun startUpdateFlow(
        activity: Activity,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
        playInfo: PlayAppUpdateInfo? = lastPlayInfo
    ): Boolean {
        val info = playInfo ?: return false
        val flowType = selectPreferredFlow(info) ?: return false
        return runCatching {
            val options = AppUpdateOptions.newBuilder(flowType).build()
            manager.startUpdateFlowForResult(info, launcher, options)
        }.getOrDefault(false)
    }

    fun completeFlexibleUpdate() {
        runCatching { manager.completeUpdate() }
    }

    fun registerListener(listener: InstallStateUpdatedListener) {
        runCatching { manager.registerListener(listener) }
    }

    fun unregisterListener(listener: InstallStateUpdatedListener) {
        runCatching { manager.unregisterListener(listener) }
    }
}
