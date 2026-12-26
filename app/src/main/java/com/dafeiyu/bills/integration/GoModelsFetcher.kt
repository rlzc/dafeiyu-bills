package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import com.dafeiyu.bills.model.GoModelInfo
import org.json.JSONObject
import java.io.File
import java.math.BigDecimal

/**
 * 读取 OpenCode 官方公开的 Go 模型目录：
 * https://opencode.ai/inference/go/v1/models
 * 包含每个模型的月度额度（Go / Go Plus / Go Teams）、上下文窗口与每百万 Token 价格。
 * 成功获取后写入本地缓存，网络异常时回退到上一次成功的数据。
 */
class GoModelsFetcher(context: Context) {
    private val appContext = context.applicationContext
    private val userAgent = WebSettings.getDefaultUserAgent(appContext)
    private val cacheFile: File get() = File(appContext.filesDir, "go_models_cache.json")

    fun fetch(): List<GoModelInfo> {
        val cachedRaw = runCatching { cacheFile.takeIf { it.exists() }?.readText() }.getOrNull()
        val fresh = runCatching {
            val response = NativeHttp.get(
                "https://opencode.ai/inference/go/v1/models",
                mapOf(
                    "User-Agent" to userAgent,
                    "Accept" to "application/json",
                    "Referer" to "https://opencode.ai/console/go",
                    "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
                ),
            )
            if (response.code !in 200..299) throw IllegalStateException("Go 模型列表请求失败（${response.code}）")
            val parsed = parse(response.body)
            if (parsed.isNotEmpty()) runCatching { cacheFile.writeText(response.body) }
            parsed
        }.getOrNull()
        if (!fresh.isNullOrEmpty()) return fresh
        return cachedRaw?.let { raw -> runCatching { parse(raw) }.getOrNull() }.orEmpty()
    }

    internal fun parse(body: String): List<GoModelInfo> {
        val root = JSONObject(body)
        val data = root.optJSONArray("data") ?: return emptyList()
        return data.objects().mapNotNull { item ->
            val id = item.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = item.optString("name").ifBlank { id }
            val type = item.optString("type").ifBlank { "chat" }
            val canonical = item.optString("canonical_id")
            val go = item.optJSONObject("go")
            val monthlyObj = go?.optJSONObject("monthly_usage")
            val monthly = linkedMapOf<String, BigDecimal>()
            if (monthlyObj != null) {
                for (key in PLAN_KEYS) {
                    monthlyObj.decimal(key)?.let { monthly[key] = it }
                }
            }
            val limit = item.optJSONObject("limit")
            val contextWindow = limit?.takeIf { it.has("context") && !it.isNull("context") }?.optLong("context")
            val maxOutput = limit?.takeIf { it.has("output") && !it.isNull("output") }?.optLong("output")
            val cost = item.optJSONObject("cost")
            val textCost = cost?.optJSONObject("text")
            val inputCost = textCost?.optJSONObject("input")
            val outputCost = textCost?.optJSONObject("output")
            val cacheRead = inputCost?.optJSONObject("cache")?.decimal("read")
            val peak = cost?.optJSONArray("multipliers")?.objects()
                ?.mapNotNull { it.decimal("factor") }
                ?.filter { it > BigDecimal.ONE }
                ?.maxOrNull()
            GoModelInfo(
                id = id,
                name = name,
                provider = providerName(canonical, item.optString("owned_by")),
                type = type,
                contextWindow = contextWindow?.takeIf { it > 0L },
                maxOutput = maxOutput?.takeIf { it > 0L },
                inputPrice = inputCost?.decimal("price"),
                outputPrice = outputCost?.decimal("price"),
                cacheReadPrice = cacheRead,
                monthlyUsageUsd = monthly,
                featured = go?.optBoolean("featured", false) == true,
                free = monthlyObj == null,
                limitedRegions = go?.optBoolean("limited_regions", false) == true,
                requiresTraining = go?.optBoolean("training", false) == true,
                zeroDataRetention = go?.optBoolean("zdr", false) == true,
                beta = item.optString("status").equals("beta", ignoreCase = true),
                peakMultiplier = peak,
            )
        }.sortedWith(
            compareByDescending<GoModelInfo> { it.featured }
                .thenByDescending { it.monthlyUsageUsd["go"] ?: BigDecimal.ZERO }
                .thenBy { it.name.lowercase() },
        )
    }

    private fun providerName(canonicalId: String, ownedBy: String): String {
        val prefix = canonicalId.substringBefore('/').lowercase().ifBlank { ownedBy.lowercase() }
        return when (prefix) {
            "deepseek" -> "DeepSeek"
            "openai" -> "OpenAI"
            "anthropic" -> "Anthropic"
            "google" -> "Google"
            "alibaba" -> "Alibaba"
            "moonshotai", "moonshot" -> "Moonshot AI"
            "minimax" -> "MiniMax"
            "xai" -> "xAI"
            "zhipuai", "zai", "z-ai" -> "Z.ai"
            "xiaomi" -> "Xiaomi"
            "tencent" -> "Tencent"
            "stepfun" -> "StepFun"
            "meituan" -> "Meituan"
            "typesafe" -> "TypeSafe"
            "subquadratic" -> "Subquadratic"
            "meta" -> "Meta"
            "reflection" -> "Reflection"
            "opencode", "" -> "OpenCode"
            else -> prefix.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    companion object {
        private val PLAN_KEYS = listOf("go", "go-plus", "go-teams")
    }
}
