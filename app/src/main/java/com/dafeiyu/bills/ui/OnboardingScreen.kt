package com.dafeiyu.bills.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleBadge
import com.dafeiyu.bills.design.apple.AppleGlassSurface
import com.dafeiyu.bills.design.apple.AppleLiquidBackground
import com.dafeiyu.bills.design.apple.ApplePrimaryButton
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.design.apple.LiquidGlassHost
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
fun OnboardingScreen(
    onDone: (ThemePack) -> Unit,
) {
    val darkTheme = isSystemInDarkTheme()
    AppleTheme(darkTheme = darkTheme) {
        var selected by rememberSaveable { mutableStateOf<ThemePack?>(null) }
        val palette = AppleTheme.palette
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().background(palette.background),
        ) {
            val expanded = maxWidth >= 760.dp
            LiquidGlassHost(
                modifier = Modifier.fillMaxSize(),
                sampledContent = {
                    AppleLiquidBackground(modifier = Modifier.fillMaxSize())
                },
                overlayContent = { backdrop ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = if (expanded) 42.dp else 20.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(Modifier.height(if (expanded) 18.dp else 4.dp))
                        AppleBrandMark()
                        Spacer(Modifier.height(16.dp))
                        BasicText(
                            text = "大肥鱼账单",
                            style = AppleType.largeTitle.copy(color = palette.label),
                        )
                        Spacer(Modifier.height(6.dp))
                        BasicText(
                            text = "先选一套你喜欢的界面风格",
                            style = AppleType.body.copy(color = palette.secondaryLabel),
                        )
                        Spacer(Modifier.height(6.dp))
                        AppleBadge(text = "首次外观选择 · 之后可随时切换", color = palette.blue)
                        Spacer(Modifier.height(26.dp))

                        if (expanded) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                Box(Modifier.weight(1f)) {
                                    AppleStyleChoice(
                                        selected = selected == ThemePack.APPLE,
                                        onClick = { selected = ThemePack.APPLE },
                                        backdrop = backdrop,
                                    )
                                }
                                Box(Modifier.weight(1f)) {
                                    MiuixStyleChoice(
                                        selected = selected == ThemePack.MIUIX,
                                        onClick = { selected = ThemePack.MIUIX },
                                    )
                                }
                            }
                        } else {
                            AppleStyleChoice(
                                selected = selected == ThemePack.APPLE,
                                onClick = { selected = ThemePack.APPLE },
                                backdrop = backdrop,
                            )
                            Spacer(Modifier.height(16.dp))
                            MiuixStyleChoice(
                                selected = selected == ThemePack.MIUIX,
                                onClick = { selected = ThemePack.MIUIX },
                            )
                        }

                        Spacer(Modifier.height(24.dp))
                        ApplePrimaryButton(
                            text = when (selected) {
                                ThemePack.APPLE -> "使用 iOS 风格开始"
                                ThemePack.MIUIX -> "使用 Miuix 风格开始"
                                null -> "请先选择一套外观"
                            },
                            onClick = { selected?.let(onDone) },
                            enabled = selected != null,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        BasicText(
                            text = "之后可在「我的 → 外观风格」中全局即时切换，浅色与深色都会分别适配。",
                            style = AppleType.caption.copy(color = palette.secondaryLabel),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun AppleBrandMark() {
    val palette = AppleTheme.palette
    Box(
        modifier = Modifier
            .size(72.dp)
            .clip(RoundedCornerShape(23.dp))
            .background(Brush.linearGradient(listOf(palette.blue, palette.teal, palette.purple))),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = "鱼",
            style = AppleType.title1.copy(color = Color.White, fontWeight = FontWeight.Bold),
        )
    }
}

@Composable
private fun AppleStyleChoice(
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: com.kyant.backdrop.Backdrop,
) {
    val palette = AppleTheme.palette
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        AppleGlassSurface(
            backdrop = backdrop,
            modifier = Modifier.fillMaxWidth(),
            shape = shape,
            tint = if (selected) palette.glassTintStrong else palette.glassTint,
            elevation = if (selected) 22.dp else 14.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = ThemePack.APPLE.title,
                            style = AppleType.title2.copy(color = palette.label),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "Apple HIG · Liquid Glass",
                            style = AppleType.footnote.copy(color = palette.secondaryLabel),
                        )
                    }
                    SelectionMark(selected = selected, color = palette.blue)
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PreviewMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "OpenCode Go",
                        amount = "$58.40",
                        accent = palette.teal,
                    )
                    PreviewMiniCard(
                        modifier = Modifier.weight(1f),
                        title = "DeepSeek",
                        amount = "¥268.75",
                        accent = palette.blue,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(palette.glassTintStrong)
                        .border(1.dp, palette.glassStroke, RoundedCornerShape(19.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = "总览   用量   账单   公告   我的",
                        style = AppleType.caption.copy(color = palette.secondaryLabel),
                    )
                }
            }
        }
    }
}

@Composable
private fun PreviewMiniCard(
    modifier: Modifier,
    title: String,
    amount: String,
    accent: Color,
) {
    val palette = AppleTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(palette.card.copy(alpha = 0.82f))
            .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
            .padding(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(5.dp))
            BasicText(text = title, style = AppleType.caption.copy(color = palette.secondaryLabel), maxLines = 1)
        }
        Spacer(Modifier.height(7.dp))
        BasicText(text = amount, style = AppleType.moneyM.copy(color = palette.label), maxLines = 1)
    }
}

@Composable
private fun MiuixStyleChoice(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val dark = isSystemInDarkTheme()
    val outerColor = if (dark) Color(0xFF17191E) else Color(0xFFF7F7F9)
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(outerColor)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) Color(0xFFFF6A00) else if (dark) Color(0x24FFFFFF) else Color(0x14000000),
                shape = shape,
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
    ) {
        MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        MiuixText(
                            text = ThemePack.MIUIX.title,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dark) Color(0xFFF4F4F5) else Color(0xFF17181B),
                        )
                        Spacer(Modifier.height(2.dp))
                        MiuixText(
                            text = "HyperOS · Miuix 组件库",
                            fontSize = 13.sp,
                            color = if (dark) Color(0xFFA0A2A9) else Color(0xFF6F7178),
                        )
                    }
                    SelectionMark(selected = selected, color = Color(0xFFFF6A00))
                }
                Spacer(Modifier.height(14.dp))
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(13.dp),
                    cornerRadius = 20.dp,
                ) {
                    MiuixText(
                        text = "大肥鱼总览",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (dark) Color(0xFFF4F4F5) else Color(0xFF17181B),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MiuixText(
                            text = "$58.40",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dark) Color(0xFFF4F4F5) else Color(0xFF17181B),
                            modifier = Modifier.weight(1f),
                        )
                        MiuixText(
                            text = "¥268.75",
                            fontSize = 23.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (dark) Color(0xFFF4F4F5) else Color(0xFF17181B),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(if (dark) Color(0xFF24262C) else Color.White),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    listOf("总览", "用量", "账单", "公告", "我的").forEachIndexed { index, label ->
                        MiuixText(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (index == 0) Color(0xFFFF6A00) else if (dark) Color(0xFFA0A2A9) else Color(0xFF74767D),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionMark(selected: Boolean, color: Color) {
    Box(
        modifier = Modifier
            .size(26.dp)
            .clip(CircleShape)
            .background(if (selected) color else Color.Transparent)
            .border(1.5.dp, if (selected) color else Color(0x55777C88), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            androidx.compose.foundation.Image(
                imageVector = Icons.Rounded.Check,
                contentDescription = "已选择",
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
