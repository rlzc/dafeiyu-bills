package com.dafeiyu.bills.design.apple

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.NarrowContentMaxWidth
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.WideBreakpoint
import com.dafeiyu.bills.design.WideContentMaxWidth
import com.dafeiyu.bills.model.AccountHealth
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.ui.AppIconSelection
import com.dafeiyu.bills.ui.MainTab
import com.dafeiyu.bills.ui.ProviderLogo
import com.kyant.capsule.ContinuousRoundedRectangle
import io.github.neoruaa.glasmio.glass.GlasmioBackdropHost
import io.github.neoruaa.glasmio.glass.GlassSurface
import io.github.neoruaa.glasmio.glass.NavigationGlassMaterial
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun AppleAppRoot(
    darkTheme: Boolean,
    appearanceMode: AppearanceMode,
    data: DashboardData,
    initialTab: MainTab = MainTab.OVERVIEW,
    onTabChanged: (MainTab) -> Unit = {},
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onAddAccount: () -> Unit,
    onManageAccounts: () -> Unit,
    onBackupRestore: () -> Unit = {},
    onOpenConsoleTools: () -> Unit = {},
    notificationSettings: NotificationSettings = NotificationSettings(),
    onOpenNotificationSettings: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    onRefresh: () -> Unit,
    appLockEnabled: Boolean = false,
    onToggleAppLock: () -> Unit = {},
    quotaShowsRemaining: Boolean = true,
    onQuotaShowsRemainingChange: (Boolean) -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onAppIconChange: (AppIconSelection) -> Unit = {},
) {
    AppleTheme(darkTheme = darkTheme) {
        var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
        val palette = AppleTheme.palette
        fun selectTab(tab: MainTab) {
            selectedTab = tab
            onTabChanged(tab)
        }
        fun shiftTab(delta: Int) {
            val next = selectedTab.ordinal + delta
            if (next in MainTab.entries.indices) selectTab(MainTab.entries[next])
        }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().background(palette.background),
        ) {
            val expanded = maxWidth >= WideBreakpoint
            val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
            var refreshing by remember { mutableStateOf(false) }
            LaunchedEffect(refreshing) {
                if (refreshing) {
                    delay(850)
                    refreshing = false
                }
            }
            val refreshRotation by animateFloatAsState(
                targetValue = if (refreshing) 180f else 0f,
                animationSpec = tween(durationMillis = 650),
                label = "apple-refresh-rotation",
            )

            GlasmioBackdropHost(
                modifier = Modifier.fillMaxSize(),
                sampledContent = {
                    Box(modifier = Modifier.fillMaxSize().background(palette.background)) {
                        // 深色模式保留极淡的蓝/青环境光；亮色模式彻底移除，使用干净的白色分组底。
                        if (palette.isDark) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.blue.copy(alpha = 0.15f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width * 0.10f, size.height * 0.93f),
                                        radius = size.width * 0.85f,
                                    ),
                                )
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.teal.copy(alpha = 0.11f),
                                            Color.Transparent,
                                        ),
                                        center = Offset(size.width * 0.95f, size.height * 0.72f),
                                        radius = size.width * 0.72f,
                                    ),
                                )
                            }
                        }
                        AppleTabContent(
                            selectedTab = selectedTab,
                            expanded = expanded,
                            statusTop = statusTop,
                            navBottom = navBottom,
                            data = data,
                            appearanceMode = appearanceMode,
                            onThemePackChange = onThemePackChange,
                            onAppearanceModeChange = onAppearanceModeChange,
                            onOpenTab = ::selectTab,
                            onSwipeNext = { shiftTab(1) },
                            onSwipePrev = { shiftTab(-1) },
                            onAddAccount = onAddAccount,
                            onManageAccounts = onManageAccounts,
                            onBackupRestore = onBackupRestore,
                            onOpenConsoleTools = onOpenConsoleTools,
                            notificationSettings = notificationSettings,
                            onOpenNotificationSettings = onOpenNotificationSettings,
                            onOpenUpdate = onOpenUpdate,
                            appLockEnabled = appLockEnabled,
                            onToggleAppLock = onToggleAppLock,
                            quotaShowsRemaining = quotaShowsRemaining,
                            onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                            onOpenGuide = onOpenGuide,
                            onAppIconChange = onAppIconChange,
                        )
                    }
                },
                overlayContent = {
                    // 手机与平板统一底部导航；宽屏限制胶囊宽度并居中，避免横向拉长。
                    AppleGlassTabBar(
                        selected = selectedTab,
                        onSelected = ::selectTab,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 16.dp)
                            .padding(bottom = navBottom + 10.dp)
                            .widthIn(max = 640.dp)
                            .fillMaxWidth(),
                    )
                    GlassSurface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = statusTop + 12.dp, end = if (expanded) 24.dp else 18.dp)
                            .size(46.dp),
                        shape = ContinuousRoundedRectangle(23.dp),
                        material = NavigationGlassMaterial.Clear,
                        navigationSurfaceColor = if (palette.isDark) Color(0x66101824) else Color(0x40FFFFFF),
                        navigationSurfaceAlphaMultiplier = if (palette.isDark) 1.0f else 0.85f,
                        opticalHighlightBoost = if (palette.isDark) 0.40f else 0.55f,
                        preserveBackdropColors = true,
                        onClick = {
                            if (!refreshing) {
                                refreshing = true
                                onRefresh()
                            }
                        },
                    ) {
                        Image(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新数据",
                            colorFilter = ColorFilter.tint(palette.label),
                            modifier = Modifier
                                .size(21.dp)
                                .rotate(refreshRotation),
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun AppleTabContent(
    selectedTab: MainTab,
    expanded: Boolean,
    statusTop: Dp,
    navBottom: Dp,
    data: DashboardData,
    appearanceMode: AppearanceMode,
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onOpenTab: (MainTab) -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
    onAddAccount: () -> Unit,
    onManageAccounts: () -> Unit,
    onBackupRestore: () -> Unit,
    onOpenConsoleTools: () -> Unit,
    notificationSettings: NotificationSettings,
    onOpenNotificationSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    appLockEnabled: Boolean,
    onToggleAppLock: () -> Unit,
    quotaShowsRemaining: Boolean,
    onQuotaShowsRemainingChange: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
    onAppIconChange: (AppIconSelection) -> Unit,
) {
    val bottomPadding = navBottom + 104.dp
    val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                var totalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { totalDrag = 0f },
                    onHorizontalDrag = { change, dragAmount ->
                        // 子组件（例如 30 天趋势的横向滚动）已消费的手势不抢占
                        if (!change.isConsumed) {
                            change.consume()
                            totalDrag += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (abs(totalDrag) >= swipeThresholdPx) {
                            if (totalDrag < 0f) onSwipeNext() else onSwipePrev()
                        }
                        totalDrag = 0f
                    },
                    onDragCancel = { totalDrag = 0f },
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier.fillMaxHeight().widthIn(max = if (expanded) WideContentMaxWidth else NarrowContentMaxWidth).fillMaxWidth(),
            transitionSpec = {
                val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                (slideInHorizontally(animationSpec = tween(260)) { width -> direction * width / 4 } + fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(animationSpec = tween(220)) { width -> -direction * width / 4 } + fadeOut(tween(160)))
            },
            label = "apple-tab",
        ) { tab ->
            when (tab) {
                MainTab.OVERVIEW -> AppleOverviewScreen(
                    data = data,
                    expanded = expanded,
                    statusTop = statusTop,
                    bottomPadding = bottomPadding,
                    onOpenTab = onOpenTab,
                    onAddAccount = onAddAccount,
                    quotaShowsRemaining = quotaShowsRemaining,
                )
                MainTab.USAGE -> AppleUsageScreen(
                    data = data,
                    expanded = expanded,
                    statusTop = statusTop,
                    bottomPadding = bottomPadding,
                )
                MainTab.BILLS -> AppleBillsScreen(
                    data = data,
                    expanded = expanded,
                    statusTop = statusTop,
                    bottomPadding = bottomPadding,
                )
                MainTab.NEWS -> AppleNewsScreen(
                    data = data,
                    expanded = expanded,
                    statusTop = statusTop,
                    bottomPadding = bottomPadding,
                )
                MainTab.ME -> AppleMeScreen(
                    data = data,
                    expanded = expanded,
                    statusTop = statusTop,
                    bottomPadding = bottomPadding,
                    appearanceMode = appearanceMode,
                    onThemePackChange = onThemePackChange,
                    onAppearanceModeChange = onAppearanceModeChange,
                    onManageAccounts = onManageAccounts,
                    onBackupRestore = onBackupRestore,
                    onOpenConsoleTools = onOpenConsoleTools,
                    notificationSettings = notificationSettings,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onOpenUpdate = onOpenUpdate,
                    appLockEnabled = appLockEnabled,
                    onToggleAppLock = onToggleAppLock,
                    quotaShowsRemaining = quotaShowsRemaining,
                    onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                    onOpenGuide = onOpenGuide,
                    onAppIconChange = onAppIconChange,
                )
            }
        }
    }
}

@Composable
internal fun AppleScreenHeading(
    title: String,
    trailingText: String? = null,
    trailingColor: Color = AppleTheme.palette.secondaryLabel,
) {
    val palette = AppleTheme.palette
    // 与右上角 46dp 液态玻璃刷新按钮同高、同中心线，标题、更新时间、刷新按钮形成一组对齐的顶栏。
    Row(
        modifier = Modifier.fillMaxWidth().height(46.dp).padding(end = 58.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text = title,
            style = AppleType.title1.copy(color = palette.label),
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        if (!trailingText.isNullOrBlank()) {
            Spacer(Modifier.width(10.dp))
            AppleBadge(text = trailingText, color = trailingColor)
        }
    }
}

@Composable
internal fun AppleDemoNotice() {
    val palette = AppleTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.orange.copy(alpha = 0.10f))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppleBadge(text = "预览", color = palette.orange)
        Spacer(Modifier.width(10.dp))
        BasicText(
            text = "当前为界面演示数据；登录真实账号后自动替换。",
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
        )
    }
}

@Composable
internal fun PlatformGlyph(
    platform: Platform,
    @Suppress("UNUSED_PARAMETER") accent: Color,
    size: Int,
) {
    ProviderLogo(
        platform = platform,
        modifier = Modifier,
        size = size.dp,
    )
}

internal fun platformAccent(platform: Platform, palette: ApplePalette): Color = when (platform) {
    Platform.OPENCODE -> palette.teal
    Platform.DEEPSEEK -> palette.blue
}

internal fun accountAccent(health: AccountHealth, accent: Color, palette: ApplePalette): Color = when (health) {
    AccountHealth.HEALTHY -> accent
    AccountHealth.WATCH -> palette.orange
    AccountHealth.ATTENTION -> palette.red
}

