package com.dafeiyu.bills.design.miuix

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix / HyperOS 风格的分段选择器。
 *
 * 严格沿用 Miuix 官方 TabRow 的中性色语言：浅色为浅灰轨道 + 白色滑块，深色为深灰轨道 + 中性灰滑块，
 * 选中项用加粗文字表达，不使用蓝色实心胶囊（那是 iOS 的强调方式）。圆角与描边使用 Miuix 的
 * squircle 修饰符，与 HyperOS 的连续圆角保持一致。
 */
@Composable
internal fun MiuixSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    height: Dp = if (compact) 38.dp else 44.dp,
) {
    if (options.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    val lightTheme = colors.surfaceContainer.luminance() > 0.5f
    val outerRadius = if (compact) 12.dp else 16.dp
    val innerRadius = if (compact) 9.dp else 12.dp
    val inset = if (compact) 2.dp else 3.dp
    val trackColor = colors.surfaceContainerHigh
    val selectedColor = if (lightTheme) colors.surfaceContainer else colors.secondaryContainer
    val selectedTextColor = colors.onSurface
    val unselectedTextColor = colors.onSurfaceVariantSummary
    val count = options.size
    val selectedClamped = selectedIndex.coerceIn(0, count - 1)
    val baseModifier = if (compact) modifier else modifier.fillMaxWidth()
    BoxWithConstraints(
        modifier = baseModifier
            .height(height)
            .squircleBackground(trackColor, outerRadius)
            .squircleBorder(
                width = 0.75.dp,
                color = colors.outline.copy(alpha = if (lightTheme) 0.55f else 0.45f),
                cornerRadius = outerRadius,
            ),
    ) {
        val segmentWidth = (maxWidth - inset * 2) / count
        val indicatorOffset by animateDpAsState(
            targetValue = inset + segmentWidth * selectedClamped,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = 500f),
            label = "miuix-segment-offset",
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset, y = inset)
                .width(segmentWidth)
                .height(maxHeight - inset * 2)
                .squircleClip(innerRadius)
                .squircleBackground(selectedColor, innerRadius),
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(inset).selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { if (!selected) onSelected(index) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    MiuixText(
                        text = label,
                        color = if (selected) selectedTextColor else unselectedTextColor,
                        fontSize = if (compact) 13.sp else 14.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
