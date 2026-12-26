package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import com.dafeiyu.bills.model.AnnouncementEntry
import com.dafeiyu.bills.model.Platform
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

private data class FetchedAnnouncement(
    val entry: AnnouncementEntry,
    val epochSeconds: Long,
)

/**
 * 实时读取两个平台的官方公告：
 * - OpenCode：Console Changelog RSS（https://opencode.ai/console/changelog/rss.xml）
 * - DeepSeek：API Docs 新闻页（从 sitemap 中按日期取最新文章，读取中文版页面）
 * 结果会缓存到本地；网络失败或离线时回退到上一次成功的数据。
 */
class AnnouncementsFetcher(context: Context) {
    private val appContext = context.applicationContext
    private val userAgent = WebSettings.getDefaultUserAgent(appContext)
    private val cacheFile: File get() = File(appContext.filesDir, "announcements_cache.json")
    private val translator = AnnouncementTranslator(appContext)

    @Synchronized
    fun fetch(force: Boolean = false): List<AnnouncementEntry> {
        val now = System.currentTimeMillis()
        val cached = readCache()
        if (!force && cached != null && now - cached.first < CACHE_TTL_MS && cached.second.isNotEmpty()) {
            return cached.second.map { it.entry }
        }
        val fresh = runCatching { fetchFresh(cached?.second.orEmpty()) }.getOrNull()
        if (!fresh.isNullOrEmpty()) {
            writeCache(now, fresh)
            return fresh.map { it.entry }
        }
        return cached?.second?.map { it.entry }.orEmpty()
    }

