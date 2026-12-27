package com.dafeiyu.bills.design.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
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
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

@Composable
internal fun AppleUsageScreen(
    data: DashboardData,
    expanded: Boolean,
    statusTop: Dp,
    bottomPadding: Dp,
) {
    var selectedPlatform by rememberSaveable { mutableIntStateOf(0) }
    var selectedMetric by rememberSaveable { mutableIntStateOf(0) }
    var showGoModels by rememberSaveable { mutableStateOf(false) }
    val platform = if (selectedPlatform == 0) Platform.OPENCODE else Platform.DEEPSEEK
    val usage = data.usage(platform)
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 18.dp,
            end = if (expanded) WideContentPadding else 18.dp,
            top = statusTop + 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(WideGridGap),
    ) {
        item { AppleScreenHeading(title = "用量") }
        item {
            AppleSegmentedControl(
                options = listOf("OpenCode", "DeepSeek"),
                selectedIndex = selectedPlatform,
                onSelected = {
                    selectedPlatform = it
                    selectedMetric = 0
                },
                modifier = if (expanded) Modifier.width(360.dp) else Modifier.fillMaxWidth(),
            )
        }
        if (usage == null) {
            if (platform == Platform.OPENCODE) {
                item {
                    AppleUsageEmpty(
                        title = "OpenCode 用量尚未同步",
                        message = "点击右上角刷新重试。",
                    )
                }
            } else {
                item {
                    AppleUsageEmpty(
                        title = "DeepSeek 用量尚未同步",
                        message = "点击右上角刷新重试；仍为空请重新登录。",
                    )
                }
            }
            if (platform == Platform.OPENCODE && data.goModels.isNotEmpty()) {
                item {
                    AppleGoModelsEntryCard(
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
                            AppleUsageSummaryCard(
                                usage = usage,
                                modifier = Modifier.weight(1.15f).fillMaxHeight(),
                            )
                            AppleTokenBreakdownCard(
                                usage = usage,
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    } else {
                        AppleUsageSummaryCard(usage = usage)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        AppleUsageTrendCard(
                            usage = usage,
                            metricIndex = selectedMetric,
                            onMetricChange = { selectedMetric = it },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            fillHeight = true,
                        )
                        AppleModelUsageCard(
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
                                AppleGoModelsEntryCard(
                                    goModels = goModels,
                                    plan = goPlanFor(data.summary(Platform.OPENCODE)),
                                    onClick = { showGoModels = true },
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    expanded = true,
                                )
                                AppleToolUsageCard(
                                    usage = usage,
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    expanded = true,
                                )
                            }
                        }
                        goModels.isNotEmpty() -> {
                            AppleGoModelsEntryCard(
                                goModels = goModels,
                                plan = goPlanFor(data.summary(Platform.OPENCODE)),
                                onClick = { showGoModels = true },
                                expanded = true,
                            )
                        }
                        hasTools -> {
                            AppleToolUsageCard(
                                usage = usage,
                                expanded = true,
                            )
                        }
                    }
                }
            }
        } else {
            item { AppleUsageSummaryCard(usage) }
            if (usage.models.any { it.totalTokens > 0L }) {
                item { AppleTokenBreakdownCard(usage) }
            }
            item {
                AppleUsageTrendCard(
                    usage = usage,
                    metricIndex = selectedMetric,
                    onMetricChange = { selectedMetric = it },
                )
            }
            item { AppleModelUsageCard(usage) }
            if (usage.tools.isNotEmpty()) {
                item { AppleToolUsageCard(usage) }
            }
            if (platform == Platform.OPENCODE && data.goModels.isNotEmpty()) {
                item {
                    AppleGoModelsEntryCard(
                        goModels = data.goModels,
                        plan = goPlanFor(data.summary(Platform.OPENCODE)),
                        onClick = { showGoModels = true },
                    )
                }
            }
        }
    }
    if (showGoModels && data.goModels.isNotEmpty()) {
        AppleGoModelsDialog(
            goModels = data.goModels,
            plan = goPlanFor(data.summary(Platform.OPENCODE)),
            onDismiss = { showGoModels = false },
        )
    }
}


