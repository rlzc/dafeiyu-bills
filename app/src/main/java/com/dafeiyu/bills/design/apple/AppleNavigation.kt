package com.dafeiyu.bills.design.apple

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.ui.MainTab
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import kotlin.math.abs

/**
 * iOS 26 风格悬浮标签栏：清透玻璃（Clear）+ 环境色折射 + 高光提亮。
 * 选中指示块为蓝色玻璃胶囊，切换时带弹性滑动与轻微拉伸，而不是原地淡入淡出。
 */
@Composable
fun AppleGlassTabBar(
    selected: MainTab,
    onSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    val tabs = MainTab.entries
    GlassSurface(
        modifier = modifier.height(66.dp),
        shape = ContinuousRoundedRectangle(33.dp),
        material = NavigationGlassMaterial.Clear,
        navigationSurfaceColor = if (palette.isDark) Color(0x66101824) else Color(0x40FFFFFF),
        navigationSurfaceAlphaMultiplier = if (palette.isDark) 1.0f else 0.85f,
        opticalHighlightBoost = if (palette.isDark) 0.40f else 0.55f,
        preserveBackdropColors = true,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val count = tabs.size
            val spacing = 3.dp
            val itemWidth = (maxWidth - spacing * (count - 1)) / count
            val indicatorShape = ContinuousRoundedRectangle(27.dp)
            val targetOffset = (itemWidth + spacing) * selected.ordinal
            val indicatorOffset by animateDpAsState(
                targetValue = targetOffset,
                animationSpec = spring(dampingRatio = 0.90f, stiffness = 300f),
                label = "apple-tab-indicator-offset",
            )
            // 胶囊保持完整轮廓，只在高速位移时轻微拉长；不再叠加大幅形变或点击水波纹。
            val lag = abs((indicatorOffset - targetOffset).value) / itemWidth.value.coerceAtLeast(1f)
            val stretch = lag.coerceIn(0f, 1f)
            val indicatorWidth = itemWidth + 6.dp * stretch
            val indicatorX = indicatorOffset - 3.dp * stretch
            Box(
                modifier = Modifier
                    .offset(x = indicatorX)
                    .width(indicatorWidth)
                    .fillMaxHeight()
                    .clip(indicatorShape),
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                    if (palette.isDark) {
                        // 深色：半透明染色玻璃，让下层 Clear Glass 的真实折射透出来。
                        // 只保留内侧的柔和受光与细边，不画外投影或发光光圈。
                        val tintStops = arrayOf(
                            0f to Color(0xFF7CC0FF).copy(alpha = 0.46f),
                            0.48f to Color(0xFF4E9CEC).copy(alpha = 0.42f),
                            1f to Color(0xFF2C7DD6).copy(alpha = 0.38f),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(colorStops = tintStops),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.18f),
                                0.26f to Color.White.copy(alpha = 0.035f),
                                0.50f to Color.Transparent,
                                1f to Color.Transparent,
                            ),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.12f),
                                    Color.White.copy(alpha = 0.07f),
                                ),
                            ),
                            cornerRadius = radius,
                            style = Stroke(width = 0.85.dp.toPx()),
                        )
                    } else {
                        // 浅色：白玻璃 + 顶部柔光 + 细亮边（与分段控件、主按钮同一配方）
                        val stops = arrayOf(
                            0f to Color(0xFFFFFFFF).copy(alpha = 0.90f),
                            0.28f to Color(0xFFF7F8FC).copy(alpha = 0.86f),
                            0.78f to Color(0xFFEDF0F6).copy(alpha = 0.84f),
                            1f to Color(0xFFE3E8F1).copy(alpha = 0.86f),
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(colorStops = stops),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                0f to Color.White.copy(alpha = 0.75f),
                                0.26f to Color.White.copy(alpha = 0.12f),
                                0.55f to Color.Transparent,
                                1f to Color.Transparent,
                            ),
                            size = Size(size.width, size.height),
                            cornerRadius = radius,
                        )
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.White.copy(alpha = 0.98f), Color.White.copy(alpha = 0.55f), Color(0xFFB8C2D6).copy(alpha = 0.55f)),
                            ),
                            cornerRadius = radius,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                val step = itemWidth + spacing
                val indicatorCenter = indicatorOffset + itemWidth / 2
                tabs.forEachIndexed { index, tab ->
                    val itemCenter = step * index + itemWidth / 2
                    val activeFraction = (
                        1f - abs((indicatorCenter - itemCenter).value) /
                            step.value.coerceAtLeast(1f)
                    ).coerceIn(0f, 1f)
                    AppleTabItem(
                        tab = tab,
                        selected = tab == selected,
                        activeFraction = activeFraction,
                        onClick = { onSelected(tab) },
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleTabItem(
    tab: MainTab,
    selected: Boolean,
    activeFraction: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    val noRippleInteraction = remember { MutableInteractionSource() }
    val activeColor = if (palette.isDark) Color(0xFFF4F8FF) else Color(0xFF0062D6)
    // 图标和文字跟随移动胶囊的位置连续着色：胶囊滑到哪一项，哪一项才亮起，
    // 不再在点击瞬间提前/滞后切换，避免“背景自己先跑、字样原地闪变”。
    val contentColor = lerp(
        palette.secondaryLabel,
        activeColor,
        activeFraction.coerceIn(0f, 1f),
    )
    val emphasized = activeFraction >= 0.55f
    Column(
        modifier = modifier
            .clip(ContinuousRoundedRectangle(27.dp))
            .semantics { this.selected = selected }
            .clickable(
                interactionSource = noRippleInteraction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Image(
            imageVector = tab.icon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(contentColor),
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(3.dp))
        BasicText(
            text = tab.label,
            style = AppleType.caption.copy(
                color = contentColor,
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun AppleGlassNavigationRail(
    selected: MainTab,
    onSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    GlassSurface(
        modifier = modifier.width(88.dp),
        shape = ContinuousRoundedRectangle(44.dp),
        material = NavigationGlassMaterial.Clear,
        navigationSurfaceColor = if (palette.isDark) Color(0x66101824) else Color(0x40FFFFFF),
        navigationSurfaceAlphaMultiplier = if (palette.isDark) 1.0f else 0.85f,
        opticalHighlightBoost = if (palette.isDark) 0.40f else 0.55f,
        preserveBackdropColors = true,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(palette.blue, palette.blue.copy(alpha = 0.72f)))),
                contentAlignment = Alignment.Center,
            ) {
                BasicText(
                    text = "鱼",
                    style = AppleType.headline.copy(color = Color.White, fontWeight = FontWeight.Bold),
                )
            }
            Spacer(Modifier.height(8.dp))
            MainTab.entries.forEach { tab ->
                val selectedItem = tab == selected
                val contentColor by animateColorAsState(
                    targetValue = if (selectedItem) (if (palette.isDark) Color(0xFFF2F7FF) else Color(0xFF0062D6)) else palette.secondaryLabel,
                    label = "apple-rail-color",
                )
                val pillBrush = if (selectedItem) {
                    if (palette.isDark) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF7CC0FF).copy(alpha = 0.46f),
                                Color(0xFF4E9CEC).copy(alpha = 0.42f),
                                Color(0xFF2C7DD6).copy(alpha = 0.38f),
                            ),
                        )
                    } else {
                        Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.92f), Color(0xFFECF0F7).copy(alpha = 0.88f)))
                    }
                } else {
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(ContinuousRoundedRectangle(22.dp))
                        .background(pillBrush)
                        .then(
                            if (selectedItem) {
                                Modifier.border(
                                    0.75.dp,
                                    if (palette.isDark) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.95f),
                                    ContinuousRoundedRectangle(22.dp),
                                )
                            } else {
                                Modifier
                            },
                        )
                        .clickable(role = Role.Tab) { onSelected(tab) }
                        .padding(vertical = 9.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        imageVector = tab.icon,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(contentColor),
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    BasicText(
                        text = tab.label,
                        style = AppleType.caption.copy(
                            color = contentColor,
                            fontWeight = if (selectedItem) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
