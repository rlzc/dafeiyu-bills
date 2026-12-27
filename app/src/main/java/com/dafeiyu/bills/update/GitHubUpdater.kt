package com.dafeiyu.bills.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.dafeiyu.bills.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class InstalledAppVersion(
    val versionName: String,
    val versionCode: Long,
)

data class UpdateRelease(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val publishedAtLabel: String,
    val htmlUrl: String,
    val assetName: String?,
    val assetUrl: String?,
    val assetSize: Long,
    val assetSha256: String? = null,
) {
    fun isNewerThan(currentVersionName: String): Boolean =
        GitHubUpdater.compareVersionNames(versionName, currentVersionName) > 0
}

/**
 * GitHub Releases 应用内更新：检查最新 Release、下载 APK（带进度）、校验后交给系统安装。
 *
 * 优先读取随 Release 发布的 `latest.json` 资产，不占用 GitHub REST API 配额；
 * 清单缺失时才回退到公开 API。仓库与更新清单公开，客户端不内置任何令牌。
 */
object GitHubUpdater {
    const val OWNER = "rlzc"
    const val REPO = "dafeiyu-bills"
    const val REPO_FULL_NAME = "$OWNER/$REPO"
    const val RELEASES_PAGE_URL = "https://github.com/$OWNER/$REPO/releases"
    private const val LATEST_RELEASE_API = "https://api.github.com/repos/$OWNER/$REPO/releases/latest"
    private const val UPDATE_MANIFEST_URL = "https://github.com/$OWNER/$REPO/releases/latest/download/latest.json"

    fun installedVersion(context: Context): InstalledAppVersion {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        val code = if (Build.VERSION.SDK_INT >= 28) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        return InstalledAppVersion(
            versionName = info.versionName ?: BuildConfig.VERSION_NAME,
            versionCode = code,
        )
    }

    suspend fun fetchLatestRelease(): Result<UpdateRelease> = withContext(Dispatchers.IO) {
        runCatching {
            val manifest = runCatching { fetchManifestRelease() }
            if (manifest.isSuccess) return@runCatching manifest.getOrThrow()
            // 旧 Release 尚未附带 latest.json 时兼容回退；若 API 也限流则把真实错误交给界面。
            fetchApiRelease()
        }
    }

    private fun fetchManifestRelease(): UpdateRelease {
        val conn = openConnection(UPDATE_MANIFEST_URL, accept = "application/json")
        try {
            val code = conn.responseCode
            if (code != 200) throw IllegalStateException("更新清单不可用（HTTP $code）")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (body.isBlank()) throw IllegalStateException("更新清单为空")
            return parseUpdateManifest(JSONObject(body))
        } finally {
            conn.disconnect()
        }
    }

