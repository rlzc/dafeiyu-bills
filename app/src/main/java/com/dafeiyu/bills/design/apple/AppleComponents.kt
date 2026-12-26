package com.dafeiyu.bills.design.apple

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow

@Composable
fun LiquidGlassHost(
    modifier: Modifier = Modifier,
    sampledContent: @Composable () -> Unit,
    overlayContent: @Composable BoxScope.(Backdrop) -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .layerBackdrop(backdrop),
        ) {
            sampledContent()
        }
        overlayContent(backdrop)
    }
}

@Composable
fun Modifier.appleLiquidGlass(
    backdrop: Backdrop,
    shape: Shape,
    tint: Color = AppleTheme.palette.glassTint,
    blurRadius: Dp = 16.dp,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 20.dp,
    elevation: Dp = 16.dp,
    chromaticAberration: Boolean = true,
    highlightAlpha: Float = 0.9f,
): Modifier {
    val palette = AppleTheme.palette
    return drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            vibrancy()
            blur(blurRadius.toPx())
            if (refractionHeight > 0.dp && refractionAmount > 0.dp) {
                lens(
                    refractionHeight = refractionHeight.toPx(),
                    refractionAmount = refractionAmount.toPx(),
                    chromaticAberration = chromaticAberration,
                )
            }
        },
        highlight = {
            Highlight.Ambient.copy(
                alpha = if (palette.isDark) highlightAlpha * 0.9f else highlightAlpha,
            )
        },
        shadow = {
            Shadow(
                radius = elevation,
                color = Color.Black.copy(alpha = if (palette.isDark) 0.34f else 0.14f),
            )
        },
        onDrawSurface = {
            drawRect(tint)
        },
    )
}

@Composable
fun AppleGlassSurface(
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(30.dp),
    tint: Color = AppleTheme.palette.glassTint,
    blurRadius: Dp = 18.dp,
    refractionHeight: Dp = 16.dp,
    refractionAmount: Dp = 20.dp,
    elevation: Dp = 16.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.appleLiquidGlass(
            backdrop = backdrop,
            shape = shape,
            tint = tint,
            blurRadius = blurRadius,
            refractionHeight = refractionHeight,
            refractionAmount = refractionAmount,
            elevation = elevation,
        ),
        content = content,
    )
}

@Composable
fun AppleGlassIconButton(
    backdrop: Backdrop,
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconTint: Color = AppleTheme.palette.label,
    tint: Color = AppleTheme.palette.glassTintStrong,
) {
    val shape = CircleShape
    Box(
        modifier = modifier
            .size(size)
            .appleLiquidGlass(
                backdrop = backdrop,
                shape = shape,
                tint = tint,
                blurRadius = 14.dp,
                refractionHeight = 10.dp,
                refractionAmount = 14.dp,
                elevation = 12.dp,
            )
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.foundation.Image(
            imageVector = icon,
            contentDescription = contentDescription,
            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(iconTint),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun AppleCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    shape: Shape = RoundedCornerShape(26.dp),
    color: Color = AppleTheme.palette.card,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = AppleTheme.palette
    val interactionSource = remember { MutableInteractionSource() }
    val base = modifier
        .shadow(
            elevation = if (palette.isDark) 0.dp else 2.dp,
            shape = shape,
            ambientColor = Color.Black.copy(alpha = 0.05f),
            spotColor = Color.Black.copy(alpha = 0.06f),
            clip = false,
        )
        .clip(shape)
        .background(color)
        .border(0.5.dp, palette.cardBorder, shape)
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        )
    Column(
        modifier = base.padding(padding),
        content = content,
    )
}

@Composable
fun ApplePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val palette = AppleTheme.palette
    val dark = palette.isDark
    val shape = CircleShape
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 与底部悬浮栏选中块同一块中性玻璃：浅色白玻璃 / 深色烟玻璃；不铺彩色底，只让图标与文字用强调蓝。
        Canvas(modifier = Modifier.matchParentSize()) {
            if (enabled) {
                drawNeutralGlassCapsule(dark = dark)
            } else {
                drawRoundRect(
                    color = palette.tertiaryFill.copy(alpha = 0.7f),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val contentColor = when {
                !enabled -> palette.tertiaryLabel
                dark -> Color.White
                else -> Color(0xFF0062D6)
            }
            if (icon != null) {
                androidx.compose.foundation.Image(
                    imageVector = icon,
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(contentColor),
                    modifier = Modifier.size(19.dp),
                )
                Spacer(Modifier.width(8.dp))
            }
            BasicText(
                text = text,
                style = AppleType.headline.copy(color = contentColor),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AppleSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val palette = AppleTheme.palette
    val dark = palette.isDark
    val shape = CircleShape
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            if (enabled) {
                drawNeutralGlassCapsule(dark = dark)
            } else {
                drawRoundRect(
                    color = palette.tertiaryFill.copy(alpha = 0.7f),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f),
                )
            }
        }
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val contentColor = when {
                !enabled -> palette.tertiaryLabel
                dark -> Color.White
                else -> Color(0xFF0062D6)
            }
            if (icon != null) {
                androidx.compose.foundation.Image(
                    imageVector = icon,
                    contentDescription = null,
                    colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(contentColor),
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            BasicText(
                text = text,
                style = AppleType.subheadline.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AppleSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = AppleTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            text = title,
            style = AppleType.title2.copy(color = palette.label),
        )
        if (actionLabel != null && onAction != null) {
            BasicText(
                text = actionLabel,
                style = AppleType.subheadline.copy(color = palette.blue),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
fun AppleBadge(
    text: String,
    color: Color = AppleTheme.palette.blue,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = AppleType.caption.copy(color = color, fontWeight = FontWeight.SemiBold),
            maxLines = 1,
        )
    }
}

@Composable
fun AppleMeter(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    trackColor: Color = AppleTheme.palette.secondaryFill,
    height: Dp = 8.dp,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f),
        label = "apple-meter",
    )
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        val radius = size.height / 2f
        drawRoundRect(
            color = trackColor,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
        )
        if (animated > 0f) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(color.copy(alpha = 0.82f), color),
                ),
                size = Size(size.width * animated, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius, radius),
            )
        }
    }
}

