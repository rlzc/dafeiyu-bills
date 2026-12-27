package com.dafeiyu.bills.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.WideBreakpoint
import com.dafeiyu.bills.design.apple.AppleBadge
import com.dafeiyu.bills.design.apple.AppleCard
import com.dafeiyu.bills.design.apple.AppleHairline
import com.dafeiyu.bills.design.apple.AppleLiquidBackground
import com.dafeiyu.bills.design.apple.ApplePrimaryButton
import com.dafeiyu.bills.design.apple.AppleSecondaryButton
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.model.Platform
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

@Composable
fun OnboardingScreen(
    initialTheme: ThemePack? = null,
    initialIcon: AppIconSelection = AppIconSelection(),
    replay: Boolean = false,
    darkThemeOverride: Boolean? = null,
    onDone: (ThemePack, AppIconSelection) -> Unit,
    onClose: (() -> Unit)? = null,
) {
    val darkTheme = darkThemeOverride ?: isSystemInDarkTheme()
    AppleTheme(darkTheme = darkTheme) {
        val palette = AppleTheme.palette
        val context = LocalContext.current
        var step by rememberSaveable { mutableIntStateOf(0) }
        var selectedTheme by rememberSaveable { mutableStateOf(initialTheme ?: ThemePack.APPLE) }
        var selectedIcon by remember { mutableStateOf(initialIcon) }
        val customIconPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                if (CustomIconStore.importFromUri(context, uri)) {
                    selectedIcon = selectedIcon.copy(useCustom = true)
                } else {
                    Toast.makeText(context, "无法读取这张图片，请换一张试试", Toast.LENGTH_SHORT).show()
                }
            }
        }
        BackHandler(enabled = replay && onClose != null) { onClose?.invoke() }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(palette.background)) {
            val expanded = maxWidth >= WideBreakpoint
            AppleLiquidBackground(modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = if (expanded) 40.dp else 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(modifier = Modifier.widthIn(max = 1120.dp).fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            DafeiyuBrandIcon(size = 58.dp, selectionOverride = selectedIcon)
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "大肥鱼账单",
                                    style = AppleType.title2.copy(color = palette.label),
                                )
                                BasicText(
                                    text = if (replay) "使用引导" else "初次使用引导",
                                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                                )
                            }
                            if (replay && onClose != null) {
                                BasicText(
                                    text = "关闭",
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(role = Role.Button, onClick = onClose)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = AppleType.footnote.copy(
                                        color = palette.blue,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        GuideProgress(current = step, total = 4)
                        Spacer(Modifier.height(18.dp))
                        AnimatedContent(
                            targetState = step,
                            transitionSpec = {
                                val direction = if (targetState >= initialState) 1 else -1
                                (slideInHorizontally(tween(260)) { width -> direction * width / 5 } + fadeIn(tween(190))) togetherWith
                                    (slideOutHorizontally(tween(220)) { width -> -direction * width / 6 } + fadeOut(tween(140)))
                            },
                            label = "onboarding-step",
                        ) { currentStep ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                when (currentStep) {
                                    0 -> GuideWelcomeStep(expanded = expanded)
                                    1 -> GuidePagesStep(expanded = expanded)
                                    2 -> GuideStyleStep(
                                        expanded = expanded,
                                        selectedTheme = selectedTheme,
                                        darkTheme = darkTheme,
                                        onThemeChange = { selectedTheme = it },
                                    )
                                    else -> GuideIconStep(
                                        selectedIcon = selectedIcon,
                                        expanded = expanded,
                                        onSelectBuiltIn = { pack -> selectedIcon = AppIconSelection(pack = pack, useCustom = false) },
                                        onPickCustom = { customIconPicker.launch("image/*") },
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(22.dp))
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = if (expanded) Alignment.CenterEnd else Alignment.Center,
                        ) {
                            Row(
                                modifier = if (expanded) Modifier.width(440.dp) else Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (step > 0) {
                                    AppleSecondaryButton(
                                        text = "上一步",
                                        onClick = { step -= 1 },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                ApplePrimaryButton(
                                    text = when {
                                        step < 3 -> "下一步"
                                        replay -> "保存并返回"
                                        else -> "开始使用"
                                    },
                                    onClick = {
                                        if (step < 3) step += 1 else onDone(selectedTheme, selectedIcon)
                                    },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        if (step < 3) {
                            Spacer(Modifier.height(9.dp))
                            BasicText(
                                text = "第 ${step + 1} / 4 步 · 连接账号会在应用内的「已添加账号」完成。",
                                modifier = Modifier.fillMaxWidth(),
                                style = AppleType.caption.copy(color = palette.secondaryLabel, textAlign = TextAlign.Center),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideProgress(current: Int, total: Int) {
    val palette = AppleTheme.palette
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(if (index <= current) palette.blue else palette.separator),
            )
        }
    }
}

@Composable
private fun GuideHeading(badge: String, title: String, body: String) {
    val palette = AppleTheme.palette
    AppleBadge(text = badge, color = palette.blue)
    Spacer(Modifier.height(10.dp))
    BasicText(text = title, modifier = Modifier.fillMaxWidth(), style = AppleType.largeTitle.copy(color = palette.label))
    Spacer(Modifier.height(6.dp))
    BasicText(
        text = body,
        modifier = Modifier.fillMaxWidth(),
        style = AppleType.body.copy(color = palette.secondaryLabel, lineHeight = 23.sp),
    )
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun GuideWelcomeStep(expanded: Boolean) {
    GuideHeading(
        badge = "双平台控制台",
        title = "一个应用，看清两份账单",
        body = "OpenCode Go 与 DeepSeek 的余额、额度、用量、账单和公告集中显示，常用操作也留在应用内。",
    )
    if (expanded) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PlatformPreviewCard(
                modifier = Modifier.weight(1f),
                platform = Platform.OPENCODE,
                subtitle = "OpenCode Go",
                lines = listOf("5 小时 / 本周 / 本月三档额度", "模型消耗、价格与公告翻译", "充值、支付方式、退款与账单"),
            )
            PlatformPreviewCard(
                modifier = Modifier.weight(1f),
                platform = Platform.DEEPSEEK,
                subtitle = "DeepSeek",
                lines = listOf("可用余额与充值余额", "近 7 天 / 30 天用量趋势", "API Key、项目、发票与退款"),
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            PlatformPreviewCard(
                platform = Platform.OPENCODE,
                subtitle = "OpenCode Go",
                lines = listOf("5 小时 / 本周 / 本月三档额度", "模型消耗、价格与公告翻译", "充值、支付方式、退款与账单"),
            )
            PlatformPreviewCard(
                platform = Platform.DEEPSEEK,
                subtitle = "DeepSeek",
                lines = listOf("可用余额与充值余额", "近 7 天 / 30 天用量趋势", "API Key、项目、发票与退款"),
            )
        }
    }
}

@Composable
private fun PlatformPreviewCard(
    platform: Platform,
    subtitle: String,
    lines: List<String>,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(platform = platform, size = 44.dp)
            Spacer(Modifier.width(11.dp))
            Column {
                BasicText(text = subtitle, style = AppleType.headline.copy(color = palette.label))
                BasicText(text = "官方控制台数据", style = AppleType.caption.copy(color = palette.secondaryLabel))
            }
        }
        Spacer(Modifier.height(12.dp))
        AppleHairline()
        Spacer(Modifier.height(10.dp))
        lines.forEach { line ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(if (platform == Platform.OPENCODE) palette.teal else palette.blue))
                Spacer(Modifier.width(8.dp))
                BasicText(text = line, style = AppleType.footnote.copy(color = palette.secondaryLabel, lineHeight = 19.sp))
            }
        }
    }
}

@Composable
private fun GuidePagesStep(expanded: Boolean) {
    val palette = AppleTheme.palette
    GuideHeading(
        badge = "页面导览",
        title = "五个页面，各管一件事",
        body = "点击底部导航，或左右滑动页面即可切换。当前页面会跟随选择高亮。",
    )
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        AppleCard(
            modifier = if (expanded) Modifier.widthIn(max = 640.dp).fillMaxWidth() else Modifier.fillMaxWidth(),
            padding = PaddingValues(12.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            GuideNavPreview(selectedIndex = 0)
        }
    }
    Spacer(Modifier.height(12.dp))
    if (expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MainTab.entries.chunked(2).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    row.forEach { tab ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            AppleCard(
                                modifier = Modifier.fillMaxSize(),
                                padding = PaddingValues(14.dp),
                                shape = RoundedCornerShape(22.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(palette.blue.copy(alpha = 0.10f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Image(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                            colorFilter = ColorFilter.tint(palette.blue),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        BasicText(
                                            text = tab.label,
                                            style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                                        )
                                        BasicText(
                                            text = guideTabDescription(tab),
                                            style = AppleType.caption.copy(color = palette.secondaryLabel, lineHeight = 17.sp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    } else {
        AppleCard(
            modifier = Modifier.fillMaxWidth(),
            padding = PaddingValues(horizontal = 16.dp, vertical = 5.dp),
            shape = RoundedCornerShape(24.dp),
        ) {
            MainTab.entries.forEachIndexed { index, tab ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(palette.blue.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = tab.icon,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(palette.blue),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(text = tab.label, style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold))
                        BasicText(text = guideTabDescription(tab), style = AppleType.caption.copy(color = palette.secondaryLabel, lineHeight = 17.sp))
                    }
                }
                if (index != MainTab.entries.lastIndex) AppleHairline(Modifier.padding(start = 46.dp))
            }
        }
    }
}

@Composable
private fun GuideNavPreview(selectedIndex: Int) {
    val palette = AppleTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(RoundedCornerShape(27.dp))
            .background(palette.card)
            .border(1.dp, palette.cardBorder, RoundedCornerShape(27.dp))
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MainTab.entries.forEachIndexed { index, tab ->
            val selected = index == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (selected) palette.blue.copy(alpha = 0.14f) else Color.Transparent)
                    .padding(vertical = 5.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    imageVector = tab.icon,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(if (selected) palette.blue else palette.secondaryLabel),
                    modifier = Modifier.size(17.dp),
                )
                BasicText(
                    text = tab.label,
                    style = AppleType.caption.copy(
                        color = if (selected) palette.blue else palette.secondaryLabel,
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun GuideStyleStep(
    expanded: Boolean,
    selectedTheme: ThemePack,
    darkTheme: Boolean,
    onThemeChange: (ThemePack) -> Unit,
) {
    GuideHeading(
        badge = "界面风格",
        title = "选一套顺眼的界面",
        body = "iOS 与 Miuix 使用各自的设计规范；之后可在「我的 → 外观风格」随时切换，浅色与深色分别适配。",
    )
    if (expanded) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.weight(1f)) {
                AppleStyleChoice(selected = selectedTheme == ThemePack.APPLE, onClick = { onThemeChange(ThemePack.APPLE) })
            }
            Box(Modifier.weight(1f)) {
                MiuixStyleChoice(selected = selectedTheme == ThemePack.MIUIX, darkTheme = darkTheme, onClick = { onThemeChange(ThemePack.MIUIX) })
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            AppleStyleChoice(selected = selectedTheme == ThemePack.APPLE, onClick = { onThemeChange(ThemePack.APPLE) })
            MiuixStyleChoice(selected = selectedTheme == ThemePack.MIUIX, darkTheme = darkTheme, onClick = { onThemeChange(ThemePack.MIUIX) })
        }
    }
}

@Composable
private fun GuideIconStep(
    selectedIcon: AppIconSelection,
    expanded: Boolean,
    onSelectBuiltIn: (AppIconPack) -> Unit,
    onPickCustom: () -> Unit,
) {
    val palette = AppleTheme.palette
    GuideHeading(
        badge = "图标与开始",
        title = "挑一只大肥鱼当图标",
        body = "内置图标会同步切换应用内图标，并在离开应用后更新桌面入口；也可以选择一张自己的图片。自定义图片用于应用内图标与引导。",
    )
    AppleCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp), shape = RoundedCornerShape(24.dp)) {
        val tiles: List<Pair<String, AppIconPack?>> =
            AppIconPack.entries.map { pack -> pack.title to (pack as AppIconPack?) } + listOf("自定义" to null)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(4).forEach { row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, pack) ->
                        val selected = if (pack == null) selectedIcon.useCustom else (!selectedIcon.useCustom && selectedIcon.pack == pack)
                        GuideIconTile(
                            modifier = Modifier.weight(1f),
                            label = label,
                            selected = selected,
                            selectionOverride = when {
                                pack != null -> AppIconSelection(pack = pack, useCustom = false)
                                selectedIcon.useCustom -> selectedIcon
                                else -> null
                            },
                            showAddPhoto = pack == null && !selectedIcon.useCustom,
                            large = expanded,
                            onClick = { if (pack == null) onPickCustom() else onSelectBuiltIn(pack) },
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    Spacer(Modifier.height(14.dp))
    AppleCard(modifier = Modifier.fillMaxWidth(), padding = PaddingValues(16.dp), shape = RoundedCornerShape(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(11.dp)).background(palette.green.copy(alpha = 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(palette.green),
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = "进入应用后连接账号", style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold))
                BasicText(
                    text = "在「我的 → 已添加账号」登录 OpenCode Go 或 DeepSeek；未登录时先用演示数据预览界面。",
                    style = AppleType.caption.copy(color = palette.secondaryLabel, lineHeight = 17.sp),
                )
            }
        }
    }
}

@Composable
private fun GuideIconTile(
    label: String,
    selected: Boolean,
    selectionOverride: AppIconSelection?,
    showAddPhoto: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val palette = AppleTheme.palette
    val shape = RoundedCornerShape(18.dp)
    val iconSize = if (large) 68.dp else 64.dp
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) palette.blue.copy(alpha = 0.12f) else palette.card.copy(alpha = 0.58f))
            .border(if (selected) 1.5.dp else 0.75.dp, if (selected) palette.blue else palette.cardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = if (large) 11.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showAddPhoto) {
            Box(
                modifier = Modifier.size(iconSize).clip(RoundedCornerShape(16.dp)).background(palette.blue.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "选择自定义图标",
                    colorFilter = ColorFilter.tint(palette.blue),
                    modifier = Modifier.size(if (large) 34.dp else 28.dp),
                )
            }
        } else {
            DafeiyuBrandIcon(size = iconSize, selectionOverride = selectionOverride, contentDescription = label)
        }
        Spacer(Modifier.height(5.dp))
        BasicText(
            text = label,
            style = AppleType.caption.copy(
                color = if (selected) palette.blue else palette.secondaryLabel,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun AppleStyleChoice(
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = AppleTheme.palette
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.card.copy(alpha = if (selected) 0.96f else 0.78f))
            .border(if (selected) 2.dp else 1.dp, if (selected) palette.blue else palette.cardBorder, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = ThemePack.APPLE.title, style = AppleType.title2.copy(color = palette.label))
                BasicText(text = ThemePack.APPLE.subtitle, style = AppleType.footnote.copy(color = palette.secondaryLabel))
            }
            SelectionMark(selected = selected, color = palette.blue)
        }
        Spacer(Modifier.height(14.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PreviewMiniCard(modifier = Modifier.weight(1f), title = "OpenCode Go", amount = "$58.40", accent = palette.teal)
            PreviewMiniCard(modifier = Modifier.weight(1f), title = "DeepSeek", amount = "¥268.75", accent = palette.blue)
        }
        Spacer(Modifier.height(11.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(palette.card)
                .border(1.dp, palette.cardBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEachIndexed { index, tab ->
                val active = index == 0
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (active) palette.blue.copy(alpha = 0.14f) else Color.Transparent)
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(
                        imageVector = tab.icon,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(if (active) palette.blue else palette.secondaryLabel),
                        modifier = Modifier.size(16.dp),
                    )
                    BasicText(
                        text = tab.label,
                        style = AppleType.caption.copy(
                            color = if (active) palette.blue else palette.secondaryLabel,
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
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
    darkTheme: Boolean,
    onClick: () -> Unit,
) {
    val dark = darkTheme
    val shape = RoundedCornerShape(28.dp)
    val outerColor = if (dark) Color(0xFF17191E) else Color(0xFFF7F7F9)
    Column(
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = ThemePack.MIUIX.title,
                    style = AppleType.title2.copy(color = if (dark) Color(0xFFF4F4F5) else Color(0xFF17181B)),
                )
                BasicText(
                    text = ThemePack.MIUIX.subtitle,
                    style = AppleType.footnote.copy(color = if (dark) Color(0xFFA0A2A9) else Color(0xFF6F7178)),
                )
            }
            SelectionMark(selected = selected, color = Color(0xFFFF6A00))
        }
        Spacer(Modifier.height(14.dp))
        MiuixTheme(colors = if (dark) darkColorScheme() else lightColorScheme()) {
            MiuixCard(modifier = Modifier.fillMaxWidth(), insideMargin = PaddingValues(13.dp), cornerRadius = 20.dp) {
                MiuixText(
                    text = "大肥鱼总览",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MiuixText(
                        text = "$58.40",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    MiuixText(
                        text = "¥268.75",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiuixTheme.colorScheme.surface)
                    .padding(horizontal = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEachIndexed { index, tab ->
                    val active = index == 0
                    val color = if (active) Color(0xFFFF6A00) else MiuixTheme.colorScheme.onSurfaceVariantSummary
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (active) Color(0xFFFF6A00).copy(alpha = 0.12f) else Color.Transparent)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Image(
                            imageVector = tab.icon,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(color),
                            modifier = Modifier.size(16.dp),
                        )
                        MiuixText(text = tab.label, color = color, fontSize = 9.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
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
            Image(
                imageVector = Icons.Rounded.Check,
                contentDescription = "已选择",
                colorFilter = ColorFilter.tint(Color.White),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun guideTabDescription(tab: MainTab): String = when (tab) {
    MainTab.OVERVIEW -> "余额、三档额度、重置时间与平台状态"
    MainTab.USAGE -> "模型消耗、Token / 费用趋势、模型排行与价格"
    MainTab.BILLS -> "充值、订阅、退款、赠金与发票记录"
    MainTab.NEWS -> "OpenCode Go 与 DeepSeek 官方公告，支持中文翻译"
    MainTab.ME -> "账号、控制台操作、通知、外观、图标、备份与更新"
}