    /**
     * 并行抓取两个平台。单个平台失败时沿用该平台上一次成功缓存的内容；
     * 两个平台都失败则返回空列表（不刷新缓存时间，以便下次重试）。
     */
    private fun fetchFresh(cached: List<FetchedAnnouncement>): List<FetchedAnnouncement> {
        val pool = Executors.newFixedThreadPool(2)
        try {
            val openCodeFuture = pool.submit(Callable { runCatching { fetchOpenCode() }.getOrNull() })
            val deepSeekFuture = pool.submit(Callable { runCatching { fetchDeepSeek() }.getOrNull() })
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(OVERALL_BUDGET_SECONDS)
            val openCodeFresh = runCatching {
                openCodeFuture.get(remainingNanos(deadline), TimeUnit.NANOSECONDS)
            }.getOrNull()?.takeIf { it.isNotEmpty() }
            val deepSeekFresh = runCatching {
                deepSeekFuture.get(remainingNanos(deadline), TimeUnit.NANOSECONDS)
            }.getOrNull()?.takeIf { it.isNotEmpty() }
            if (openCodeFresh == null && deepSeekFresh == null) return emptyList()

            val openCode = openCodeFresh ?: cached.filter { it.entry.platform == Platform.OPENCODE }
            val deepSeek = deepSeekFresh ?: cached.filter { it.entry.platform == Platform.DEEPSEEK }
            val merged = (openCode + deepSeek).sortedByDescending { it.epochSeconds }
            val latestOpenCode = merged.filter { it.entry.platform == Platform.OPENCODE }.maxByOrNull { it.epochSeconds }?.entry?.id
            val latestDeepSeek = merged.filter { it.entry.platform == Platform.DEEPSEEK }.maxByOrNull { it.epochSeconds }?.entry?.id
            return merged.map { item ->
                val important = item.entry.id == latestOpenCode || item.entry.id == latestDeepSeek
                item.copy(entry = item.entry.copy(isImportant = important))
            }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun remainingNanos(deadline: Long): Long = (deadline - System.nanoTime()).coerceAtLeast(0L)

    private fun fetchText(url: String): String {
        val response = NativeHttp.get(
            url,
            mapOf(
                "User-Agent" to userAgent,
                "Accept" to "application/xml, application/rss+xml, text/xml, text/html, */*",
                "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
            ),
            connectTimeoutMs = 6_000,
            readTimeoutMs = 8_000,
        )
        if (response.code !in 200..299) throw IllegalStateException("请求失败（${response.code}）")
        return response.body
    }

    private fun fetchOpenCode(): List<FetchedAnnouncement> {
        val xml = fetchText("https://opencode.ai/console/changelog/rss.xml")
        val items = Regex("<item>(.*?)</item>", RegexOption.DOT_MATCHES_ALL).findAll(xml)
            .map { it.groupValues[1] }
            .take(MAX_PER_PLATFORM)
            .toList()
        val formatter = DateTimeFormatter.RFC_1123_DATE_TIME.withLocale(Locale.US)
        val raw = items.mapNotNull { block ->
            val title = cleanHtml(extractTag(block, "title")) ?: return@mapNotNull null
            val link = extractTag(block, "link")?.trim().orEmpty()
            if (!link.startsWith("https://") && !link.startsWith("http://")) return@mapNotNull null
            val description = cleanHtml(extractTag(block, "description")).orEmpty()
            val pubDate = extractTag(block, "pubDate")?.trim().orEmpty()
            val date = runCatching { LocalDate.from(formatter.parse(pubDate)) }.getOrNull() ?: LocalDate.now()
            val slug = link.trimEnd('/').substringAfterLast('/').ifBlank { title.hashCode().toString() }
            FetchedAnnouncement(
                entry = AnnouncementEntry(
                    id = "oc-$slug",
                    platform = Platform.OPENCODE,
                    title = title,
                    summary = truncate(description, 140),
                    dateLabel = formatDate(date),
                    sourceLabel = "OpenCode Console Changelog",
                    url = link,
                ),
                epochSeconds = date.atStartOfDay(ZoneId.systemDefault()).toEpochSecond(),
            )
        }
        return translateOpenCode(raw)
    }

    /**
     * 把 OpenCode 英文公告的标题和摘要合并成一次请求翻译成中文（MyMemory 会保留换行）。
     * 每次刷新最多并发 4 个请求；超出时间预算或失败的条目保留英文，不阻塞公告刷新。
     */
    private fun translateOpenCode(items: List<FetchedAnnouncement>): List<FetchedAnnouncement> {
        if (items.none { needsTranslation(it.entry.title) || needsTranslation(it.entry.summary) }) return items
        val pool = Executors.newFixedThreadPool(items.size.coerceAtMost(4))
        try {
            val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TRANSLATE_BUDGET_SECONDS)
            val futures = items.map { item ->
                pool.submit(Callable {
                    val title = item.entry.title
                    val summary = item.entry.summary
                    val needTitle = needsTranslation(title)
                    val needSummary = needsTranslation(summary) && summary.isNotBlank()
                    if (!needTitle && !needSummary) return@Callable item
                    val segments = buildList {
                        if (needTitle) add(title)
                        if (needSummary) add(summary)
                    }
                    val translated = translator.translate(segments.joinToString("\n")) ?: return@Callable item
                    val parts = translated.split("\n").map { it.trim() }.filter { it.isNotEmpty() }
                    if (parts.isEmpty()) return@Callable item
                    var newTitle = title
                    var newSummary = summary
                    var translatedAny = false
                    var cursor = 0
                    if (needTitle) {
                        newTitle = parts[cursor++]
                        translatedAny = true
                    }
                    if (needSummary) {
                        if (cursor < parts.size) {
                            newSummary = parts.drop(cursor).joinToString(" ")
                            translatedAny = true
                        } else {
                            translator.translate(summary)?.let { fallback ->
                                newSummary = fallback
                                translatedAny = true
                            }
                        }
                    }
                    if (translatedAny) {
                        item.copy(entry = item.entry.copy(title = newTitle, summary = newSummary, isTranslated = true))
                    } else {
                        item
                    }
                })
            }
            return futures.mapIndexed { index, future ->
                runCatching { future.get(remainingNanos(deadline), TimeUnit.NANOSECONDS) }.getOrNull() ?: items[index]
            }
        } finally {
            pool.shutdownNow()
            translator.flush()
        }
    }

    private fun needsTranslation(text: String): Boolean {
        if (text.isBlank()) return false
        val hasAsciiLetter = text.any { it in 'A'..'Z' || it in 'a'..'z' }
        val hasCjk = text.any { it in '\u4e00'..'\u9fff' }
        return hasAsciiLetter && !hasCjk
    }

    private fun fetchDeepSeek(): List<FetchedAnnouncement> {
        val sitemap = fetchText("https://api-docs.deepseek.com/sitemap.xml")
        val slugs = Regex("https://api-docs\\.deepseek\\.com/news/(news(\\d{6}))/").findAll(sitemap)
            .map { match -> match.groupValues[1] to match.groupValues[2] }
            .distinctBy { it.first }
            .mapNotNull { (slug, code) ->
                val date = runCatching {
                    val yy = code.substring(0, 2).toInt()
                    val mm = code.substring(2, 4).toInt()
                    val dd = code.substring(4, 6).toInt()
                    LocalDate.of(2000 + yy, mm, dd)
                }.getOrNull() ?: return@mapNotNull null
                Triple(slug, code, date)
            }
            .sortedByDescending { it.third }
            .take(MAX_PER_PLATFORM)
            .toList()
        if (slugs.isEmpty()) return emptyList()
        val pool = Executors.newFixedThreadPool(slugs.size)
        try {
            val tasks = slugs.map { (slug, code, date) ->
                pool.submit(Callable {
                    runCatching { fetchDeepSeekPage(slug, code, date) }.getOrNull()
                })
            }
            return tasks.mapNotNull { future -> runCatching { future.get(15, TimeUnit.SECONDS) }.getOrNull() }
        } finally {
            pool.shutdownNow()
        }
    }

    private fun fetchDeepSeekPage(slug: String, code: String, date: LocalDate): FetchedAnnouncement? {
        val url = "https://api-docs.deepseek.com/zh-cn/news/$slug/"
        val html = fetchText(url)
        val titleMatch = Regex("<h1[^>]*>(.*?)</h1>", RegexOption.DOT_MATCHES_ALL).find(html) ?: return null
        val title = cleanHtml(titleMatch.groupValues[1]) ?: return null
        // 正文第一段才是摘要；页面前面的 <p> 属于导航栏，必须从 </h1> 之后再找。
        val bodyAfterTitle = html.substring(titleMatch.range.last + 1)
        val firstParagraph = Regex("<p[^>]*>(.*?)</p>", RegexOption.DOT_MATCHES_ALL).find(bodyAfterTitle)?.groupValues?.get(1)
        val summary = cleanHtml(firstParagraph).orEmpty()
        return FetchedAnnouncement(
            entry = AnnouncementEntry(
                id = "ds-$code",
                platform = Platform.DEEPSEEK,
                title = title,
                summary = truncate(summary, 140),
                dateLabel = formatDate(date),
                sourceLabel = "DeepSeek 官方公告",
                url = url,
            ),
            epochSeconds = date.atStartOfDay(ZoneId.systemDefault()).toEpochSecond(),
        )
    }

    private fun extractTag(block: String, tag: String): String? =
        Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL).find(block)?.groupValues?.get(1)