@Composable
private fun AppleGoModelsEntryCard(
    goModels: List<GoModelInfo>,
    plan: GoPlanSelection,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val palette = AppleTheme.palette
    val accent = palette.teal
    val preview = goModels
        .sortedWith(
            compareByDescending<GoModelInfo> { it.featured }
                .thenByDescending { it.monthlyUsageUsd[plan.key] ?: BigDecimal.ZERO },
        )
        .take(3)
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
        onClick = onClick,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = "Go 模型列表", style = AppleType.headline.copy(color = palette.label), modifier = Modifier.weight(1f))
            AppleBadge(text = "${goModels.size} 个模型", color = accent)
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
                            .background(palette.secondaryFill.copy(alpha = if (palette.isDark) 0.72f else 0.62f))
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BasicText(
                                text = model.name,
                                style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicText(
                                text = if (model.free) "免费" else if (allowance != null) "$${formatUsdAmount(allowance)} / 月" else "—",
                                style = AppleType.footnote.copy(color = if (model.free) palette.green else accent, fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        BasicText(
                            text = if (model.free || model.type == "embedding") {
                                "输入 ${formatPricePerMillion(model.inputPrice)} / 百万 Token"
                            } else {
                                "输入 ${formatPricePerMillion(model.inputPrice)} · 输出 ${formatPricePerMillion(model.outputPrice)} / 百万 Token"
                            },
                            style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = 11.sp, lineHeight = 15.sp),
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
                    BasicText(
                        text = model.name,
                        style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    val allowance = model.monthlyUsageUsd[plan.key]
                    BasicText(
                        text = if (model.free) "限时免费" else if (allowance != null) "$${formatUsdAmount(allowance)} / 月" else "—",
                        style = AppleType.footnote.copy(color = if (model.free) palette.green else accent, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = if (model.free || model.type == "embedding") {
                        "输入 ${formatPricePerMillion(model.inputPrice)} / 百万 Token"
                    } else {
                        "输入 ${formatPricePerMillion(model.inputPrice)} · 输出 ${formatPricePerMillion(model.outputPrice)} / 百万 Token"
                    },
                    style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = 11.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        AppleHairline()
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "查看全部模型、额度与价格",
                style = AppleType.subheadline.copy(color = palette.blue, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.weight(1f),
            )
            BasicText(text = "›", style = AppleType.title3.copy(color = palette.blue))
        }
    }
}

@Composable
private fun appleUsageAccent(platform: Platform): Color {
    val palette = AppleTheme.palette
    return when (platform) {
        Platform.OPENCODE -> palette.teal
        Platform.DEEPSEEK -> if (palette.isDark) Color(0xFF7E95FF) else Color(0xFF4D6BFE)
    }
}

private fun appleUsageTitle(usage: PlatformUsage): String = when (usage.platform) {
    Platform.OPENCODE -> "OpenCode Go 用量"
    Platform.DEEPSEEK -> "DeepSeek 用量"
}

@Composable
private fun AppleUsageSummaryCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    val accent = appleUsageAccent(usage.platform)
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = appleUsageTitle(usage),
                style = AppleType.headline.copy(color = palette.label),
                modifier = Modifier.weight(1f),
            )
            usage.changePercent?.let { change ->
                val sign = if (change >= 0f) "+" else ""
                AppleBadge(
                    text = "较上期 " + sign + String.format(Locale.US, "%.1f", change) + "%",
                    color = if (change > 0f) palette.orange else palette.green,
                )
            } ?: usage.rangeLabel?.let { label ->
                AppleBadge(text = label, color = accent)
            }
        }
        usage.rangeLabel?.takeIf { usage.changePercent != null }?.let { label ->
            Spacer(Modifier.height(4.dp))
            BasicText(text = "统计范围：$label", style = AppleType.caption.copy(color = palette.secondaryLabel))
        }
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppleUsageMetric(
                label = "总 Token",
                value = formatTokenCount(usage.totalTokens),
                modifier = Modifier.weight(1f),
            )
            AppleUsageMetric(
                label = "请求数",
                value = formatRequestCount(usage.totalRequests),
                modifier = Modifier.weight(1f),
            )
            AppleUsageMetric(
                label = "费用",
                value = formatMoney(usage.totalCost, usage.currency),
                modifier = Modifier.weight(1f),
            )
        }
        usage.topModel?.takeIf { it.isNotBlank() }?.let { topModel ->
            Spacer(Modifier.height(15.dp))
            AppleHairline()
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "主要模型", style = AppleType.caption.copy(color = palette.secondaryLabel))
                Spacer(Modifier.weight(1f))
                BasicText(
                    text = modelDisplayName(topModel),
                    style = AppleType.subheadline.copy(color = accent, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (usage.platform == Platform.DEEPSEEK && (usage.toolCalls > 0L || usage.toolCost > BigDecimal.ZERO)) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(text = "工具调用", style = AppleType.caption.copy(color = palette.secondaryLabel))
                Spacer(Modifier.weight(1f))
                BasicText(
                    text = formatRequestCount(usage.toolCalls) + " 次 · " + formatMoney(usage.toolCost, usage.currency) + "（已计入总费用）",
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                )
            }
        }
    }
}

