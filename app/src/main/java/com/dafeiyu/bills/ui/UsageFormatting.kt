package com.dafeiyu.bills.ui

import java.util.Locale

private fun trimZeros(text: String): String =
    if (text.contains('.')) text.trimEnd('0').trimEnd('.') else text

/** Token 数量按中文控制台的习惯显示：亿 / 万，小数值保留有效位并去掉多余的 0。 */
fun formatTokenCount(value: Long): String {
    val absolute = kotlin.math.abs(value)
    return when {
        absolute >= 100_000_000L -> trimZeros(String.format(Locale.US, "%.2f", value / 100_000_000.0)) + "亿"
        absolute >= 10_000_000L -> trimZeros(String.format(Locale.US, "%.0f", value / 10_000.0)) + "万"
        absolute >= 10_000L -> trimZeros(String.format(Locale.US, "%.1f", value / 10_000.0)) + "万"
        else -> String.format(Locale.US, "%,d", value)
    }
}

/** 请求次数 / 调用次数与控制台一致，显示完整数字并加千分位（例如 14,361）。 */
fun formatRequestCount(value: Long): String = String.format(Locale.US, "%,d", value)

fun formatCompactCount(value: Long): String = formatTokenCount(value)

fun providerDisplayName(provider: String): String = when (provider.lowercase()) {
    "openai" -> "OpenAI"
    "opencode" -> "OpenCode"
    "opencode-go" -> "OpenCode Go"
    "anthropic" -> "Anthropic"
    "google" -> "Google"
    "deepseek" -> "DeepSeek"
    "xai" -> "xAI"
    "zai" -> "Z.ai"
    "moonshotai" -> "Moonshot AI"
    "minimax" -> "MiniMax"
    "alibaba" -> "Alibaba"
    "meta" -> "Meta"
    "mistral" -> "Mistral"
    "cohere" -> "Cohere"
    "nvidia" -> "NVIDIA"
    "xiaomi" -> "Xiaomi"
    "tencent" -> "Tencent"
    "stepfun" -> "StepFun"
    else -> provider.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
}

fun modelDisplayName(model: String): String {
    if (model.isBlank()) return "未知模型"
    val exact = mapOf(
        "deepseek-flash" to "DeepSeek-Flash",
        "deepseek-chat" to "DeepSeek-Chat",
        "deepseek-reasoner" to "DeepSeek-Reasoner",
        "deepseek-coder" to "DeepSeek-Coder",
        "deepseek-v3" to "DeepSeek-V3",
        "deepseek-r1" to "DeepSeek-R1",
    )
    exact[model.lowercase()]?.let { return it }
    return model
        .replace("deepseek-", "DeepSeek-", ignoreCase = true)
        .replace("claude-", "Claude-", ignoreCase = true)
        .replace("gpt-", "GPT-", ignoreCase = true)
        .replace("grok-", "Grok-", ignoreCase = true)
        .replace("glm-", "GLM-", ignoreCase = true)
        .replace("gemini-", "Gemini-", ignoreCase = true)
        .replace("kimi-", "Kimi-", ignoreCase = true)
        .replace("qwen", "Qwen", ignoreCase = true)
        .replace("minimax-", "MiniMax-", ignoreCase = true)
}

fun toolDisplayName(name: String): String = when (name.lowercase()) {
    "tool-search" -> "联网搜索"
    "server-tool-search" -> "服务端联网搜索"
    "tool-fetch" -> "网页抓取"
    "tool-code", "code-interpreter" -> "代码执行"
    else -> name.replace('-', ' ').replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
}
