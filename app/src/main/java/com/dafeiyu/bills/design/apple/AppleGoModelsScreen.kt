package com.dafeiyu.bills.design.apple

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
import androidx.compose.foundation.text.BasicText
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
import java.math.BigDecimal

private val FILTER_LABELS = listOf("全部", "对话", "决策", "嵌入")
private val FILTER_TYPES = listOf("", "chat", "decision", "embedding")

@Composable
internal fun AppleGoModelsDialog(
    goModels: List<GoModelInfo>,
    plan: GoPlanSelection,
    onDismiss: () -> Unit,
) {
    val palette = AppleTheme.palette
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val filtered = remember(goModels, filter) {
        val type = FILTER_TYPES[filter]
        if (type.isEmpty()) goModels else goModels.filter { it.type.equals(type, ignoreCase = true) }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val view = LocalView.current
        val dark = palette.isDark
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(palette.background),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = statusTop + 4.dp,
                bottom = navBottom + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        text = "‹ 用量",
                        style = AppleType.headline.copy(color = palette.blue),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                    )
                    Spacer(Modifier.weight(1f))
                    BasicText(
                        text = "共 ${goModels.size} 个模型",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                }
            }
            item {
                Column {
                    BasicText(text = "Go 模型与价格", style = AppleType.largeTitle.copy(color = palette.label))
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = "当前套餐：${plan.label}",
                        style = AppleType.subheadline.copy(color = palette.secondaryLabel),
                    )
                }
            }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(22.dp),
                ) {
                    BasicText(text = "额度与计费说明", style = AppleType.headline.copy(color = palette.label))
                    Spacer(Modifier.height(5.dp))
                    BasicText(
                        text = "月度额度：当月只用该模型时套餐可覆盖的用量金额（USD），所有模型共享同一份额度。价格为每 100 万 Token 的美元单价。",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                }
            }
            item {
                AppleSegmentedControl(
                    options = FILTER_LABELS,
                    selectedIndex = filter,
                    onSelected = { filter = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (filtered.isEmpty()) {
                item {
                    AppleCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(18.dp), shape = RoundedCornerShape(22.dp)) {
                        BasicText(text = "暂无该类型的 Go 模型", style = AppleType.headline.copy(color = palette.label))
                    }
                }
            }
            items(filtered, key = { it.id }) { model ->
                AppleGoModelCard(model = model, plan = plan)
            }
            item {
                BasicText(
                    text = "额度与价格以 OpenCode 官方为准；高峰时段部分模型按倍率计费。",
                    style = AppleType.caption.copy(color = palette.tertiaryLabel),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun AppleGoModelCard(
    model: GoModelInfo,
    plan: GoPlanSelection,
) {
    val palette = AppleTheme.palette
    val allowance = model.monthlyUsageUsd[plan.key]
    val allowanceText = when {
        model.free -> "免费"
        allowance != null -> "$${formatUsdAmount(allowance)}"
        else -> "—"
    }
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = model.name,
                    style = AppleType.headline.copy(color = palette.label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = "${model.provider} · ${goModelTypeLabel(model.type)}" + buildContextSuffix(model),
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                BasicText(
                    text = allowanceText,
                    style = AppleType.title2.copy(
                        color = if (model.free) palette.green else palette.label,
                        fontWeight = FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                BasicText(
                    text = if (model.free) "限时免费" else "${plan.label} 月度额度",
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                )
            }
        }
        if (model.featured || model.free || model.limitedRegions || model.beta) {
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (model.featured) AppleModelTag(text = "主力", color = palette.blue)
                if (model.free) AppleModelTag(text = "免费", color = palette.green)
                if (model.beta) AppleModelTag(text = "测试版", color = palette.purple)
                if (model.limitedRegions) AppleModelTag(text = "限地区", color = palette.orange)
                if (model.requiresTraining) AppleModelTag(text = "需允许训练数据", color = palette.orange)
            }
        }
        Spacer(Modifier.height(10.dp))
        AppleHairline()
        Spacer(Modifier.height(9.dp))
        if (model.free) {
            BasicText(
                text = "活动期内免费使用，不消耗 Go 月度额度",
                style = AppleType.footnote.copy(color = palette.green, fontWeight = FontWeight.Medium),
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ApplePriceItem(label = "输入", value = formatPricePerMillion(model.inputPrice), modifier = Modifier.weight(1f))
                if (model.type != "embedding" && (model.outputPrice ?: BigDecimal.ZERO) > BigDecimal.ZERO) {
                    ApplePriceItem(label = "输出", value = formatPricePerMillion(model.outputPrice), modifier = Modifier.weight(1f))
                }
                if (model.cacheReadPrice != null) {
                    ApplePriceItem(label = "缓存命中", value = formatPricePerMillion(model.cacheReadPrice), modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(3.dp))
            BasicText(
                text = "每 100 万 Token 的美元价格" + (model.peakMultiplier?.let { " · 工作日高峰时段 ×${it.stripTrailingZeros().toPlainString()}" } ?: ""),
                style = AppleType.caption.copy(color = palette.tertiaryLabel),
            )
        }
        if (!model.free) {
            Spacer(Modifier.height(9.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                PLAN_KEYS.forEach { key ->
                    val value = model.monthlyUsageUsd[key] ?: return@forEach
                    val active = key == plan.key
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (active) palette.blue.copy(alpha = 0.13f) else palette.secondaryFill)
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                    ) {
                        BasicText(
                            text = "${goPlanShortLabel(key)} $${formatUsdAmount(value)}",
                            style = AppleType.caption.copy(
                                color = if (active) palette.blue else palette.secondaryLabel,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                fontSize = 10.sp,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

private val PLAN_KEYS = listOf("go", "go-plus", "go-teams")

private fun buildContextSuffix(model: GoModelInfo): String {
    val parts = mutableListOf<String>()
    formatModelLimit(model.contextWindow)?.let { parts += "上下文 $it" }
    return if (parts.isEmpty()) "" else " · " + parts.joinToString(" · ")
}

@Composable
private fun ApplePriceItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Column(modifier = modifier) {
        BasicText(text = label, style = AppleType.caption.copy(color = palette.secondaryLabel, fontSize = 10.sp))
        Spacer(Modifier.height(1.dp))
        BasicText(
            text = value,
            style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
private fun AppleModelTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        BasicText(
            text = text,
            style = AppleType.caption.copy(color = color, fontWeight = FontWeight.SemiBold, fontSize = 10.sp),
            maxLines = 1,
        )
    }
}
