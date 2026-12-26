package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * 公告标题/摘要的英文→简体中文翻译器。
 *
 * 使用 MyMemory 公共翻译接口（无需密钥，国内网络可直连；Google 翻译接口在国行设备上不可达）。
 * 翻译结果按原文 SHA-256 缓存在本地，同一条公告只翻译一次，避免重复消耗每日免费额度；
 * 任何失败都返回 null，由调用方保留英文原文，不影响公告正常展示。
 */
class AnnouncementTranslator(context: Context) {
    private val appContext = context.applicationContext
    private val userAgent = WebSettings.getDefaultUserAgent(appContext)
    private val cacheFile: File get() = File(appContext.filesDir, "announcement_translations.json")
    private val cache = ConcurrentHashMap<String, String>()

    @Volatile
    private var loaded = false

    @Volatile
    private var dirty = false

    fun translate(text: String): String? {
        val source = text.trim()
        if (source.isEmpty()) return null
        ensureLoaded()
        val key = cacheKey(source)
        cache[key]?.let { return it }
        val translated = request(source) ?: return null
        cache[key] = translated
        dirty = true
        return translated
    }

    fun flush() {
        if (!dirty) return
        synchronized(this) {
            if (!dirty) return
            try {
                val json = JSONObject()
                cache.forEach { (key, value) -> json.put(key, value) }
                cacheFile.writeText(json.toString())
                dirty = false
            } catch (_: Exception) {
                // 缓存写入失败不影响本次翻译结果
            }
        }
    }

    private fun ensureLoaded() {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                if (cacheFile.exists()) {
                    val json = JSONObject(cacheFile.readText())
                    json.keys().forEach { key ->
                        json.optString(key).takeIf { it.isNotBlank() }?.let { cache[key] = it }
                    }
                }
            } catch (_: Exception) {
                // 缓存损坏时重新翻译
            }
            loaded = true
        }
    }

    private fun request(source: String): String? {
        val url = "https://api.mymemory.translated.net/get?q=" +
            URLEncoder.encode(source, "UTF-8") +
            "&langpair=en|zh-CN"
        val response = runCatching {
            NativeHttp.get(
                url,
                mapOf(
                    "User-Agent" to userAgent,
                    "Accept" to "application/json",
                ),
                connectTimeoutMs = 5_000,
                readTimeoutMs = 9_000,
            )
        }.getOrNull() ?: return null
        if (response.code !in 200..299) return null
        val root = runCatching { JSONObject(response.body) }.getOrNull() ?: return null
        if (root.optBoolean("quotaFinished", false)) return null
        val status = root.opt("responseStatus")?.toString()?.trim()
        if (status != null && status != "200") return null
        val raw = root.optJSONObject("responseData")?.optString("translatedText")?.trim().orEmpty()
        if (raw.isBlank()) return null
        val cleaned = decodeEntities(raw)
            .lines()
            .map { line -> line.replace(Regex("[\\t\\r ]+"), " ").trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        val upper = cleaned.uppercase()
        if (cleaned.isBlank() || cleaned.equals(source, ignoreCase = true)) return null
        if (upper.contains("MYMEMORY WARNING") || upper.contains("QUERY LENGTH LIMIT") ||
            upper.contains("PLEASE SELECT TWO DISTINCT LANGUAGES")
        ) {
            return null
        }
        return cleaned
    }

    private fun cacheKey(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    private fun decodeEntities(text: String): String {
        var result = text
            .replace("&nbsp;", " ")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#39;", "'")
            .replace("&amp;", "&")
        result = Regex("&#(x?[0-9a-fA-F]+);").replace(result) { match ->
            val raw = match.groupValues[1]
            val codePoint = if (raw.startsWith("x") || raw.startsWith("X")) raw.drop(1).toIntOrNull(16) else raw.toIntOrNull()
            if (codePoint != null && Character.isValidCodePoint(codePoint)) String(Character.toChars(codePoint)) else match.value
        }
        return result
    }
}
