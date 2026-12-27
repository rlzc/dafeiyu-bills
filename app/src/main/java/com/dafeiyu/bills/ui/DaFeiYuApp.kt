package com.dafeiyu.bills.ui

import android.app.Activity
import android.content.Intent
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.background.BackgroundRefreshScheduler
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.background.NotificationSettingsStore
import com.dafeiyu.bills.data.AppPreferences
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.AppearanceSettings
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleAppRoot
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.miuix.MiuixAppRoot
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import com.dafeiyu.bills.integration.RealDataRepository
import com.dafeiyu.bills.model.DemoData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.session.SessionStore
import com.dafeiyu.bills.session.StoredSession
import com.dafeiyu.bills.session.WebLoginActivity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun DaFeiYuApp(
    preferences: AppPreferences,
    appLockEnabled: Boolean = false,
    appLockUnlocked: Boolean = true,
    foregroundTick: Int = 0,
    onUnlockRequest: () -> Unit = {},
    onToggleAppLock: () -> Unit = {},
) {
    val context = LocalContext.current
    val sessionStore = remember { SessionStore(context) }
    val repository = remember { RealDataRepository(context, sessionStore) }
    val scope = rememberCoroutineScope()

    var appearance by remember { mutableStateOf(preferences.loadAppearance()) }
    val notificationSettingsStore = remember { NotificationSettingsStore(context) }
    var notificationSettings by remember { mutableStateOf(notificationSettingsStore.load()) }
    var quotaShowsRemaining by remember { mutableStateOf(preferences.loadQuotaProgressShowsRemaining()) }
    var iconSelection by remember { mutableStateOf(preferences.loadAppIconSelection()) }
    var showGuide by remember { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.OVERVIEW) }
    val onQuotaShowsRemainingChange: (Boolean) -> Unit = { showsRemaining ->
        quotaShowsRemaining = showsRemaining
        preferences.saveQuotaProgressShowsRemaining(showsRemaining)
    }
    val initialHasSessions = remember { sessionStore.loadSessions().isNotEmpty() }
    var dashboard by remember {
        mutableStateOf(if (initialHasSessions) repository.loadingDashboard() else DemoData.dashboard)
    }
    var hasSessions by remember { mutableStateOf(initialHasSessions) }
    var showAddDialog by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }

    val systemDark = isSystemInDarkTheme()
    val mode = appearance?.mode ?: AppearanceMode.SYSTEM
    val darkTheme = when (mode) {
        AppearanceMode.SYSTEM -> systemDark
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    fun update(next: AppearanceSettings) {
        appearance = next
        preferences.saveAppearance(next)
    }

    val updateIconSelection: (AppIconSelection) -> Unit = { next ->
        iconSelection = next
        preferences.saveAppIconSelection(next)
        val pendingDesktopPack = next.pack.takeIf { it != LauncherIconAlias.activePack(context) }
        preferences.savePendingLauncherIconPack(pendingDesktopPack)
        if (pendingDesktopPack != null) {
            Toast.makeText(context, "应用内图标已切换；桌面图标将在离开应用后更新", Toast.LENGTH_SHORT).show()
        }
    }

    val refreshNow: () -> Unit = {
        if (!refreshing) {
            refreshing = true
            scope.launch {
                runCatching { repository.refresh() }
                    .onSuccess { result ->
                        hasSessions = sessionStore.loadSessions().isNotEmpty()
                        dashboard = if (hasSessions) result.data else DemoData.dashboard
                        if (result.errors.isNotEmpty()) {
                            Log.w("DaFeiYu", "Sync completed with ${result.errors.size} issue(s): ${result.errors.joinToString(" | ")}")
                        }
                    }
                    .onFailure { error ->
                        if (error is CancellationException) throw error
                        dashboard = dashboard.copy(
                            isLoading = false,
                            lastUpdatedLabel = "同步失败",
                            syncMessages = listOf("同步失败：${error.message ?: "请稍后重试"}"),
                        )
                        Log.e("DaFeiYu", "Refresh failed", error)
                        Toast.makeText(context, "同步失败：${error.message ?: "请稍后重试"}", Toast.LENGTH_LONG).show()
                    }
                refreshing = false
            }
        }
    }

    val loginLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data ?: return@rememberLauncherForActivityResult
            val platform = runCatching { Platform.valueOf(data.getStringExtra(WebLoginActivity.EXTRA_PLATFORM).orEmpty()) }.getOrNull()
                ?: return@rememberLauncherForActivityResult
            val sessionId = data.getStringExtra(WebLoginActivity.EXTRA_SESSION_ID).orEmpty()
            val payload = data.getStringExtra(WebLoginActivity.EXTRA_PAYLOAD_JSON).orEmpty()
            if (sessionId.isNotBlank() && payload.isNotBlank()) {
                sessionStore.upsert(
                    StoredSession(
                        id = sessionId,
                        platform = platform,
                        accountName = data.getStringExtra(WebLoginActivity.EXTRA_ACCOUNT_NAME).orEmpty(),
                        detail = data.getStringExtra(WebLoginActivity.EXTRA_DETAIL).orEmpty(),
                        payloadJson = payload,
                    ),
                )
                hasSessions = true
                Toast.makeText(context, "账号已安全保存，正在同步真实数据", Toast.LENGTH_SHORT).show()
                refreshNow()
            }
        }
    }

    val accountManagerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val latestSessions = sessionStore.loadSessions()
            hasSessions = latestSessions.isNotEmpty()
            if (hasSessions) {
                refreshNow()
            } else {
                dashboard = DemoData.dashboard
            }
        }
    }

    val openAccountManager: () -> Unit = {
        val settings = appearance
        if (settings != null) {
            accountManagerLauncher.launch(
                Intent(context, AccountManagerActivity::class.java).apply {
                    putExtra(AccountManagerActivity.EXTRA_THEME_PACK, settings.themePack.storageKey)
                    putExtra(AccountManagerActivity.EXTRA_DARK_THEME, darkTheme)
                },
            )
        }
    }

    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            notificationSettings = notificationSettingsStore.load()
            BackgroundRefreshScheduler.sync(context, notificationSettings)
        }
    }

    val openNotificationSettings: () -> Unit = {
        val settings = appearance
        if (settings != null) {
            notificationSettingsLauncher.launch(
                Intent(context, NotificationSettingsActivity::class.java).apply {
                    putExtra(NotificationSettingsActivity.EXTRA_THEME_PACK, settings.themePack.storageKey)
                    putExtra(NotificationSettingsActivity.EXTRA_DARK_THEME, darkTheme)
                },
            )
        }
    }

    val openGitHubUpdate: () -> Unit = {
        val settings = appearance
        if (settings != null) {
            context.startActivity(
                Intent(context, GitHubUpdateActivity::class.java).apply {
                    putExtra(GitHubUpdateActivity.EXTRA_THEME_PACK, settings.themePack.storageKey)
                    putExtra(GitHubUpdateActivity.EXTRA_DARK_THEME, darkTheme)
                },
            )
        }
    }

    val openConsoleTools: () -> Unit = {
        val settings = appearance
        if (settings != null) {
            context.startActivity(
                Intent(context, ConsoleToolsActivity::class.java).apply {
                    putExtra(ConsoleToolsActivity.EXTRA_THEME_PACK, settings.themePack.storageKey)
                    putExtra(ConsoleToolsActivity.EXTRA_DARK_THEME, darkTheme)
                },
            )
        }
    }

    val backupRestoreLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            appearance = preferences.loadAppearance()
            quotaShowsRemaining = preferences.loadQuotaProgressShowsRemaining()
            val restoredIcon = preferences.loadAppIconSelection()
            iconSelection = restoredIcon
            preferences.savePendingLauncherIconPack(
                restoredIcon.pack.takeIf { it != LauncherIconAlias.activePack(context) },
            )
            notificationSettings = notificationSettingsStore.load()
            BackgroundRefreshScheduler.sync(context, notificationSettings)
            val latestSessions = sessionStore.loadSessions()
            hasSessions = latestSessions.isNotEmpty()
            if (hasSessions) {
                refreshNow()
            } else {
                dashboard = DemoData.dashboard
            }
        }
    }

    val openBackupRestore: () -> Unit = {
        val settings = appearance
        if (settings != null) {
            backupRestoreLauncher.launch(
                Intent(context, BackupRestoreActivity::class.java).apply {
                    putExtra(BackupRestoreActivity.EXTRA_THEME_PACK, settings.themePack.storageKey)
                    putExtra(BackupRestoreActivity.EXTRA_DARK_THEME, darkTheme)
                },
            )
        }
    }

    LaunchedEffect(Unit) {
        BackgroundRefreshScheduler.sync(context, notificationSettingsStore.load())
    }

    // 每次 App 真正回到前台（onStart）自动刷新一次；子页面已主动刷新时会被 refreshing 去重。
    LaunchedEffect(foregroundTick, appLockUnlocked) {
        if (foregroundTick > 0 && hasSessions && (!appLockEnabled || appLockUnlocked) && !refreshing) {
            refreshNow()
        }
    }

    val current = appearance
    CompositionLocalProvider(LocalAppIconSelection provides iconSelection) {
        when {
            current == null -> OnboardingScreen(
                initialTheme = null,
                initialIcon = iconSelection,
                replay = false,
                darkThemeOverride = darkTheme,
                onDone = { pack, icon ->
                    update(AppearanceSettings(themePack = pack, mode = AppearanceMode.SYSTEM))
                    updateIconSelection(icon)
                },
            )
            showGuide -> OnboardingScreen(
                initialTheme = current.themePack,
                initialIcon = iconSelection,
                replay = true,
                darkThemeOverride = darkTheme,
                onDone = { pack, icon ->
                    update(current.copy(themePack = pack))
                    updateIconSelection(icon)
                    showGuide = false
                },
                onClose = { showGuide = false },
            )
            appLockEnabled && !appLockUnlocked -> when (current.themePack) {
                ThemePack.APPLE -> AppleTheme(darkTheme = darkTheme) {
                    AppleAppLockScreen(onUnlock = onUnlockRequest)
                }
                ThemePack.MIUIX -> MiuixTheme(
                    colors = if (darkTheme) darkColorScheme() else lightColorScheme(),
                ) {
                    MiuixAppLockScreen(onUnlock = onUnlockRequest)
                }
            }
            else -> when (current.themePack) {
                ThemePack.APPLE -> AppleAppRoot(
                    darkTheme = darkTheme,
                    appearanceMode = current.mode,
                    data = dashboard,
                    initialTab = selectedTab,
                    onTabChanged = { selectedTab = it },
                    onThemePackChange = { pack -> update(current.copy(themePack = pack)) },
                    onAppearanceModeChange = { nextMode -> update(current.copy(mode = nextMode)) },
                    onAddAccount = { showAddDialog = true },
                    onManageAccounts = openAccountManager,
                    onBackupRestore = openBackupRestore,
                    onOpenConsoleTools = openConsoleTools,
                    notificationSettings = notificationSettings,
                    onOpenNotificationSettings = openNotificationSettings,
                    onOpenUpdate = openGitHubUpdate,
                    onRefresh = refreshNow,
                    appLockEnabled = appLockEnabled,
                    onToggleAppLock = onToggleAppLock,
                    quotaShowsRemaining = quotaShowsRemaining,
                    onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                    onOpenGuide = { showGuide = true },
                    onAppIconChange = updateIconSelection,
                )
                ThemePack.MIUIX -> MiuixAppRoot(
                    darkTheme = darkTheme,
                    appearanceMode = current.mode,
                    data = dashboard,
                    initialTab = selectedTab,
                    onTabChanged = { selectedTab = it },
                    onThemePackChange = { pack -> update(current.copy(themePack = pack)) },
                    onAppearanceModeChange = { nextMode -> update(current.copy(mode = nextMode)) },
                    onAddAccount = { showAddDialog = true },
                    onManageAccounts = openAccountManager,
                    onBackupRestore = openBackupRestore,
                    onOpenConsoleTools = openConsoleTools,
                    notificationSettings = notificationSettings,
                    onOpenNotificationSettings = openNotificationSettings,
                    onOpenUpdate = openGitHubUpdate,
                    onRefresh = refreshNow,
                    appLockEnabled = appLockEnabled,
                    onToggleAppLock = onToggleAppLock,
                    quotaShowsRemaining = quotaShowsRemaining,
                    onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                    onOpenGuide = { showGuide = true },
                    onAppIconChange = updateIconSelection,
                )
            }
        }
    }

    if (showAddDialog) {
        AccountProviderDialog(
            darkTheme = darkTheme,
            onDismiss = { showAddDialog = false },
            onSelect = { platform ->
                showAddDialog = false
                loginLauncher.launch(
                    Intent(context, WebLoginActivity::class.java).apply {
                        putExtra(WebLoginActivity.EXTRA_PLATFORM, platform.name)
                    },
                )
            },
        )
    }
}
