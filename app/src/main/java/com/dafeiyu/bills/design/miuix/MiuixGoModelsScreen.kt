package com.dafeiyu.bills.design.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.model.GoModelInfo
import com.dafeiyu.bills.ui.GoPlanSelection
import com.dafeiyu.bills.ui.formatModelLimit
import com.dafeiyu.bills.ui.formatPricePerMillion
import com.dafeiyu.bills.ui.formatUsdAmount
import com.dafeiyu.bills.ui.goModelTypeLabel
import com.dafeiyu.bills.ui.goPlanShortLabel
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.math.BigDecimal

private val MIUI_FILTER_LABELS = listOf("全部", "对话", "决策", "嵌入")
private val MIUI_FILTER_TYPES = listOf("", "chat", "decision", "embedding")
private val MIUI_PLAN_KEYS = listOf("go", "go-plus", "go-teams")

@Composable
internal fun MiuixGoModelsDialog(
    goModels: List<GoModelInfo>,
    plan: GoPlanSelection,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val filtered = remember(goModels, filter) {
        val type = MIUI_FILTER_TYPES[filter]
        if (type.isEmpty()) goModels else goModels.filter { it.type.equals(type, ignoreCase = true) }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val view = LocalView.current
        val lightTheme = colors.surfaceContainer.luminance() > 0.5f
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = lightTheme
                controller.isAppearanceLightNavigationBars = lightTheme
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(colors.surface),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = statusTop + 6.dp,
                bottom = navBottom + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiuixText(
                        text = "‹ 用量",
                        color = colors.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    MiuixText(
                        text = "共 ${goModels.size} 个模型",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                }
            }
            item {
                Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                    MiuixText(
                        text = "Go 模型与价格",
                        color = colors.onSurface,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.height(4.dp))
                    MiuixText(
                        text = "当前套餐：${plan.label}",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 13.sp,
                    )
                }
            }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 22.dp,
                ) {
                    MiuixText(text = "额度与计费说明", color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(5.dp))
                    MiuixText(
                        text = "月度额度：当月只用该模型时套餐可覆盖的用量金额（USD），所有模型共享同一份额度。价格为每 100 万 Token 的美元单价。",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                    )
                }
            }
            item {
                MiuixSegmentedControl(
                    options = MIUI_FILTER_LABELS,
                    selectedIndex = filter,
                    onSelected = { filter = it },
                )
            }
            if (filtered.isEmpty()) {
                item {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(18.dp),
                        cornerRadius = 22.dp,
                    ) {
                        MiuixText(text = "暂无该类型的 Go 模型", color = colors.onSurface, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            items(filtered, key = { it.id }) { model ->
                MiuixGoModelCard(model = model, plan = plan)
            }
            item {
                MiuixText(
                    text = "额度与价格以 OpenCode 官方为准；高峰时段部分模型按倍率计费。",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun MiuixGoModelCard(
    model: GoModelInfo,
    plan: GoPlanSelection,
) {
    val colors = MiuixTheme.colorScheme
    val accent = colors.primary
    val allowance = model.monthlyUsageUsd[plan.key]
    val allowanceText = when {
        model.free -> "免费"
        allowance != null -> "$${formatUsdAmount(allowance)}"
        else -> "—"
    }
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 22.dp,
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = model.name,
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                MiuixText(
                    text = "${model.provider} · ${goModelTypeLabel(model.type)}" + miuixContextSuffix(model),
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                MiuixText(
                    text = allowanceText,
                    color = if (model.free) Color(0xFF34C759) else colors.onSurface,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
                MiuixText(
                    text = if (model.free) "限时免费" else "${plan.label} 月度额度",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }
        if (model.featured || model.free || model.limitedRegions || model.beta || model.requiresTraining) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (model.featured) MiuixModelTag(text = "主力", color = accent)
                if (model.free) MiuixModelTag(text = "免费", color = Color(0xFF34C759))
                if (model.beta) MiuixModelTag(text = "测试版", color = Color(0xFFAF52DE))
                if (model.limitedRegions) MiuixModelTag(text = "限地区", color = Color(0xFFFF9500))
                if (model.requiresTraining) MiuixModelTag(text = "需允许训练数据", color = Color(0xFFFF9500))
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
        Spacer(Modifier.height(9.dp))
        if (model.free) {
            MiuixText(
                text = "活动期内免费使用，不消耗 Go 月度额度",
                color = Color(0xFF34C759),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MiuixPriceItem(label = "输入", value = formatPricePerMillion(model.inputPrice), modifier = Modifier.weight(1f))
                if (model.type != "embedding" && (model.outputPrice ?: BigDecimal.ZERO) > BigDecimal.ZERO) {
                    MiuixPriceItem(label = "输出", value = formatPricePerMillion(model.outputPrice), modifier = Modifier.weight(1f))
                }
                if (model.cacheReadPrice != null) {
                    MiuixPriceItem(label = "缓存命中", value = formatPricePerMillion(model.cacheReadPrice), modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(3.dp))
            MiuixText(
                text = "每 100 万 Token 的美元价格" + (model.peakMultiplier?.let { " · 工作日高峰时段 ×${it.stripTrailingZeros().toPlainString()}" } ?: ""),
                color = colors.onSurfaceVariantSummary,
                fontSize = 11.sp,
            )
        }
        if (!model.free) {
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                MIUI_PLAN_KEYS.forEach { key ->
                    val value = model.monthlyUsageUsd[key] ?: return@forEach
                    val active = key == plan.key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) accent.copy(alpha = 0.16f) else colors.secondaryContainer)
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        MiuixText(
                            text = "${goPlanShortLabel(key)} $${formatUsdAmount(value)}",
                            color = if (active) accent else colors.onSurfaceVariantSummary,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private fun miuixContextSuffix(model: GoModelInfo): String {
    val parts = mutableListOf<String>()
    formatModelLimit(model.contextWindow)?.let { parts += "上下文 $it" }
    return if (parts.isEmpty()) "" else " · " + parts.joinToString(" · ")
}

@Composable
private fun MiuixPriceItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier) {
        MiuixText(text = label, color = colors.onSurfaceVariantSummary, fontSize = 10.sp)
        Spacer(Modifier.height(1.dp))
        MiuixText(
            text = value,
            color = colors.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiuixModelTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        MiuixText(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
