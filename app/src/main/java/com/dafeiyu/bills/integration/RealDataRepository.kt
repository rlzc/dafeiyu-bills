package com.dafeiyu.bills.integration

import android.content.Context
import com.dafeiyu.bills.model.AccountHealth
import com.dafeiyu.bills.model.AccountOverview
import com.dafeiyu.bills.model.BillEntry
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.DailyUsagePoint
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.ModelUsageStat
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.PlatformSummary
import com.dafeiyu.bills.model.PlatformUsage
import com.dafeiyu.bills.model.ToolUsageStat
import com.dafeiyu.bills.model.UsageDay
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.session.SessionStore
import com.dafeiyu.bills.session.StoredSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class RealRefreshResult(
    val data: DashboardData,
    val errors: List<String>,
    val successCount: Int,
)

class RealDataRepository(
    context: Context,
    private val sessionStore: SessionStore,
) {
    private val appContext = context.applicationContext
    private val openCodeFetcher = OpenCodeFetcher(appContext)
    private val deepSeekFetcher = DeepSeekFetcher(appContext)
    private val goModelsFetcher = GoModelsFetcher(appContext)
    private val announcementsFetcher = AnnouncementsFetcher(appContext)

    fun loadingDashboard(): DashboardData = DashboardData(
        platformSummaries = listOf(
            buildSummary(Platform.OPENCODE, emptyList()),
            buildSummary(Platform.DEEPSEEK, emptyList()),
        ),
        usageDays = emptyList(),
        bills = emptyList(),
        announcements = emptyList(),
        lastUpdatedLabel = "正在同步…",
        isDemo = false,
        isLoading = true,
        syncMessages = emptyList(),
        platformUsage = emptyList(),
    )

    suspend fun refresh(): RealRefreshResult = withContext(Dispatchers.IO) {
        coroutineScope {
            // 公告不依赖登录态，与账号数据并行抓取；失败时自动回退本地缓存，不阻塞整体刷新。
            val announcementsDeferred = async {
                runCatching { announcementsFetcher.fetch(force = true) }.getOrDefault(emptyList())
            }
            val sessions = sessionStore.loadSessions()
            val openCode = mutableListOf<FetchedAccountData>()
            val deepSeek = mutableListOf<FetchedAccountData>()
            val errors = mutableListOf<String>()

            sessions.forEach { session ->
                runCatching {
                    when (session.platform) {
                        Platform.OPENCODE -> openCodeFetcher.fetch(session)
                        Platform.DEEPSEEK -> deepSeekFetcher.fetch(session)
                    }
                }.onSuccess { fetched ->
                    when (session.platform) {
                        Platform.OPENCODE -> openCode += fetched
                        Platform.DEEPSEEK -> deepSeek += fetched
                    }
                }.onFailure { error ->
                    val label = if (session.platform == Platform.OPENCODE) "OpenCode" else "DeepSeek"
                    errors += "$label · ${session.accountName}：${error.message ?: "同步失败"}"
                }
            }

            val summaries = listOf(
                buildSummary(Platform.OPENCODE, openCode),
                buildSummary(Platform.DEEPSEEK, deepSeek),
            )
            val goModels = if (sessions.any { it.platform == Platform.OPENCODE }) {
                runCatching { goModelsFetcher.fetch() }.getOrDefault(emptyList())
            } else {
                emptyList()
            }
            val announcements = announcementsDeferred.await()
            val data = DashboardData(
                platformSummaries = summaries,
                usageDays = buildUsageDays(openCode),
                bills = mergeBills(openCode, deepSeek),
                announcements = announcements,
                lastUpdatedLabel = "${currentTimeLabel()} 更新",
                isDemo = false,
                platformUsage = listOfNotNull(buildOpenCodeUsage(openCode), buildDeepSeekUsage(deepSeek)),
                goModels = goModels,
                syncMessages = errors.toList(),
            )
            RealRefreshResult(
                data = data,
                errors = errors,
                successCount = openCode.size + deepSeek.size,
            )
        }
    }

    private fun mergeBills(
        openCode: List<FetchedAccountData>,
        deepSeek: List<FetchedAccountData>,
    ): List<BillEntry> = (openCode + deepSeek)
        .flatMap { it.bills }
        .distinctBy { it.id }
        .sortedWith(compareByDescending<BillEntry> { it.sortTimestamp }.thenByDescending { it.id })

    private fun buildSummary(
        platform: Platform,
        fetched: List<FetchedAccountData>,
    ): PlatformSummary {
        val defaultCurrency = if (platform == Platform.OPENCODE) Currency.USD else Currency.CNY
        val primaryCurrency = fetched
            .groupBy { it.account.currency }
            .maxByOrNull { (_, items) -> items.fold(BigDecimal.ZERO) { acc, item -> acc + item.account.balance } }
            ?.key
            ?: defaultCurrency
        val primaryItems = fetched.filter { it.account.currency == primaryCurrency }
        val totalBalance = primaryItems.fold(BigDecimal.ZERO) { acc, item -> acc + item.account.balance }.roundMoney()
        val totalCost = primaryItems.fold(BigDecimal.ZERO) { acc, item -> acc + item.periodCost }.roundMoney()
        val limitSum = primaryItems.mapNotNull { it.budgetLimit }.fold(BigDecimal.ZERO, BigDecimal::add)
        val spentSum = primaryItems.mapNotNull { it.budgetSpent }.fold(BigDecimal.ZERO, BigDecimal::add)
        val budgetFraction = when {
            limitSum > BigDecimal.ZERO -> spentSum.divide(limitSum, 6, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
            else -> 0f
        }
        val title = if (platform == Platform.OPENCODE) "OpenCode Go" else "DeepSeek"
        val subtitle = if (fetched.isEmpty()) "尚未添加账号" else "${fetched.size} 个账号 · 平台内独立汇总"
        val secondaryLabel = if (platform == Platform.OPENCODE) "本期消费" else "累计消费"
        val secondaryValue = if (primaryItems.isEmpty()) "—" else formatMoney(totalCost, primaryCurrency)
        val budgetCaption = when (platform) {
            Platform.OPENCODE -> when {
                limitSum > BigDecimal.ZERO -> "预算合计已用 ${(budgetFraction * 100).toInt()}%"
                fetched.isNotEmpty() -> "未设置工作区预算"
                else -> "添加账号后显示预算"
            }
            Platform.DEEPSEEK -> if (fetched.isNotEmpty()) "按实际用量扣费" else "添加账号后显示消费"
        }
        val mixedCurrencies = fetched.map { it.account.currency }.distinct().size > 1
        val currencyNote = if (mixedCurrencies) " · 其他币种已单列" else ""
        val footnote = if (fetched.isEmpty()) {
            if (platform == Platform.OPENCODE) "登录 OpenCode 后读取真实余额与额度" else "登录 DeepSeek 后读取真实余额与消费"
        } else {
            "${if (platform == Platform.OPENCODE) "OpenCode Console" else "DeepSeek 开放平台"} · ${primaryCurrency.code} 独立统计$currencyNote"
        }
        return PlatformSummary(
            platform = platform,
            title = title,
            subtitle = subtitle,
            accountCount = fetched.size,
            balanceTotal = totalBalance,
            currency = primaryCurrency,
            secondaryLabel = secondaryLabel,
            secondaryValue = secondaryValue,
            budgetFraction = budgetFraction,
            budgetCaption = budgetCaption,
            footnote = footnote,
            accounts = fetched.map { it.account },
        )
    }

    private fun buildOpenCodeUsage(items: List<FetchedAccountData>): PlatformUsage? {
        val usages = items.mapNotNull { it.usage }
        if (usages.isEmpty()) return null
        val totalCost = usages.fold(BigDecimal.ZERO) { acc, usage -> acc + usage.totalCost }.roundMoney()
        val totalRequests = usages.sumOf { it.totalRequests }
        val totalTokens = usages.sumOf { it.totalTokens }
        val previousValues = usages.mapNotNull { it.previousCost }
        val previousCost = if (previousValues.isEmpty()) null else previousValues.fold(BigDecimal.ZERO, BigDecimal::add).roundMoney()
        val changePercent = if (previousCost != null && previousCost > BigDecimal.ZERO) {
            totalCost.subtract(previousCost)
                .divide(previousCost, 4, RoundingMode.HALF_UP)
                .multiply(BigDecimal(100))
                .toFloat()
        } else {
            usages.mapNotNull { it.changePercent }.takeIf { it.isNotEmpty() }?.average()?.toFloat()
        }
        val models = usages.flatMap { it.models }
            .groupBy { it.provider to it.model }
            .map { (key, values) ->
                ModelUsageStat(
                    provider = key.first,
                    model = key.second,
                    requests = values.sumOf { it.requests },
                    totalTokens = values.sumOf { it.totalTokens },
                    inputTokens = values.sumOf { it.inputTokens },
                    outputTokens = values.sumOf { it.outputTokens },
                    cacheReadTokens = values.sumOf { it.cacheReadTokens },
                    cacheWriteTokens = values.sumOf { it.cacheWriteTokens },
                    cost = values.fold(BigDecimal.ZERO) { acc, model -> acc + model.cost }.roundMoney(),
                )
            }
            .sortedWith(compareByDescending<ModelUsageStat> { it.cost }.thenByDescending { it.totalTokens })
        val daily = usages.flatMap { it.daily }
            .groupBy { it.date.take(10) }
            .map { (date, values) ->
                DailyUsagePoint(
                    date = date,
                    cost = values.fold(BigDecimal.ZERO) { acc, point -> acc + point.cost }.roundMoney(),
                    tokens = values.sumOf { it.tokens },
                    requests = values.sumOf { it.requests },
                )
            }
            .sortedBy { it.date }
        val topModel = models.maxByOrNull { it.cost }?.model ?: usages.firstNotNullOfOrNull { it.topModel }
        return PlatformUsage(
            platform = Platform.OPENCODE,
            currency = Currency.USD,
            totalCost = totalCost,
            totalRequests = totalRequests,
            totalTokens = totalTokens,
            previousCost = previousCost,
            changePercent = changePercent,
            topModel = topModel,
            daily = daily,
            models = models,
            rangeLabel = usages.firstNotNullOfOrNull { it.rangeLabel },
        )
    }

    private fun buildDeepSeekUsage(items: List<FetchedAccountData>): PlatformUsage? {
        val all = items.mapNotNull { it.usage }
        if (all.isEmpty()) return null
        val currency = all.groupBy { it.currency }
            .maxByOrNull { (_, list) -> list.fold(BigDecimal.ZERO) { acc, usage -> acc + usage.totalCost } }
            ?.key
            ?: Currency.CNY
        val usages = all.filter { it.currency == currency }
        val totalCost = usages.fold(BigDecimal.ZERO) { acc, usage -> acc + usage.totalCost }.roundMoney()
        val totalRequests = usages.sumOf { it.totalRequests }
        val totalTokens = usages.sumOf { it.totalTokens }
        val toolCalls = usages.sumOf { it.toolCalls }
        val toolCost = usages.fold(BigDecimal.ZERO) { acc, usage -> acc + usage.toolCost }.roundMoney()
        val tools = usages.flatMap { it.tools }
            .groupBy { it.name }
            .map { (name, values) ->
                ToolUsageStat(
                    name = name,
                    calls = values.sumOf { it.calls },
                    cost = values.fold(BigDecimal.ZERO) { acc, tool -> acc + tool.cost }.roundMoney(),
                )
            }
            .sortedWith(compareByDescending<ToolUsageStat> { it.cost }.thenByDescending { it.calls })
        val models = usages.flatMap { it.models }
            .groupBy { it.provider to it.model }
            .map { (key, values) ->
                ModelUsageStat(
                    provider = key.first,
                    model = key.second,
                    requests = values.sumOf { it.requests },
                    totalTokens = values.sumOf { it.totalTokens },
                    inputTokens = values.sumOf { it.inputTokens },
                    outputTokens = values.sumOf { it.outputTokens },
                    cacheReadTokens = values.sumOf { it.cacheReadTokens },
                    cacheWriteTokens = values.sumOf { it.cacheWriteTokens },
                    cost = values.fold(BigDecimal.ZERO) { acc, model -> acc + model.cost }.roundMoney(),
                )
            }
            .sortedWith(compareByDescending<ModelUsageStat> { it.cost }.thenByDescending { it.totalTokens })
        val daily = usages.flatMap { it.daily }
            .groupBy { it.date.take(10) }
            .map { (date, values) ->
                DailyUsagePoint(
                    date = date,
                    cost = values.fold(BigDecimal.ZERO) { acc, point -> acc + point.cost }.roundMoney(),
                    tokens = values.sumOf { it.tokens },
                    requests = values.sumOf { it.requests },
                )
            }
            .sortedBy { it.date }
        val topModel = if (models.any { it.cost > BigDecimal.ZERO }) {
            models.maxByOrNull { it.cost }?.model
        } else {
            models.maxByOrNull { it.totalTokens }?.model
        }
        return PlatformUsage(
            platform = Platform.DEEPSEEK,
            currency = currency,
            totalCost = totalCost,
            totalRequests = totalRequests,
            totalTokens = totalTokens,
            topModel = topModel,
            daily = daily,
            models = models,
            rangeLabel = usages.firstNotNullOfOrNull { it.rangeLabel },
            tools = tools,
            toolCalls = toolCalls,
            toolCost = toolCost,
        )
    }

    private fun buildUsageDays(openCode: List<FetchedAccountData>): List<UsageDay> {
        val byDate = mutableMapOf<String, BigDecimal>()
        openCode.forEach { data ->
            data.dailyUsage.forEach { (date, amount) ->
                val key = date.take(10)
                byDate[key] = (byDate[key] ?: BigDecimal.ZERO) + amount
            }
        }
        val formatter = DateTimeFormatter.ofPattern("MM/dd")
        val today = LocalDate.now()
        return (6 downTo 0).map { offset ->
            val date = today.minusDays(offset.toLong())
            UsageDay(
                label = date.format(formatter),
                openCodeAmount = (byDate[date.toString()] ?: BigDecimal.ZERO).roundMoney(),
                deepSeekAmount = BigDecimal.ZERO,
            )
        }
    }
}

