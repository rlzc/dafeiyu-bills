package com.dafeiyu.bills.design.miuix

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.ui.MainTab
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import kotlin.math.abs

@Composable
fun MiuixAppRoot(
    darkTheme: Boolean,
    appearanceMode: AppearanceMode,
    data: DashboardData,
    initialTab: MainTab = MainTab.OVERVIEW,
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
) {
    MiuixTheme(colors = if (darkTheme) darkColorScheme() else lightColorScheme()) {
        var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
        val scrollBehavior = MiuixScrollBehavior()
        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MiuixTheme.colorScheme.surface)) {
            val expanded = maxWidth >= 760.dp
            if (expanded) {
                Row(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
                    MiuixNavigationRail(
                        selectedTab = selectedTab,
                        onSelected = { selectedTab = it },
                    )
                    MiuixAppScaffold(
                        modifier = Modifier.weight(1f),
                        selectedTab = selectedTab,
                        onSelected = { selectedTab = it },
                        scrollBehavior = scrollBehavior,
                        showNavigationBar = false,
                        data = data,
                        appearanceMode = appearanceMode,
                        onThemePackChange = onThemePackChange,
                        onAppearanceModeChange = onAppearanceModeChange,
                        onAddAccount = onAddAccount,
                        onManageAccounts = onManageAccounts,
                        onBackupRestore = onBackupRestore,
                        onOpenConsoleTools = onOpenConsoleTools,
                        notificationSettings = notificationSettings,
                        onOpenNotificationSettings = onOpenNotificationSettings,
                        onOpenUpdate = onOpenUpdate,
                        onRefresh = onRefresh,
                        appLockEnabled = appLockEnabled,
                        onToggleAppLock = onToggleAppLock,
                        quotaShowsRemaining = quotaShowsRemaining,
                        onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                    )
                }
            } else {
                MiuixAppScaffold(
                    modifier = Modifier.fillMaxSize(),
                    selectedTab = selectedTab,
                    onSelected = { selectedTab = it },
                    scrollBehavior = scrollBehavior,
                    showNavigationBar = true,
                    data = data,
                    appearanceMode = appearanceMode,
                    onThemePackChange = onThemePackChange,
                    onAppearanceModeChange = onAppearanceModeChange,
                    onAddAccount = onAddAccount,
                    onManageAccounts = onManageAccounts,
                    onBackupRestore = onBackupRestore,
                    onOpenConsoleTools = onOpenConsoleTools,
                    notificationSettings = notificationSettings,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onOpenUpdate = onOpenUpdate,
                    onRefresh = onRefresh,
                    appLockEnabled = appLockEnabled,
                    onToggleAppLock = onToggleAppLock,
                    quotaShowsRemaining = quotaShowsRemaining,
                    onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                )
            }
        }
    }
}

@Composable
private fun MiuixAppScaffold(
    modifier: Modifier,
    selectedTab: MainTab,
    onSelected: (MainTab) -> Unit,
    scrollBehavior: top.yukonga.miuix.kmp.basic.ScrollBehavior,
    showNavigationBar: Boolean,
    data: DashboardData,
    appearanceMode: AppearanceMode,
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onAddAccount: () -> Unit,
    onManageAccounts: () -> Unit,
    onBackupRestore: () -> Unit,
    onOpenConsoleTools: () -> Unit,
    notificationSettings: NotificationSettings,
    onOpenNotificationSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    onRefresh: () -> Unit,
    appLockEnabled: Boolean,
    onToggleAppLock: () -> Unit,
    quotaShowsRemaining: Boolean,
    onQuotaShowsRemainingChange: (Boolean) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val title = tabTitle(selectedTab)
    val updateLabel = when {
        data.isLoading -> "正在同步"
        data.isDemo -> "演示数据"
        else -> data.lastUpdatedLabel
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = title,
                expandable = false,
                subtitle = "",
                scrollBehavior = scrollBehavior,
                actions = {
                    if (selectedTab == MainTab.OVERVIEW) {
                        Box(
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.secondaryContainer)
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText(
                                text = updateLabel,
                                style = androidx.compose.ui.text.TextStyle(
                                    color = colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                    IconButton(onClick = onRefresh) {
                        Image(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新数据",
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                },
            )
        },
        bottomBar = {
            if (showNavigationBar) {
                NavigationBar(showDivider = true) {
                    MainTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == selectedTab,
                            onClick = { onSelected(tab) },
                            icon = tab.icon,
                            label = tab.label,
                        )
                    }
                }
            }
        },
        containerColor = colors.surface,
    ) { padding ->
        val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
        fun shiftTab(delta: Int) {
            val next = selectedTab.ordinal + delta
            if (next in MainTab.entries.indices) onSelected(MainTab.entries[next])
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .pointerInput(selectedTab) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { change, dragAmount ->
                            // 30 天趋势等横向滚动子组件已消费的手势不抢占
                            if (!change.isConsumed) {
                                change.consume()
                                totalDrag += dragAmount
                            }
                        },
                        onDragEnd = {
                            if (abs(totalDrag) >= swipeThresholdPx) {
                                if (totalDrag < 0f) shiftTab(1) else shiftTab(-1)
                            }
                            totalDrag = 0f
                        },
                        onDragCancel = { totalDrag = 0f },
                    )
                },
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val direction = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                    (slideInHorizontally(animationSpec = tween(260)) { width -> direction * width / 4 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(animationSpec = tween(220)) { width -> -direction * width / 4 } + fadeOut(tween(160)))
                },
                label = "miuix-tab",
            ) { tab ->
                when (tab) {
                    MainTab.OVERVIEW -> MiuixOverviewScreen(
                        data = data,
                        scrollBehavior = scrollBehavior,
                        onAddAccount = onAddAccount,
                        quotaShowsRemaining = quotaShowsRemaining,
                    )
                    MainTab.USAGE -> MiuixUsageScreen(
                        data = data,
                        scrollBehavior = scrollBehavior,
                    )
                    MainTab.BILLS -> MiuixBillsScreen(
                        data = data,
                        scrollBehavior = scrollBehavior,
                    )
                    MainTab.NEWS -> MiuixNewsScreen(
                        data = data,
                        scrollBehavior = scrollBehavior,
                    )
                    MainTab.ME -> MiuixMeScreen(
                        data = data,
                        scrollBehavior = scrollBehavior,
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
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixNavigationRail(
    selectedTab: MainTab,
    onSelected: (MainTab) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    NavigationRail(
        expanded = true,
        header = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                BasicText(
                    text = "大肥鱼账单",
                    style = androidx.compose.ui.text.TextStyle(
                        color = colors.onSurface,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }
        },
    ) {
        Spacer(Modifier.height(6.dp))
        MainTab.entries.forEach { tab ->
            NavigationRailItem(
                selected = tab == selectedTab,
                onClick = { onSelected(tab) },
                icon = tab.icon,
                label = tab.label,
            )
        }
    }
}

private fun tabTitle(tab: MainTab): String = when (tab) {
    MainTab.OVERVIEW -> "总览"
    MainTab.USAGE -> "用量"
    MainTab.BILLS -> "账单"
    MainTab.NEWS -> "公告"
    MainTab.ME -> "我的"
}

