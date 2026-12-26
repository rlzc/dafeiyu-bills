package com.dafeiyu.bills.ui

import com.dafeiyu.bills.model.GoModelInfo
import com.dafeiyu.bills.model.PlatformSummary
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

data class GoPlanSelection(
    val key: String,
    val label: String,
)

fun goPlanFor(summary: PlatformSummary): GoPlanSelection {
    val plans = summary.accounts.map { it.plan }
    val key = when {
        plans.any { it.contains("Teams", ignoreCase = true) } -> "go-teams"
        plans.any { it.contains("Plus", ignoreCase = true) } -> "go-plus"
        else -> "go"
    }
    val label = when (key) {
        "go-plus" -> "Go Plus"
        "go-teams" -> "Go Teams"
        else -> "Go"
    }
    return GoPlanSelection(key = key, label = label)
}

fun goPlanShortLabel(key: String): String = when (key) {
    "go-plus" -> "Go Plus"
    "go-teams" -> "Go Teams"
    else -> "Go"
}

fun goModelTypeLabel(type: String): String = when (type.lowercase()) {
    "chat" -> "对话模型"
    "decision" -> "决策模型"
    "embedding" -> "嵌入模型"
    else -> type
}

fun formatModelLimit(value: Long?): String? {
    if (value == null || value <= 0L) return null
    return when {
        value >= 1_000_000L -> {
            val m = value / 1_000_000.0
            if (value % 1_000_000L == 0L) "${value / 1_000_000L}M"
            else String.format(Locale.US, "%.2fM", m).trimEnd('0').trimEnd('.')
        }
        value >= 1_000L -> {
            val k = value / 1_000.0
            if (value % 1_000L == 0L) "${value / 1_000L}K"
            else String.format(Locale.US, "%.1fK", k).trimEnd('0').trimEnd('.')
        }
        else -> value.toString()
    }
}

fun formatUsdAmount(value: BigDecimal): String {
    val rounded = value.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
    val plain = if (rounded.scale() < 0) rounded.setScale(0).toPlainString() else rounded.toPlainString()
    val parts = plain.split('.')
    val grouped = parts[0].reversed().chunked(3).joinToString(",").reversed()
    return if (parts.size > 1) "$grouped.${parts[1]}" else grouped
}

fun formatPricePerMillion(value: BigDecimal?): String {
    if (value == null) return "—"
    if (value.signum() == 0) return "免费"
    val stripped = value.stripTrailingZeros()
    val plain = if (stripped.scale() <= 2) {
        String.format(Locale.US, "%.2f", value)
    } else {
        stripped.toPlainString()
    }
    return "$$plain"
}

fun GoModelInfo.allowanceFor(planKey: String): BigDecimal? = monthlyUsageUsd[planKey]

fun GoModelInfo.hasPriceInfo(): Boolean =
    inputPrice != null || outputPrice != null || cacheReadPrice != null
