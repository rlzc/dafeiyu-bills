package com.dafeiyu.bills.design.miuix

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.model.BillEntry
import com.dafeiyu.bills.model.BillKind
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.DailyUsagePoint
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.GoModelInfo
import com.dafeiyu.bills.model.ModelUsageStat
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.PlatformUsage
import com.dafeiyu.bills.model.ToolUsageStat
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.GoPlanSelection
import com.dafeiyu.bills.ui.formatPricePerMillion
import com.dafeiyu.bills.ui.formatRequestCount
import com.dafeiyu.bills.ui.formatTokenCount
import com.dafeiyu.bills.ui.formatUsdAmount
import com.dafeiyu.bills.ui.goPlanFor
import com.dafeiyu.bills.ui.modelDisplayName
import com.dafeiyu.bills.ui.providerDisplayName
import com.dafeiyu.bills.ui.toolDisplayName
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

@Composable
internal fun MiuixUsageScreen(
    data: DashboardData,
    expanded: Boolean = false,
    scrollBehavior: ScrollBehavior,
) {
    var selectedPlatform by rememberSaveable { mutableIntStateOf(0) }
    var selectedMetric by rememberSaveable { mutableIntStateOf(0) }
    var showGoModels by rememberSaveable { mutableStateOf(false) }
    val platform = if (selectedPlatform == 0) Platform.OPENCODE else Platform.DEEPSEEK
    val usage = data.usage(platform)
    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 14.dp,
            end = if (expanded) WideContentPadding else 14.dp,
            top = 4.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (expanded) WideGridGap else 12.dp),
    ) {
        item {
            if (expanded) {
                Box(modifier = Modifier.width(360.dp)) {
                    MiuixSegmentedControl(
                        options = listOf("OpenCode", "DeepSeek"),
                        selectedIndex = selectedPlatform,
                        onSelected = {
                            selectedPlatform = it
                            selectedMetric = 0
                        },
                    )
                }
            } else {
                MiuixSegmentedControl(
                    options = listOf("OpenCode", "DeepSeek"),
                    selectedIndex = selectedPlatform,
                    onSelected = {
                        selectedPlatform = it
                        selectedMetric = 0
                    },
                )
            }
        }
        if (usage == null) {
            if (platform == Platform.OPENCODE) {
                item {
                    MiuixUsageEmptyCard(
                        title = "OpenCode 用量尚未同步",
                        message = "点击右上角刷新重试。",
                    )
                }
            } else {
                item {
                    MiuixUsageEmptyCard(
                        title = "DeepSeek 用量尚未同步",
                        message = "点击右上角刷新重试；仍为空请重新登录。",
                    )
                }
            }
            if (platform == Platform.OPENCODE && data.goModels.isNotEmpty()) {
                item {
                    MiuixGoModelsEntryCard(
                        goModels = data.goModels,
                        plan = goPlanFor(data.summary(Platform.OPENCODE)),
                        onClick = { showGoModels = true },
                    )
                }
            }
        } else if (expanded) {
            val hasBreakdown = usage.models.any { it.totalTokens > 0L }
            val goModels = if (platform == Platform.OPENCODE) data.goModels else emptyList()
            val hasTools = usage.tools.isNotEmpty()
            item {
                Column(verticalArrangement = Arrangement.spacedBy(WideGridGap)) {
                    if (hasBreakdown) {
                        Row(
                            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                        ) {
                            MiuixUsageSummaryCard(
                                usage = usage,
                                modifier = Modifier.weight(1.15f).fillMaxHeight(),
                            )
                            MiuixTokenBreakdownCard(
                                usage = usage,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    } else {
                        MiuixUsageSummaryCard(usage = usage)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        MiuixUsageTrendCard(
                            usage = usage,
                            metricIndex = selectedMetric,
                            onMetricChange = { selectedMetric = it },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            fillHeight = true,
                        )
                        MiuixModelUsageCard(
                            usage = usage,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            fillHeight = true,
                        )
                    }
                    when {
                        goModels.isNotEmpty() && hasTools -> {
                            Row(
                                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                                horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                            ) {
                                MiuixGoModelsEntryCard(
                                    goModels = goModels,
                                    plan = goPlanFor(data.summary(Platform.OPENCODE)),
                                    onClick = { showGoModels = true },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    expanded = true,
                                )
                                MiuixToolUsageCard(
                                    usage = usage,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    expanded = true,
                                )
                            }
                        }
                        goModels.isNotEmpty() -> {
                            MiuixGoModelsEntryCard(
                                goModels = goModels,
                                plan = goPlanFor(data.summary(Platform.OPENCODE)),
                                onClick = { showGoModels = true },
                                expanded = true,
                            )
                        }
                        hasTools -> {
                            MiuixToolUsageCard(
                                usage = usage,
                                expanded = true,
                            )
                        }
                    }
                }
            }
        } else {
            item { MiuixUsageSummaryCard(usage) }
            if (usage.models.any { it.totalTokens > 0L }) {
                item { MiuixTokenBreakdownCard(usage) }
            }
            item {
                MiuixUsageTrendCard(
                    usage = usage,
                    metricIndex = selectedMetric,
                    onMetricChange = { selectedMetric = it },
                )
            }
            item { MiuixModelUsageCard(usage) }
            if (usage.tools.isNotEmpty()) {
                item { MiuixToolUsageCard(usage) }
            }
            if (platform == Platform.OPENCODE && data.goModels.isNotEmpty()) {
                item {
                    MiuixGoModelsEntryCard(
                        goModels = data.goModels,
                        plan = goPlanFor(data.summary(Platform.OPENCODE)),
                        onClick = { showGoModels = true },
                    )
                }
            }
        }
    }
    if (showGoModels && data.goModels.isNotEmpty()) {
        MiuixGoModelsDialog(
            goModels = data.goModels,
            plan = goPlanFor(data.summary(Platform.OPENCODE)),
            onDismiss = { showGoModels = false },
        )
    }
}

private fun miuixUsageTitle(usage: PlatformUsage): String = when (usage.platform) {
    Platform.OPENCODE -> "OpenCode Go 用量"
    Platform.DEEPSEEK -> "DeepSeek 用量"
}

private val MiuiTokenBlue = Color(0xFF4D6BFE)
private val MiuiTokenTeal = Color(0xFF12A8B8)
private val MiuiTokenOrange = Color(0xFFF08A16)
private val MiuiTokenPurple = Color(0xFF8C5CD9)

@Composable
private fun MiuixUsageSummaryCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(usage.platform, colors.primary)
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = miuixUsageTitle(usage),
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            usage.changePercent?.let { change ->
                val sign = if (change >= 0f) "+" else ""
                MiuixPill(
                    text = "较上期 " + sign + String.format(Locale.US, "%.1f", change) + "%",
                    color = if (change > 0f) Color(0xFFE9860B) else accent,
                )
            } ?: usage.rangeLabel?.let { label ->
                MiuixPill(text = label, color = accent)
            }
        }
        usage.rangeLabel?.takeIf { usage.changePercent != null }?.let { label ->
            Spacer(Modifier.height(4.dp))
            MiuixText(text = "统计范围：$label", color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(17.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiuixUsageMetric(
                label = "总 Token",
                value = formatTokenCount(usage.totalTokens),
                modifier = Modifier.weight(1f),
            )
            MiuixUsageMetric(
                label = "请求数",
                value = formatRequestCount(usage.totalRequests),
                modifier = Modifier.weight(1f),
            )
            MiuixUsageMetric(
                label = "费用",
                value = formatMoney(usage.totalCost, usage.currency),
                modifier = Modifier.weight(1f),
            )
        }
        usage.topModel?.takeIf { it.isNotBlank() }?.let { topModel ->
            Spacer(Modifier.height(15.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiuixText(
                    text = "主要模型",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                MiuixText(
                    text = modelDisplayName(topModel),
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (usage.platform == Platform.DEEPSEEK && (usage.toolCalls > 0L || usage.toolCost > BigDecimal.ZERO)) {
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiuixText(
                    text = "工具调用",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f),
                )
                MiuixText(
                    text = formatRequestCount(usage.toolCalls) + " 次 · " + formatMoney(usage.toolCost, usage.currency) + "（已计入总费用）",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun MiuixUsageMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier) {
        MiuixText(text = label, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        Spacer(Modifier.height(5.dp))
        MiuixText(
            text = value,
            color = colors.onSurface,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class MiuiTokenSegment(
    val label: String,
    val value: Long,
    val color: Color,
)

@Composable
private fun MiuixTokenBreakdownCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val input = usage.models.sumOf { it.inputTokens }
    val output = usage.models.sumOf { it.outputTokens }
    val cacheRead = usage.models.sumOf { it.cacheReadTokens }
    val cacheWrite = usage.models.sumOf { it.cacheWriteTokens }
    val total = input + output + cacheRead + cacheWrite
    if (total <= 0L) return
    val segments = if (usage.platform == Platform.DEEPSEEK) {
        listOf(
            MiuiTokenSegment("输入（命中缓存）", cacheRead, MiuiTokenTeal),
            MiuiTokenSegment("输入（未命中缓存）", input, MiuiTokenBlue),
            MiuiTokenSegment("输出", output, MiuiTokenOrange),
        )
    } else {
        listOf(
            MiuiTokenSegment("输入", input, MiuiTokenBlue),
            MiuiTokenSegment("缓存读取", cacheRead, MiuiTokenTeal),
            MiuiTokenSegment("缓存写入", cacheWrite, MiuiTokenPurple),
            MiuiTokenSegment("输出", output, MiuiTokenOrange),
        )
    }.filter { it.value > 0L }
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "Token 构成",
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            MiuixText(
                text = "合计 " + formatTokenCount(total),
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            segments.forEach { segment ->
                Box(
                    modifier = Modifier
                        .weight(segment.value.toFloat().coerceAtLeast(1f))
                        .fillMaxHeight()
                        .background(segment.color),
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        segments.forEachIndexed { index, segment ->
            if (index > 0) Spacer(Modifier.height(9.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(segment.color),
                )
                Spacer(Modifier.width(8.dp))
                MiuixText(
                    text = segment.label,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                MiuixText(
                    text = formatTokenCount(segment.value),
                    color = colors.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(8.dp))
                MiuixText(
                    text = String.format(Locale.US, "%.1f%%", segment.value.toDouble() / total * 100.0),
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun MiuixUsageTrendCard(
    usage: PlatformUsage,
    metricIndex: Int,
    onMetricChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(usage.platform, colors.primary)
    var rangeIndex by rememberSaveable { mutableIntStateOf(0) }
    val rangeDays = if (rangeIndex == 0) 7 else 30
    val days = usage.daily.takeLast(rangeDays)
    val metricIsToken = metricIndex == 0
    val values = days.map { if (metricIsToken) it.tokens.toFloat() else it.cost.toFloat() }
    val maximum = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "近期趋势",
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            MiuixSegmentedControl(
                options = listOf("近 7 天", "近 30 天"),
                selectedIndex = rangeIndex,
                onSelected = { rangeIndex = it },
                modifier = Modifier.width(142.dp),
                compact = true,
                height = 36.dp,
            )
        }
        Spacer(Modifier.height(10.dp))
        MiuixSegmentedControl(
            options = listOf("按 Token", "按费用"),
            selectedIndex = metricIndex,
            onSelected = onMetricChange,
            modifier = Modifier.fillMaxWidth(),
            compact = true,
            height = 38.dp,
        )
        if (rangeIndex == 1 && days.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = if (days.size < 30) "已同步 ${days.size} 天 · 左右滑动" else "左右滑动查看",
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        if (days.isEmpty()) {
            MiuixText(text = "暂无日用量数据", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
        } else {
            if (rangeIndex == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(184.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    days.forEach { point ->
                        MiuixTrendBar(
                            point = point,
                            metricIsToken = metricIsToken,
                            maximum = maximum,
                            accent = accent,
                            currency = usage.currency,
                            labelFontSize = 9.sp,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            } else {
                val scrollState = rememberScrollState()
                LaunchedEffect(rangeIndex, days.size, scrollState.maxValue) {
                    if (scrollState.maxValue > 0) scrollState.scrollTo(scrollState.maxValue)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(scrollState).height(184.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    days.forEach { point ->
                        MiuixTrendBar(
                            point = point,
                            metricIsToken = metricIsToken,
                            maximum = maximum,
                            accent = accent,
                            currency = usage.currency,
                            labelFontSize = 8.sp,
                            modifier = Modifier.width(44.dp).fillMaxHeight(),
                        )
                    }
                }
            }
            days.lastOrNull()?.let { latest ->
                if (fillHeight) {
                    Spacer(Modifier.weight(1f))
                } else {
                    Spacer(Modifier.height(14.dp))
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                Spacer(Modifier.height(11.dp))
                MiuixText(
                    text = "最近一天 " + miuixShortDate(latest.date) + " · " + formatTokenCount(latest.tokens) + " Token · " + formatRequestCount(latest.requests) + " 次 · " + formatMoney(latest.cost, usage.currency),
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun MiuixTrendBar(
    point: DailyUsagePoint,
    metricIsToken: Boolean,
    maximum: Float,
    accent: Color,
    currency: Currency,
    labelFontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val value = if (metricIsToken) point.tokens.toFloat() else point.cost.toFloat()
    val fraction = if (value <= 0f) 0.03f else (value / maximum).coerceIn(0.04f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        MiuixText(
            text = if (metricIsToken) formatTokenCount(point.tokens) else miuixCompactMoney(point.cost, currency),
            color = colors.onSurfaceVariantSummary,
            fontSize = labelFontSize,
            maxLines = 1,
        )
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .fillMaxHeight(fraction)
                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                    .background(
                        if (value <= 0f) {
                            Brush.verticalGradient(listOf(colors.dividerLine, colors.dividerLine))
                        } else {
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.55f), accent))
                        },
                    ),
            )
        }
        Spacer(Modifier.height(7.dp))
        MiuixText(
            text = miuixShortDate(point.date),
            color = colors.onSurfaceVariantSummary,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiuixModelUsageCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(usage.platform, colors.primary)
    val models = usage.models.sortedWith(
        compareByDescending<ModelUsageStat> { it.cost }.thenByDescending { it.totalTokens },
    )
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(
            text = "模型用量",
            color = colors.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        if (models.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            MiuixText(text = "暂无模型用量数据", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
        } else {
            val shown = models.take(8)
            shown.forEachIndexed { index, model ->
                if (index == 0) {
                    if (fillHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(16.dp))
                }
                val share = if (usage.totalCost > BigDecimal.ZERO) {
                    model.cost.divide(usage.totalCost, 6, RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
                } else if (usage.totalRequests > 0) {
                    (model.requests.toFloat() / usage.totalRequests).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.13f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        MiuixText(
                            text = providerDisplayName(model.provider),
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.width(7.dp))
                    MiuixText(
                        text = modelDisplayName(model.model),
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    MiuixText(
                        text = formatMoney(model.cost, usage.currency),
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                MiuixMeter(progress = share, color = accent, height = 6.dp)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MiuixText(
                        text = formatTokenCount(model.totalTokens) + " Token · " + formatRequestCount(model.requests) + " 次请求",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                    MiuixText(
                        text = "费用占比 " + (share * 100f).toInt() + "%",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                }
                val detailParts = buildList {
                    if (model.inputTokens > 0L) add("输入 " + formatTokenCount(model.inputTokens))
                    if (model.outputTokens > 0L) add("输出 " + formatTokenCount(model.outputTokens))
                    if (model.cacheReadTokens > 0L) add("缓存命中 " + formatTokenCount(model.cacheReadTokens))
                    if (model.cacheWriteTokens > 0L) add("缓存写入 " + formatTokenCount(model.cacheWriteTokens))
                }
                if (detailParts.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    MiuixText(
                        text = detailParts.joinToString(" · "),
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 11.sp,
                    )
                }
                if (index != shown.lastIndex) {
                    if (fillHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(15.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                    if (fillHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(16.dp))
                } else if (fillHeight) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MiuixToolUsageCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(usage.platform, colors.primary)
    val tools = usage.tools.sortedWith(compareByDescending<ToolUsageStat> { it.cost }.thenByDescending { it.calls })
    val totalCalls = tools.fold(0L) { acc, tool -> acc + tool.calls }.coerceAtLeast(usage.toolCalls)
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(
            text = "工具调用",
            color = colors.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MiuixUsageMetric(
                label = "调用次数",
                value = formatRequestCount(totalCalls) + " 次",
                modifier = Modifier.weight(1f),
            )
            MiuixUsageMetric(
                label = "工具费用",
                value = formatMoney(usage.toolCost, usage.currency),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
        Spacer(Modifier.height(12.dp))
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tools.chunked(2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        row.forEach { tool ->
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                MiuixToolUsageLine(
                                    tool = tool,
                                    currency = usage.currency,
                                    accent = accent,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(colors.secondaryContainer.copy(alpha = 0.72f))
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                )
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            tools.forEach { tool ->
                MiuixToolUsageLine(
                    tool = tool,
                    currency = usage.currency,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun MiuixToolUsageLine(
    tool: ToolUsageStat,
    currency: Currency,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accent),
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            MiuixText(
                text = toolDisplayName(tool.name),
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            val localized = toolDisplayName(tool.name)
            if (localized != tool.name) {
                MiuixText(
                    text = tool.name,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            MiuixText(
                text = formatRequestCount(tool.calls) + " 次",
                color = colors.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            MiuixText(
                text = formatMoney(tool.cost, currency),
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun MiuixUsageEmptyCard(
    title: String,
    message: String,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(text = title, color = colors.onSurface, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        MiuixText(text = message, color = colors.onSurfaceVariantSummary, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

private fun miuixCompactMoney(value: BigDecimal, currency: Currency): String {
    val amount = value.abs()
    val prefix = if (value.signum() < 0) "-" else ""
    return when {
        amount >= BigDecimal("1000") -> prefix + currency.symbol + amount.divide(BigDecimal("1000"), 1, RoundingMode.HALF_UP).toPlainString() + "K"
        else -> prefix + currency.symbol + amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
    }
}

private fun miuixShortDate(value: String): String {
    val trimmed = value.take(10)
    return if (trimmed.length >= 10) trimmed.substring(5, 10).replace('-', '/') else trimmed
}

@Composable
internal fun MiuixBillsScreen(
    data: DashboardData,
    expanded: Boolean = false,
    scrollBehavior: ScrollBehavior,
) {
    val colors = MiuixTheme.colorScheme
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val bills = when (filter) {
        1 -> data.bills.filter { it.platform == Platform.OPENCODE }
        2 -> data.bills.filter { it.platform == Platform.DEEPSEEK }
        else -> data.bills
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 14.dp,
            end = if (expanded) WideContentPadding else 14.dp,
            top = 4.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (expanded) WideGridGap else 12.dp),
    ) {
        if (expanded) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MiuixSegmentedControl(
                            options = listOf("全部", "OpenCode", "DeepSeek"),
                            selectedIndex = filter,
                            onSelected = { filter = it },
                        )
                    }
                    MiuixBalanceSummaryRow(data = data, modifier = Modifier.weight(1f))
                }
            }
        } else {
            item {
                MiuixSegmentedControl(
                    options = listOf("全部", "OpenCode", "DeepSeek"),
                    selectedIndex = filter,
                    onSelected = { filter = it },
                )
            }
            item { MiuixBalanceSummaryRow(data = data) }
        }
        if (bills.isEmpty()) {
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(18.dp),
                    cornerRadius = 22.dp,
                ) {
                    MiuixText(
                        text = if (data.bills.isEmpty()) "暂无账单记录" else "当前筛选下暂无记录",
                        color = colors.onSurface,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        } else if (expanded) {
            items(
                items = bills.chunked(2),
                key = { row -> row.joinToString("|") { it.id } },
            ) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    row.forEach { bill ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            MiuixBillCard(bill = bill, modifier = Modifier.fillMaxSize())
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(bills, key = { it.id }) { bill -> MiuixBillCard(bill = bill) }
        }
    }
}

@Composable
private fun MiuixBalanceSummaryRow(
    data: DashboardData,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        data.platformSummaries.forEach { summary ->
            MiuixCard(
                modifier = Modifier.weight(1f),
                insideMargin = PaddingValues(14.dp),
                cornerRadius = 20.dp,
            ) {
                MiuixText(
                    text = summary.title,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(5.dp))
                MiuixText(
                    text = formatMoney(summary.balanceTotal, summary.currency),
                    color = colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MiuixBillCard(
    bill: BillEntry,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(bill.platform, colors.primary)
    val inflow = bill.amount.signum() > 0 && bill.kind != BillKind.ORDER && bill.kind != BillKind.INVOICE
    val icon: ImageVector = when (bill.kind) {
        BillKind.TOP_UP -> Icons.Rounded.Add
        BillKind.SUBSCRIPTION -> Icons.Rounded.AutoGraph
        BillKind.USAGE -> Icons.Rounded.Payments
        BillKind.REFUND -> Icons.Rounded.Backup
        BillKind.ADJUSTMENT -> Icons.Rounded.AccountBalanceWallet
        BillKind.ORDER -> Icons.Rounded.CreditCard
        BillKind.INVOICE -> Icons.AutoMirrored.Rounded.ReceiptLong
    }
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
        cornerRadius = 20.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(accent),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = bill.title,
                    color = colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                MiuixText(
                    text = "${if (bill.platform == Platform.OPENCODE) "OpenCode" else "DeepSeek"} · ${bill.detail}",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                MiuixText(
                    text = (if (inflow) "+" else "") + formatMoney(bill.amount, bill.currency),
                    color = if (inflow) colors.primary else colors.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                MiuixText(text = bill.dateLabel, color = colors.onSurfaceVariantSummary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun MiuixGoModelsEntryCard(
    goModels: List<GoModelInfo>,
    plan: GoPlanSelection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(Platform.OPENCODE, colors.primary)
    val preview = goModels
        .sortedWith(
            compareByDescending<GoModelInfo> { it.featured }
                .thenByDescending { it.monthlyUsageUsd[plan.key] ?: BigDecimal.ZERO },
        )
        .take(3)
    MiuixCard(
        modifier = modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "Go 模型列表",
                color = colors.onSurface,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            MiuixPill(text = "${goModels.size} 个模型", color = accent)
        }
        Spacer(Modifier.height(12.dp))
        if (expanded && preview.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(WideGridGap),
            ) {
                preview.forEach { model ->
                    val allowance = model.monthlyUsageUsd[plan.key]
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(18.dp))
                            .background(colors.secondaryContainer.copy(alpha = 0.72f))
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MiuixText(
                                text = model.name,
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(6.dp))
                            MiuixText(
                                text = if (model.free) "免费" else if (allowance != null) "$${formatUsdAmount(allowance)} / 月" else "—",
                                color = if (model.free) Color(0xFF34C759) else accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        MiuixText(
                            text = if (model.free || model.type == "embedding") {
                                "输入 ${formatPricePerMillion(model.inputPrice)} / 百万 Token"
                            } else {
                                "输入 ${formatPricePerMillion(model.inputPrice)} · 输出 ${formatPricePerMillion(model.outputPrice)} / 百万 Token"
                            },
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        } else {
            preview.forEachIndexed { index, model ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiuixText(
                        text = model.name,
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    val allowance = model.monthlyUsageUsd[plan.key]
                    MiuixText(
                        text = if (model.free) "限时免费" else if (allowance != null) "$${formatUsdAmount(allowance)} / 月" else "—",
                        color = if (model.free) Color(0xFF34C759) else accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                MiuixText(
                    text = if (model.free || model.type == "embedding") {
                        "输入 ${formatPricePerMillion(model.inputPrice)} / 百万 Token"
                    } else {
                        "输入 ${formatPricePerMillion(model.inputPrice)} · 输出 ${formatPricePerMillion(model.outputPrice)} / 百万 Token"
                    },
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "查看全部模型、额度与价格",
                color = colors.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            MiuixText(text = "›", color = colors.primary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