    private fun fetchApiRelease(): UpdateRelease {
        val conn = openConnection(LATEST_RELEASE_API, accept = "application/vnd.github+json")
        try {
            val code = conn.responseCode
            if (code == 404) throw IllegalStateException("仓库还没有发布任何 Release")
            if (code == 403 || code == 429) {
                val remaining = conn.getHeaderField("X-RateLimit-Remaining")
                val message = if (remaining == "0") {
                    "GitHub API 请求太频繁，请稍后再试"
                } else {
                    "GitHub 拒绝了请求（HTTP $code）"
                }
                throw IllegalStateException(message)
            }
            if (code != 200) throw IllegalStateException("检查更新失败：GitHub 返回 HTTP $code")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseRelease(JSONObject(body))
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        release: UpdateRelease,
        onProgress: (Int) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val url = release.assetUrl ?: throw IllegalStateException("该版本没有可下载的 APK 资产")
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val target = File(dir, "dafeiyu-bills-${release.versionName}.apk")
            val part = File(dir, "${target.name}.part")
            dir.listFiles()?.forEach { f ->
                if (f.isFile && f.name != target.name && f.name != part.name) f.delete()
            }
            if (target.exists()) target.delete()
            if (part.exists()) part.delete()

            onProgress(0)
            val expectedSha = release.assetSha256
            val digest = expectedSha?.let { MessageDigest.getInstance("SHA-256") }
            val conn = openConnection(url, accept = "application/octet-stream")
            try {
                val code = conn.responseCode
                if (code != 200) throw IllegalStateException("下载失败：GitHub 返回 HTTP $code")
                val total = conn.contentLengthLong.takeIf { it > 0 } ?: release.assetSize
                var downloaded = 0L
                var lastPercent = -1
                conn.inputStream.use { input ->
                    FileOutputStream(part).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            digest?.update(buffer, 0, read)
                            downloaded += read
                            if (total > 0) {
                                val percent = ((downloaded * 100) / total).toInt().coerceIn(0, 99)
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent)
                                }
                            }
                        }
                        output.flush()
                    }
                }
                if (downloaded <= 0L) throw IllegalStateException("下载失败：文件为空")
                if (release.assetSize > 0 && downloaded != release.assetSize) {
                    throw IllegalStateException("下载不完整（$downloaded / ${release.assetSize} 字节）")
                }
                if (expectedSha != null) {
                    val actual = digest!!.digest().joinToString("") { byte ->
                        (byte.toInt() and 0xFF).toString(16).padStart(2, '0')
                    }
                    if (!actual.equals(expectedSha, ignoreCase = true)) {
                        throw IllegalStateException("安装包 SHA-256 校验失败")
                    }
                }
                verifyDownloadedApk(context, part)
                if (!part.renameTo(target)) {
                    part.copyTo(target, overwrite = true)
                    part.delete()
                }
                onProgress(100)
                target
            } catch (error: Throwable) {
                part.delete()
                if (target.exists()) target.delete()
                throw error
            } finally {
                conn.disconnect()
            }
        }
    }

    private fun verifyDownloadedApk(context: Context, file: File) {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageArchiveInfo(file.absolutePath, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(file.absolutePath, 0)
        } ?: throw IllegalStateException("下载的文件不是有效的 APK")
        if (info.packageName != context.packageName) {
            throw IllegalStateException("安装包包名不匹配（${info.packageName}）")
        }
        val archiveCode = if (Build.VERSION.SDK_INT >= 28) {
            info.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            info.versionCode.toLong()
        }
        val installed = installedVersion(context)
        if (archiveCode <= installed.versionCode) {
            throw IllegalStateException("安装包版本（$archiveCode）不高于当前版本（${installed.versionCode}）")
        }
    }

    fun canInstallPackages(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // 部分定制系统没有该设置页；安装时由系统安装器继续提示。
        }
    }

    fun launchInstaller(context: Context, apk: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openReleasesPage(context: Context) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(RELEASES_PAGE_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            // 没有浏览器时忽略；页面内仍保留版本与更新说明。
        }
    }

    internal fun parseUpdateManifest(json: JSONObject): UpdateRelease {
        val schema = json.optInt("schema", 0)
        if (schema != 1) throw IllegalStateException("不支持的更新清单版本（$schema）")
        val tag = json.optString("tagName").trim()
        val version = json.optString("versionName").trim().ifBlank { tag.trimStart('v', 'V') }
        if (version.isBlank()) throw IllegalStateException("更新清单缺少版本号")
        val apk = json.optJSONObject("apk") ?: throw IllegalStateException("更新清单缺少安装包信息")
        val assetUrl = apk.optString("url").trim()
        if (assetUrl.isBlank()) throw IllegalStateException("更新清单缺少安装包地址")
        return UpdateRelease(
            tagName = tag.ifBlank { "v$version" },
            versionName = version,
            title = json.optString("title").trim().ifBlank { "v$version" },
            notes = cleanReleaseNotes(json.optString("notes"), version),
            publishedAtLabel = formatPublishedAt(json.optString("publishedAt")),
            htmlUrl = json.optString("htmlUrl").trim().ifBlank { RELEASES_PAGE_URL },
            assetName = apk.optString("name").trim().ifBlank { null },
            assetUrl = assetUrl,
            assetSize = apk.optLong("size", 0L).coerceAtLeast(0L),
            assetSha256 = normalizeSha256(apk.optString("sha256")),
        )
    }

    internal fun parseRelease(json: JSONObject): UpdateRelease {
        val tag = json.optString("tag_name").trim()
        val version = tag.trimStart('v', 'V').ifBlank {
            json.optString("name").trim().trimStart('v', 'V')
        }
        if (version.isBlank()) throw IllegalStateException("Release 缺少版本号")
        val title = json.optString("name").trim().ifBlank { "v$version" }
        val notes = cleanReleaseNotes(json.optString("body"), version)
        val htmlUrl = json.optString("html_url").trim()
        val published = formatPublishedAt(json.optString("published_at"))
        val assets = json.optJSONArray("assets")
        var assetName: String? = null
        var assetUrl: String? = null
        var assetSize = 0L
        var assetSha256: String? = null
        if (assets != null) {
            val candidates = (0 until assets.length()).mapNotNull { assets.optJSONObject(it) }
                .filter { it.optString("name").endsWith(".apk", ignoreCase = true) }
            val chosen = candidates.firstOrNull {
                it.optString("name").contains("dafeiyu", ignoreCase = true)
            } ?: candidates.firstOrNull()
            if (chosen != null) {
                assetName = chosen.optString("name").ifBlank { null }
                assetUrl = chosen.optString("browser_download_url").ifBlank { null }
                assetSize = chosen.optLong("size", 0L)
                assetSha256 = runCatching { normalizeSha256(chosen.optString("digest")) }.getOrNull()
            }
        }
        return UpdateRelease(
            tagName = tag,
            versionName = version,
            title = title,
            notes = notes,
            publishedAtLabel = published,
            htmlUrl = htmlUrl,
            assetName = assetName,
            assetUrl = assetUrl,
            assetSize = assetSize,
            assetSha256 = assetSha256,
        )
    }

    internal fun normalizeSha256(raw: String?): String? {
        var value = raw?.trim().orEmpty()
        if (value.startsWith("sha256:", ignoreCase = true)) value = value.substring(7)
        value = value.lowercase(Locale.ROOT)
        if (value.isBlank()) return null
        if (value.length != 64 || value.any { it !in '0'..'9' && it !in 'a'..'f' }) {
            throw IllegalStateException("SHA-256 校验值无效")
        }
        return value
    }

    /** 把 Release 的 Markdown 正文整理为可直接阅读的纯文本。 */
    internal fun cleanReleaseNotes(raw: String, version: String): String {
        val lines = raw.lines().mapNotNull { line ->
            var text = line.trimEnd()
            text = text.replace("**", "").replace("__", "").replace("`", "")
            val trimmed = text.trimStart()
            when {
                trimmed.startsWith("### ") -> text.trimStart().removePrefix("### ").trim()
                trimmed.startsWith("## ") -> text.trimStart().removePrefix("## ").trim()
                trimmed.startsWith("# ") -> text.trimStart().removePrefix("# ").trim()
                trimmed.startsWith("- ") -> text.replaceFirst("- ", "• ")
                trimmed.startsWith("* ") -> text.replaceFirst("* ", "• ")
                else -> text
            }
        }.dropWhile { it.isBlank() }.toMutableList()
        while (lines.isNotEmpty() && lines.first().trim().lowercase() in setOf(version.lowercase(), "v${version.lowercase()}")) {
            lines.removeAt(0)
            while (lines.isNotEmpty() && lines.first().isBlank()) lines.removeAt(0)
        }
        return lines.joinToString("\n").trim()
    }

    private fun formatPublishedAt(raw: String): String {
        if (raw.isBlank()) return "未知"
        return runCatching {
            OffsetDateTime.parse(raw).format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.CHINA))
        }.getOrDefault(raw.take(10))
    }

    internal fun compareVersionNames(a: String, b: String): Int {
        val pa = parseNumericVersion(a)
        val pb = parseNumericVersion(b)
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return x.compareTo(y)
        }
        return 0
    }

    private fun parseNumericVersion(value: String): List<Int> =
        value.trim().trimStart('v', 'V').substringBefore('-').substringBefore('+').split('.')
            .map { part -> part.takeWhile { it.isDigit() }.toIntOrNull() ?: 0 }

    private fun openConnection(url: String, accept: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "DaFeiYuBills/${BuildConfig.VERSION_NAME} (Android)")
            setRequestProperty("Accept", accept)
            setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        }
}