@Composable
private fun AppleUsageMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Column(modifier = modifier) {
        BasicText(text = label, style = AppleType.caption.copy(color = palette.secondaryLabel))
        Spacer(Modifier.height(5.dp))
        BasicText(
            text = value,
            style = AppleType.title2.copy(color = palette.label),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class TokenSegment(
    val label: String,
    val value: Long,
    val color: Color,
)

@Composable
private fun AppleTokenBreakdownCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    val input = usage.models.sumOf { it.inputTokens }
    val output = usage.models.sumOf { it.outputTokens }
    val cacheRead = usage.models.sumOf { it.cacheReadTokens }
    val cacheWrite = usage.models.sumOf { it.cacheWriteTokens }
    val total = input + output + cacheRead + cacheWrite
    if (total <= 0L) return
    val segments = if (usage.platform == Platform.DEEPSEEK) {
        listOf(
            TokenSegment("输入（命中缓存）", cacheRead, palette.teal),
            TokenSegment("输入（未命中缓存）", input, palette.blue),
            TokenSegment("输出", output, palette.orange),
        )
    } else {
        listOf(
            TokenSegment("输入", input, palette.blue),
            TokenSegment("缓存读取", cacheRead, palette.teal),
            TokenSegment("缓存写入", cacheWrite, palette.purple),
            TokenSegment("输出", output, palette.orange),
        )
    }.filter { it.value > 0L }
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = "Token 构成", style = AppleType.headline.copy(color = palette.label), modifier = Modifier.weight(1f))
            BasicText(text = "合计 " + formatTokenCount(total), style = AppleType.caption.copy(color = palette.secondaryLabel))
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
                BasicText(
                    text = segment.label,
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    modifier = Modifier.weight(1f),
                )
                BasicText(
                    text = formatTokenCount(segment.value),
                    style = AppleType.footnote.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                )
                Spacer(Modifier.width(8.dp))
                BasicText(
                    text = String.format(Locale.US, "%.1f%%", segment.value.toDouble() / total * 100.0),
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                )
            }
        }
    }
}

