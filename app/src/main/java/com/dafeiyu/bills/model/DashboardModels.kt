package com.dafeiyu.bills.model

import java.math.BigDecimal

enum class Platform {
    OPENCODE,
    DEEPSEEK,
}

enum class Currency(
    val code: String,
    val symbol: String,
) {
    USD("USD", "$"),
    CNY("CNY", "¥"),
}

enum class AccountHealth {
    HEALTHY,
    WATCH,
    ATTENTION,
}

enum class QuotaPeriod(val label: String) {
    FIVE_HOUR("5 小时"),
    WEEKLY("本周"),
    MONTHLY("本月"),
}

data class QuotaTier(
    val period: QuotaPeriod,
    val usedPercent: Int,
    val usedFraction: Float,
    val resetCaption: String,
) {
    val remainingPercent: Int get() = (100 - usedPercent).coerceIn(0, 100)
}

data class BalancePart(
    val label: String,
    val amount: BigDecimal,
    val currency: Currency,
)

data class AccountOverview(
    val id: String,
    val platform: Platform,
    val name: String,
    val role: String,
    val balance: BigDecimal,
    val currency: Currency,
    val plan: String,
    val usageFraction: Float,
    val quotaCaption: String,
    val resetCaption: String,
    val health: AccountHealth = AccountHealth.HEALTHY,
    val quotaTiers: List<QuotaTier> = emptyList(),
    val balanceParts: List<BalancePart> = emptyList(),
)

data class PlatformSummary(
    val platform: Platform,
    val title: String,
    val subtitle: String,
    val accountCount: Int,
    val balanceTotal: BigDecimal,
    val currency: Currency,
    val secondaryLabel: String,
    val secondaryValue: String,
    val budgetFraction: Float,
    val budgetCaption: String,
    val footnote: String,
    val accounts: List<AccountOverview>,
)

data class UsageDay(
    val label: String,
    val openCodeAmount: BigDecimal,
    val deepSeekAmount: BigDecimal,
)

enum class BillKind {
    TOP_UP,
    SUBSCRIPTION,
    USAGE,
    REFUND,
    ADJUSTMENT,
    ORDER,
    INVOICE,
}

data class BillEntry(
    val id: String,
    val platform: Platform,
    val title: String,
    val detail: String,
    val dateLabel: String,
    val amount: BigDecimal,
    val currency: Currency,
    val kind: BillKind,
    val sortTimestamp: Long = 0L,
)

data class AnnouncementEntry(
    val id: String,
    val platform: Platform,
    val title: String,
    val summary: String,
    val dateLabel: String,
    val sourceLabel: String,
    val isImportant: Boolean = false,
    val url: String? = null,
    val isTranslated: Boolean = false,
)

data class DailyUsagePoint(
    val date: String,
    val cost: BigDecimal,
    val tokens: Long,
    val requests: Long,
)

data class ModelUsageStat(
    val provider: String,
    val model: String,
    val requests: Long,
    val totalTokens: Long,
    val inputTokens: Long = 0,
    val outputTokens: Long = 0,
    val cacheReadTokens: Long = 0,
    val cacheWriteTokens: Long = 0,
    val cost: BigDecimal = BigDecimal.ZERO,
)

data class ToolUsageStat(
    val name: String,
    val calls: Long,
    val cost: BigDecimal = BigDecimal.ZERO,
)

data class PlatformUsage(
    val platform: Platform,
    val currency: Currency,
    val totalCost: BigDecimal,
    val totalRequests: Long,
    val totalTokens: Long,
    val previousCost: BigDecimal? = null,
    val changePercent: Float? = null,
    val topModel: String? = null,
    val daily: List<DailyUsagePoint> = emptyList(),
    val models: List<ModelUsageStat> = emptyList(),
    val rangeLabel: String? = null,
    val tools: List<ToolUsageStat> = emptyList(),
    val toolCalls: Long = 0L,
    val toolCost: BigDecimal = BigDecimal.ZERO,
)

data class GoModelInfo(
    val id: String,
    val name: String,
    val provider: String,
    val type: String,
    val contextWindow: Long? = null,
    val maxOutput: Long? = null,
    val inputPrice: BigDecimal? = null,
    val outputPrice: BigDecimal? = null,
    val cacheReadPrice: BigDecimal? = null,
    val monthlyUsageUsd: Map<String, BigDecimal> = emptyMap(),
    val featured: Boolean = false,
    val free: Boolean = false,
    val limitedRegions: Boolean = false,
    val requiresTraining: Boolean = false,
    val zeroDataRetention: Boolean = false,
    val beta: Boolean = false,
    val peakMultiplier: BigDecimal? = null,
)

data class DashboardData(
    val platformSummaries: List<PlatformSummary>,
    val usageDays: List<UsageDay>,
    val bills: List<BillEntry>,
    val announcements: List<AnnouncementEntry>,
    val lastUpdatedLabel: String,
    val isDemo: Boolean = true,
    val isLoading: Boolean = false,
    val syncMessages: List<String> = emptyList(),
    val platformUsage: List<PlatformUsage> = emptyList(),
    val goModels: List<GoModelInfo> = emptyList(),
) {
    fun summary(platform: Platform): PlatformSummary = platformSummaries.first { it.platform == platform }

    fun usage(platform: Platform): PlatformUsage? = platformUsage.firstOrNull { it.platform == platform }
}

fun formatMoney(amount: BigDecimal, currency: Currency, grouping: Boolean = true): String {
    val plain = amount.abs().setScale(2).toPlainString()
    val parts = plain.split('.')
    val grouped = if (grouping) parts[0].reversed().chunked(3).joinToString(",").reversed() else parts[0]
    val sign = if (amount.signum() < 0) "-" else ""
    return "$sign${currency.symbol}$grouped.${parts[1]}"
}