    private fun truncate(text: String, maxLength: Int): String =
        if (text.length > maxLength) text.take(maxLength - 1).trimEnd() + "…" else text

    private fun cleanHtml(raw: String?): String? {
        if (raw == null) return null
        var text = raw.trim()
        if (text.startsWith("<![CDATA[") && text.endsWith("]]>")) {
            text = text.removePrefix("<![CDATA[").removeSuffix("]]>")
        }
        text = text.replace(Regex("(?i)<br\\s*/?>|</p>|</div>|</li>|</h[1-6]>"), " ")
        text = text.replace(Regex("<[^>]+>"), "")
        text = decodeEntities(text).replace(Regex("\\s+"), " ").trim()
        return text.takeIf { it.isNotBlank() }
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

    private fun formatDate(date: LocalDate): String {
        val today = LocalDate.now()
        return if (date.year == today.year) "${date.monthValue}月${date.dayOfMonth}日"
        else "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
    }

    private fun readCache(): Pair<Long, List<FetchedAnnouncement>>? {
        val raw = runCatching { cacheFile.takeIf { it.exists() }?.readText() }.getOrNull() ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val array = root.optJSONArray("items") ?: JSONArray()
            val items = array.objects().mapNotNull { item ->
                val platform = runCatching { Platform.valueOf(item.optString("platform")) }.getOrNull() ?: return@mapNotNull null
                val title = item.optString("title").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                FetchedAnnouncement(
                    entry = AnnouncementEntry(
                        id = item.optString("id"),
                        platform = platform,
                        title = title,
                        summary = item.optString("summary"),
                        dateLabel = item.optString("dateLabel"),
                        sourceLabel = item.optString("sourceLabel"),
                        isImportant = item.optBoolean("isImportant", false),
                        url = item.optString("url").takeIf { it.isNotBlank() },
                        isTranslated = item.optBoolean("isTranslated", false),
                    ),
                    epochSeconds = item.optLong("epochSeconds"),
                )
            }
            root.optLong("fetchedAt") to items
        }.getOrNull()
    }

    private fun writeCache(fetchedAt: Long, items: List<FetchedAnnouncement>) {
        try {
            val array = JSONArray()
            items.forEach { item ->
                array.put(
                    JSONObject()
                        .put("id", item.entry.id)
                        .put("platform", item.entry.platform.name)
                        .put("title", item.entry.title)
                        .put("summary", item.entry.summary)
                        .put("dateLabel", item.entry.dateLabel)
                        .put("sourceLabel", item.entry.sourceLabel)
                        .put("isImportant", item.entry.isImportant)
                        .put("url", item.entry.url ?: JSONObject.NULL)
                        .put("isTranslated", item.entry.isTranslated)
                        .put("epochSeconds", item.epochSeconds),
                )
            }
            cacheFile.writeText(JSONObject().put("fetchedAt", fetchedAt).put("items", array).toString())
        } catch (_: Exception) {
            // 缓存写入失败不影响本次展示
        }
    }

    private companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        const val MAX_PER_PLATFORM = 8
        const val OVERALL_BUDGET_SECONDS = 16L
        const val TRANSLATE_BUDGET_SECONDS = 10L
    }
}