@Composable
private fun AppleUsageTrendCard(
    usage: PlatformUsage,
    metricIndex: Int,
    onMetricChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    val palette = AppleTheme.palette
    val accent = appleUsageAccent(usage.platform)
    var rangeIndex by rememberSaveable { mutableIntStateOf(0) }
    val rangeDays = if (rangeIndex == 0) 7 else 30
    val days = usage.daily.takeLast(rangeDays)
    val metricIsToken = metricIndex == 0
    val values = days.map { if (metricIsToken) it.tokens.toFloat() else it.cost.toFloat() }
    val maximum = values.maxOrNull()?.coerceAtLeast(1f) ?: 1f
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "近期趋势",
                style = AppleType.headline.copy(color = palette.label),
                modifier = Modifier.weight(1f),
            )
            AppleSegmentedControl(
                options = listOf("近 7 天", "近 30 天"),
                selectedIndex = rangeIndex,
                onSelected = { rangeIndex = it },
                modifier = Modifier.width(142.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppleSegmentedControl(
                options = listOf("Token", "费用"),
                selectedIndex = metricIndex,
                onSelected = onMetricChange,
                modifier = Modifier.width(150.dp),
            )
            if (rangeIndex == 1 && days.isNotEmpty()) {
                Spacer(Modifier.weight(1f))
                BasicText(
                    text = if (days.size < 30) "已同步 ${days.size} 天 · 左右滑动" else "左右滑动查看",
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        if (days.isEmpty()) {
            BasicText(
                text = "暂无日用量数据",
                style = AppleType.footnote.copy(color = palette.secondaryLabel),
            )
        } else {
            if (rangeIndex == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    days.forEach { point ->
                        AppleTrendBar(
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
                // 近 30 天：按可用天数生成定宽柱状条，原生横向滚动 + 惯性滑动，内容宽度刚好贴合最后一天，不产生右侧空白。
                val scrollState = rememberScrollState()
                LaunchedEffect(scrollState.maxValue) {
                    if (scrollState.maxValue > 0) scrollState.scrollTo(scrollState.maxValue)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    days.forEach { point ->
                        AppleTrendBar(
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
                    Spacer(Modifier.height(15.dp))
                }
                AppleHairline()
                Spacer(Modifier.height(11.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText(
                        text = "最近一天 " + shortDate(latest.date),
                        style = AppleType.caption.copy(color = palette.secondaryLabel),
                    )
                    BasicText(
                        text = formatTokenCount(latest.tokens) + " Token · " + formatRequestCount(latest.requests) + " 次 · " + formatMoney(latest.cost, usage.currency),
                        style = AppleType.caption.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleTrendBar(
    point: DailyUsagePoint,
    metricIsToken: Boolean,
    maximum: Float,
    accent: Color,
    currency: Currency,
    labelFontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    val value = if (metricIsToken) point.tokens.toFloat() else point.cost.toFloat()
    val fraction = if (value <= 0f) 0.03f else (value / maximum).coerceIn(0.04f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BasicText(
            text = if (metricIsToken) formatTokenCount(point.tokens) else compactMoney(point.cost, currency),
            style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = labelFontSize),
            maxLines = 1,
            softWrap = false,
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
                            Brush.verticalGradient(listOf(palette.tertiaryFill, palette.tertiaryFill))
                        } else {
                            Brush.verticalGradient(listOf(accent.copy(alpha = 0.58f), accent))
                        },
                    ),
            )
        }
        Spacer(Modifier.height(7.dp))
        BasicText(
            text = shortDate(point.date),
            style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = 10.sp),
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun AppleModelUsageCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = false,
) {
    val palette = AppleTheme.palette
    val accent = appleUsageAccent(usage.platform)
    val models = usage.models.sortedWith(
        compareByDescending<ModelUsageStat> { it.cost }.thenByDescending { it.totalTokens },
    )
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        BasicText(text = "模型用量", style = AppleType.headline.copy(color = palette.label))
        if (models.isEmpty()) {
            Spacer(Modifier.height(14.dp))
            BasicText(text = "暂无模型用量数据", style = AppleType.footnote.copy(color = palette.secondaryLabel))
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
                            .background(accent.copy(alpha = 0.12f))
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                    ) {
                        BasicText(
                            text = providerDisplayName(model.provider),
                            style = AppleType.caption.copy(color = accent, fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
                        )
                    }
                    Spacer(Modifier.width(7.dp))
                    BasicText(
                        text = modelDisplayName(model.model),
                        style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        text = formatMoney(model.cost, usage.currency),
                        style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.Bold),
                    )
                }
                Spacer(Modifier.height(8.dp))
                AppleMeter(progress = share, color = accent, trackColor = palette.secondaryFill, height = 6.dp)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    BasicText(
                        text = formatTokenCount(model.totalTokens) + " Token · " + formatRequestCount(model.requests) + " 次请求",
                        style = AppleType.caption.copy(color = palette.secondaryLabel),
                    )
                    BasicText(
                        text = "费用占比 " + (share * 100f).toInt() + "%",
                        style = AppleType.caption.copy(color = palette.secondaryLabel),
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
                    BasicText(
                        text = detailParts.joinToString(" · "),
                        style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = 11.sp),
                    )
                }
                if (index != shown.lastIndex) {
                    if (fillHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(15.dp))
                    AppleHairline()
                    if (fillHeight) Spacer(Modifier.weight(1f)) else Spacer(Modifier.height(16.dp))
                } else if (fillHeight) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun AppleToolUsageCard(
    usage: PlatformUsage,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val palette = AppleTheme.palette
    val accent = appleUsageAccent(usage.platform)
    val tools = usage.tools.sortedWith(compareByDescending<ToolUsageStat> { it.cost }.thenByDescending { it.calls })
    val totalCalls = tools.fold(0L) { acc, tool -> acc + tool.calls }.coerceAtLeast(usage.toolCalls)
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        BasicText(text = "工具调用", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppleUsageMetric(
                label = "调用次数",
                value = formatRequestCount(totalCalls) + " 次",
                modifier = Modifier.weight(1f),
            )
            AppleUsageMetric(
                label = "工具费用",
                value = formatMoney(usage.toolCost, usage.currency),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(14.dp))
        AppleHairline()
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
                                AppleToolUsageLine(
                                    tool = tool,
                                    currency = usage.currency,
                                    accent = accent,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(palette.secondaryFill.copy(alpha = if (palette.isDark) 0.72f else 0.62f))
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
                AppleToolUsageLine(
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
private fun AppleToolUsageLine(
    tool: ToolUsageStat,
    currency: Currency,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(accent),
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = toolDisplayName(tool.name),
                style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
            )
            val localized = toolDisplayName(tool.name)
            if (localized != tool.name) {
                BasicText(
                    text = tool.name,
                    style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = 11.sp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            BasicText(
                text = formatRequestCount(tool.calls) + " 次",
                style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
            )
            BasicText(
                text = formatMoney(tool.cost, currency),
                style = AppleType.caption.copy(color = palette.secondaryLabel),
            )
        }
    }
}

@Composable
private fun AppleUsageEmpty(title: String, message: String) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        BasicText(text = title, style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(5.dp))
        BasicText(text = message, style = AppleType.footnote.copy(color = palette.secondaryLabel))
    }
}

private fun compactMoney(value: BigDecimal, currency: Currency): String {
    val amount = value.abs()
    val prefix = if (value.signum() < 0) "-" else ""
    return when {
        amount >= BigDecimal("1000") -> prefix + currency.symbol + amount.divide(BigDecimal("1000"), 1, RoundingMode.HALF_UP).toPlainString() + "K"
        else -> prefix + currency.symbol + amount.setScale(2, RoundingMode.HALF_UP).toPlainString()
    }
}

private fun shortDate(value: String): String {
    val trimmed = value.take(10)
    return if (trimmed.length >= 10) trimmed.substring(5, 10).replace('-', '/') else trimmed
}