/**
 * 中性清透玻璃胶囊（主/次按钮和浅色分段选中块共用）。
 * 浅色：均匀的近白半透明填充 + 干净细边，不再叠竖向灰渐变、内阴影或高光带。
 * 深色：系统蓝纯色 + 极细边，保持内容层控件简洁稳定。
 */
private fun DrawScope.drawNeutralGlassCapsule(dark: Boolean) {
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    if (dark) {
        drawRoundRect(
            color = Color(0xFF0A84FF),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.08f),
            cornerRadius = radius,
            style = Stroke(width = 0.8.dp.toPx()),
        )
        return
    }
    // 均匀的白色玻璃本体；透明度让下方卡片/背景自然透出，避免“上白下灰”的脏感。
    drawRoundRect(
        color = Color.White.copy(alpha = 0.90f),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = Color(0xFFCFD3DA).copy(alpha = 0.72f),
        cornerRadius = radius,
        style = Stroke(width = 0.8.dp.toPx()),
    )
}

/**
 * 分段控件的选中块：浅色复用均匀的近白中性玻璃胶囊；深色是系统蓝纯色 + 极细边。
 * 深色不做渐变、高光带或发亮描边，避免出现“光晕感”。
 */
private fun DrawScope.drawSegmentedGlassIndicator(dark: Boolean) {
    if (!dark) {
        drawNeutralGlassCapsule(false)
        return
    }
    val radius = CornerRadius(size.height / 2f, size.height / 2f)
    drawRoundRect(
        color = Color(0xFF0A84FF),
        cornerRadius = radius,
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.08f),
        cornerRadius = radius,
        style = Stroke(width = 0.8.dp.toPx()),
    )
}

/**
 * 分段控件：内容层使用干净的中性玻璃/标准材质，不铺花哨颜色。
 * - 浅色轨道：均匀的 #E8E8ED 中性填充 + 细边，不再使用多段灰渐变、内阴影或反光带。
 * - 浅色选中块：均匀近白玻璃 + 细边；深色选中块：系统蓝纯色 + 极细白边。
 * - 文字：选中用主标签色（黑/白），未选中用中性灰；不使用强调色。
 * - 不使用投影绘制，点击也没有系统 ripple（interactionSource 复用 + indication = null），
 *   左右切换时只有胶囊本体的滑动/轻微拉伸，不出现方框阴影或矩形水波纹。
 */
