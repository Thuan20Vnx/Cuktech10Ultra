package com.cuktech.ultra.network

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class AppVersionInfo(
    val versionCode: Long,
    val versionName: String
)

data class OtaReleaseInfo(
    val versionCode: Long?,
    val versionName: String,
    val title: String,
    val changelog: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val publishedAt: String,
    val isNewer: Boolean
)

enum class OtaInstallResult {
    LAUNCHED,
    NEED_INSTALL_PERMISSION,
    FILE_MISSING
}

object OtaUpdateManager {

    private const val USER_AGENT = "Cuktech10Ultra-OTA/1.0"

    fun getCurrentVersion(context: Context): AppVersionInfo {
        return runCatching {
            val pm = context.packageManager
            val pInfo = pm.getPackageInfo(context.packageName, 0)
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                pInfo.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                pInfo.versionCode.toLong()
            }
            AppVersionInfo(
                versionCode = code,
                versionName = pInfo.versionName.orEmpty().ifBlank { "1.0.0" }
            )
        }.getOrDefault(AppVersionInfo(1L, "1.0.0"))
    }

    /**
     * Normalizes user-entered OTA source:
     * - "owner/repo" -> "https://api.github.com/repos/owner/repo/releases/latest"
     * - "https://github.com/owner/repo..." -> "https://api.github.com/repos/owner/repo/releases/latest"
     * - Direct JSON URL ("https://.../update.json") -> returned as-is
     */
    fun normalizeSourceUrl(rawInput: String): String {
        val trimmed = rawInput.trim().trimEnd('/')
        if (trimmed.isBlank()) return ""

        if (trimmed.contains("api.github.com/repos/", ignoreCase = true)) {
            return trimmed
        }
        val ghRegex = Regex("""^https?://(?:www\.)?github\.com/([^/\s]+)/([^/\s]+)(?:/.*)?$""", RegexOption.IGNORE_CASE)
        ghRegex.matchEntire(trimmed)?.let { m ->
            val owner = m.groupValues[1]
            val repo = m.groupValues[2].removeSuffix(".git")
            return "https://api.github.com/repos/$owner/$repo/releases/latest"
        }
        val shortRegex = Regex("""^([A-Za-z0-9_.-]+)/([A-Za-z0-9_.-]+)$""")
        shortRegex.matchEntire(trimmed)?.let { m ->
            val owner = m.groupValues[1]
            val repo = m.groupValues[2].removeSuffix(".git")
            return "https://api.github.com/repos/$owner/$repo/releases/latest"
        }
        return if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            trimmed
        } else {
            "https://$trimmed"
        }
    }

    /**
     * Parses either a GitHub Releases API JSON response OR a custom update.json manifest.
     */
    fun parseReleaseJson(
        body: String,
        currentVersionCode: Long,
        currentVersionName: String
    ): OtaReleaseInfo {
        val root = JSONObject(body)

        // Format A: GitHub Releases API (/repos/{owner}/{repo}/releases/latest)
        if (root.has("tag_name") || root.has("assets")) {
            val tag = root.optString("tag_name", "").trim()
            val cleanVer = tag.removePrefix("v").removePrefix("V").ifBlank { "0.0.0" }
            val title = root.optString("name", "").trim().ifBlank { "Phiên bản $cleanVer" }
            val changelog = root.optString("body", "").trim()
            val publishedAt = root.optString("published_at", "").take(10)

            var apkUrl = ""
            var apkSize = 0L
            val assets = root.optJSONArray("assets")
            if (assets != null) {
                var fallbackUrl = ""
                var fallbackSize = 0L
                for (i in 0 until assets.length()) {
                    val a = assets.optJSONObject(i) ?: continue
                    val name = a.optString("name", "")
                    val dl = a.optString("browser_download_url", "")
                    val sz = a.optLong("size", 0L)
                    if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
                        if (name.contains("release", ignoreCase = true)) {
                            apkUrl = dl
                            apkSize = sz
                            break
                        } else if (fallbackUrl.isBlank()) {
                            fallbackUrl = dl
                            fallbackSize = sz
                        }
                    }
                }
                if (apkUrl.isBlank()) {
                    apkUrl = fallbackUrl
                    apkSize = fallbackSize
                }
            }
            if (apkUrl.isBlank()) {
                throw IllegalStateException("Bản phát hành $tag chưa đính kèm tệp .apk")
            }
            val isNewer = compareSemanticVersions(cleanVer, currentVersionName) > 0
            return OtaReleaseInfo(
                versionCode = null,
                versionName = cleanVer,
                title = title,
                changelog = changelog,
                apkUrl = apkUrl,
                apkSizeBytes = apkSize,
                publishedAt = publishedAt,
                isNewer = isNewer
            )
        }

        // Format B: Custom JSON manifest (update.json)
        val verCode = if (root.has("versionCode")) root.optLong("versionCode", -1L).takeIf { it > 0 } else null
        val verName = root.optString("versionName", "").trim().removePrefix("v").removePrefix("V")
        val title = root.optString("title", "").trim().ifBlank {
            if (verName.isNotBlank()) "Phiên bản $verName" else "Bản cập nhật mới"
        }
        val changelog = root.optString("changelog", root.optString("notes", "")).trim()
        val apkUrl = root.optString("apkUrl", root.optString("url", "")).trim()
        val apkSize = root.optLong("apkSizeBytes", root.optLong("size", 0L))
        val publishedAt = root.optString("publishedAt", root.optString("date", "")).trim()

        if (apkUrl.isBlank()) {
            throw IllegalStateException("Tệp JSON thiếu đường dẫn 'apkUrl'")
        }
        val isNewer = when {
            verCode != null -> verCode > currentVersionCode
            verName.isNotBlank() -> compareSemanticVersions(verName, currentVersionName) > 0
            else -> false
        }
        return OtaReleaseInfo(
            versionCode = verCode,
            versionName = verName.ifBlank { verCode?.toString() ?: "mới" },
            title = title,
            changelog = changelog,
            apkUrl = apkUrl,
            apkSizeBytes = apkSize,
            publishedAt = publishedAt,
            isNewer = isNewer
        )
    }

    fun compareSemanticVersions(remote: String, local: String): Int {
        fun parts(s: String): List<Int> = s
            .trim()
            .removePrefix("v")
            .removePrefix("V")
            .substringBefore('-')
            .split('.')
            .mapNotNull { it.trim().toIntOrNull() }

        val r = parts(remote)
        val l = parts(local)
        val maxLen = maxOf(r.size, l.size)
        for (i in 0 until maxLen) {
            val rv = r.getOrElse(i) { 0 }
            val lv = l.getOrElse(i) { 0 }
            if (rv != lv) return rv.compareTo(lv)
        }
        return 0
    }

    suspend fun checkForUpdate(
        context: Context,
        rawSource: String
    ): OtaReleaseInfo = withContext(Dispatchers.IO) {
        val urlStr = normalizeSourceUrl(rawSource)
        if (urlStr.isBlank()) {
            throw IllegalArgumentException("Chưa có nguồn cập nhật OTA hợp lệ")
        }
        val cur = getCurrentVersion(context)
        val conn = openFollowingRedirects(urlStr, accept = "application/vnd.github+json, application/json")
        try {
            val code = conn.responseCode
            if (code == 404) {
                throw IllegalStateException("Chưa có bản phát hành OTA nào (404). Hãy tạo GitHub Release trước.")
            }
            if (code == 403) {
                throw IllegalStateException("Bị giới hạn truy cập (403). Đợi vài phút rồi thử lại.")
            }
            if (code !in 200..299) {
                throw IllegalStateException("Máy chủ phản hồi lỗi HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            parseReleaseJson(body, cur.versionCode, cur.versionName)
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        onProgress: (downloadedBytes: Long, totalBytes: Long, percent: Int) -> Unit
    ): File = withContext(Dispatchers.IO) {
        val otaDir = File(context.cacheDir, "ota").apply { mkdirs() }
        val outFile = File(otaDir, "Cuktech10Ultra-update.apk")
        val tmpFile = File(otaDir, "Cuktech10Ultra-update.apk.part")
        if (tmpFile.exists()) tmpFile.delete()

        val conn = openFollowingRedirects(apkUrl, accept = "application/octet-stream, application/vnd.android.package-archive, */*")
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("Tải APK thất bại (HTTP $code)")
            }
            val total = conn.contentLengthLong.coerceAtLeast(-1L)
            var downloaded = 0L
            var lastReportedPct = -1

            conn.inputStream.use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read < 0) break
                        if (read == 0) continue
                        output.write(buf, 0, read)
                        downloaded += read
                        val pct = if (total > 0L) ((downloaded * 100L) / total).toInt().coerceIn(0, 100) else -1
                        if (pct != lastReportedPct || (total <= 0L && downloaded % (128 * 1024) < buf.size)) {
                            lastReportedPct = pct
                            onProgress(downloaded, total, pct)
                        }
                    }
                    output.flush()
                }
            }

            // Validate APK ZIP magic header (PK)
            val header = ByteArray(4)
            val headerLen = tmpFile.inputStream().use { it.read(header) }
            if (headerLen < 4 || header[0] != 0x50.toByte() || header[1] != 0x4B.toByte()) {
                tmpFile.delete()
                throw IllegalStateException("Tệp tải về không phải APK hợp lệ")
            }

            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
            onProgress(downloaded, if (total > 0) total else downloaded, 100)
            outFile
        } finally {
            conn.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): OtaInstallResult {
        if (!apkFile.exists() || apkFile.length() <= 0L) {
            return OtaInstallResult.FILE_MISSING
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(permIntent)
            return OtaInstallResult.NEED_INSTALL_PERMISSION
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return OtaInstallResult.LAUNCHED
    }

    private fun openFollowingRedirects(urlStr: String, accept: String): HttpURLConnection {
        var currentUrl = urlStr
        var redirects = 0
        while (redirects < 6) {
            val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = false
                connectTimeout = 12_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", accept)
            }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 || code == 308
            ) {
                val loc = conn.getHeaderField("Location")
                conn.disconnect()
                if (loc.isNullOrBlank()) throw IllegalStateException("Chuyển hướng không hợp lệ")
                currentUrl = URL(URL(currentUrl), loc).toString()
                redirects++
            } else {
                return conn
            }
        }
        throw IllegalStateException("Quá nhiều lần chuyển hướng HTTP")
    }
}