@Composable
fun AppleSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val palette = AppleTheme.palette
    val dark = palette.isDark
    val selectedText = palette.label
    val unselectedText = if (dark) Color(0xFFB9BEC9) else Color(0xFF6B7280)
    val noRippleInteraction = remember { MutableInteractionSource() }
    BoxWithConstraints(
        modifier = modifier
            .height(36.dp)
            .clip(CircleShape),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val radius = CornerRadius(size.height / 2f, size.height / 2f)
            if (dark) {
                // 深色轨道：纯色深灰蓝槽 + 一道极细边，干净利落，不做渐变/内发光
                drawRoundRect(
                    color = Color(0xFF24272F),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.06f),
                    cornerRadius = radius,
                    style = Stroke(width = 0.8.dp.toPx()),
                )
            } else {
                // 浅色轨道使用均匀的系统中性填充（约等于 #767680 @ 12% 叠在白卡上），
                // 不画灰阶渐变、内阴影或反光带，保持 iOS 分段控件干净一致的底色。
                drawRoundRect(
                    color = Color(0xFFE8E8ED),
                    cornerRadius = radius,
                )
                drawRoundRect(
                    color = Color(0xFFD1D3DA).copy(alpha = 0.55f),
                    cornerRadius = radius,
                    style = Stroke(width = 0.65.dp.toPx()),
                )
            }
        }
        val count = options.size
        val inset = 3.dp
        val segmentWidth = (maxWidth - inset * 2) / count
        val clamped = selectedIndex.coerceIn(0, count - 1)
        val targetOffset = inset + segmentWidth * clamped
        val indicatorOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = spring(dampingRatio = 0.76f, stiffness = 400f),
            label = "apple-segment-offset",
        )
        // 滑动时胶囊轻微拉长再回弹，像一片玻璃滑过去（与悬浮栏同一个动作语言）
        val lag = kotlin.math.abs((indicatorOffset - targetOffset).value) / segmentWidth.value.coerceAtLeast(1f)
        val stretch = lag.coerceIn(0f, 1f)
        val thumbWidth = segmentWidth + 7.dp * stretch
        val thumbX = (indicatorOffset - 3.5.dp * stretch).coerceIn(0.dp, (maxWidth - thumbWidth).coerceAtLeast(0.dp))
        Box(
            modifier = Modifier
                .offset(x = thumbX, y = inset)
                .width(thumbWidth)
                .height(maxHeight - inset * 2)
                .clip(CircleShape),
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawSegmentedGlassIndicator(dark = dark)
            }
        }
        Row(
            modifier = Modifier.fillMaxSize().padding(inset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { index, option ->
                val selected = index == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (selected) selectedText else unselectedText,
                    label = "apple-segment-text",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable(
                            interactionSource = noRippleInteraction,
                            indication = null,
                            role = Role.Tab,
                        ) { if (!selected) onSelected(index) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = option,
                        style = AppleType.footnote.copy(
                            color = textColor,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun ApplePressableCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    color: Color = AppleTheme.palette.card,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val palette = AppleTheme.palette
    Row(
        modifier = modifier
            .clip(shape)
            .background(color)
            .border(1.dp, palette.cardBorder, shape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun AppleProfileRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    iconColor: Color = AppleTheme.palette.blue,
    iconBackground: Color = iconColor.copy(alpha = 0.12f),
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = AppleTheme.palette
    val interactionSource = remember { MutableInteractionSource() }
    val rowModifier = modifier
        .fillMaxWidth()
        .then(
            if (onClick != null) {
                Modifier.clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick,
                )
            } else {
                Modifier
            },
        )
        .padding(vertical = 10.dp)
    Row(
        modifier = rowModifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconBackground),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.foundation.Image(
                imageVector = icon,
                contentDescription = null,
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(iconColor),
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = AppleType.body.copy(color = palette.label, fontWeight = FontWeight.Medium),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = subtitle,
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun AppleHairline(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(AppleTheme.palette.separator),
    )
}

@Composable
fun AppleLiquidBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val palette = AppleTheme.palette
    Box(modifier = modifier.background(palette.background)) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette.backgroundTop, palette.backgroundBottom),
                ),
            )
            // 干净的系统分组背景：只在顶部保留一层极淡的光感，不再铺彩色光斑，
            // 让 Liquid Glass 的折射/高光出现在标签栏、按钮等真正的“玻璃控件”上。
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (palette.isDark) 0.045f else 0.55f),
                        Color.Transparent,
                    ),
                    startY = 0f,
                    endY = size.height * 0.32f,
                ),
            )
        }
        content()
    }
}

@Composable
fun AppleMetricLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = AppleTheme.palette.label,
) {
    val palette = AppleTheme.palette
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = label,
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
        )
        BasicText(
            text = value,
            style = AppleType.footnote.copy(color = valueColor, fontWeight = FontWeight.SemiBold),
        )
    }
}

@Composable
fun AppleEmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = AppleTheme.palette
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(palette.blue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(
                text = "鱼",
                style = AppleType.title3.copy(color = palette.blue),
            )
        }
        Spacer(Modifier.height(12.dp))
        BasicText(text = title, style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(5.dp))
        BasicText(
            text = message,
            style = AppleType.footnote.copy(color = palette.secondaryLabel, textAlign = TextAlign.Center),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(14.dp))
            AppleSecondaryButton(text = actionLabel, onClick = onAction)
        }
    }
}
