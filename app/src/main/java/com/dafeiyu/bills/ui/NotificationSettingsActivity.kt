package com.dafeiyu.bills.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.dafeiyu.bills.background.BackgroundCheckEngine
import com.dafeiyu.bills.background.BackgroundCheckStateStore
import com.dafeiyu.bills.background.BackgroundRefreshScheduler
import com.dafeiyu.bills.background.FluidCloudNotifications
import com.dafeiyu.bills.background.CheckOutcome
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.background.NotificationSettingsStore
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.apple.AppleBadge
import com.dafeiyu.bills.design.apple.AppleCard
import com.dafeiyu.bills.design.apple.AppleHairline
import com.dafeiyu.bills.design.apple.AppleLiquidBackground
import com.dafeiyu.bills.design.apple.ApplePrimaryButton
import com.dafeiyu.bills.design.apple.AppleSectionHeader
import com.dafeiyu.bills.design.apple.AppleSegmentedControl
import com.dafeiyu.bills.design.apple.AppleTheme
import com.dafeiyu.bills.design.apple.AppleType
import com.dafeiyu.bills.design.miuix.MiuixSegmentedControl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationSettingsActivity : ComponentActivity() {
    private var resumeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val darkTheme = intent.getBooleanExtra(EXTRA_DARK_THEME, false)
        val themePack = ThemePack.fromKey(intent.getStringExtra(EXTRA_THEME_PACK)) ?: ThemePack.APPLE
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT),
        )
        setContent {
            val view = LocalView.current
            SideEffect {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
            NotificationSettingsTheme(themePack, darkTheme) {
                NotificationSettingsRoute(
                    darkTheme = darkTheme,
                    themePack = themePack,
                    resumeTick = resumeTick,
                    onBack = {
                        setResult(RESULT_OK)
                        finish()
                    },
                    onNotificationPermissionChanged = ::refreshResumeState,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }

    private fun refreshResumeState() {
        resumeTick++
    }

    companion object {
        const val EXTRA_THEME_PACK = "theme_pack"
        const val EXTRA_DARK_THEME = "dark_theme"
    }
}

@Composable
private fun NotificationSettingsTheme(
    themePack: ThemePack,
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    if (themePack == ThemePack.APPLE) {
        AppleTheme(darkTheme = darkTheme, content = content)
    } else {
        MiuixTheme(
            colors = if (darkTheme) darkColorScheme() else lightColorScheme(),
            content = content,
        )
    }
}

@Composable
private fun NotificationSettingsRoute(
    darkTheme: Boolean,
    themePack: ThemePack,
    resumeTick: Int,
    onBack: () -> Unit,
    onNotificationPermissionChanged: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isApple = themePack == ThemePack.APPLE
    val settingsStore = remember { NotificationSettingsStore(context) }
    val stateStore = remember { BackgroundCheckStateStore(context) }
    var settings by remember { mutableStateOf(settingsStore.load()) }
    var lastOutcome by remember { mutableStateOf(stateStore.loadLastOutcome()) }
    var notificationsAllowed by remember { mutableStateOf(hasUsableNotificationPermission(context)) }
    var checking by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var statusIsError by remember { mutableStateOf(false) }
    var showCustomInterval by remember { mutableStateOf(false) }
    var fluidCloudAllowed by remember { mutableStateOf(FluidCloudNotifications.canPost(context)) }

    BackHandler(onBack = onBack)

    LaunchedEffect(resumeTick) {
        notificationsAllowed = hasUsableNotificationPermission(context)
        fluidCloudAllowed = FluidCloudNotifications.canPost(context)
        lastOutcome = stateStore.loadLastOutcome()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        notificationsAllowed = hasUsableNotificationPermission(context)
        onNotificationPermissionChanged()
    }

    fun requestNotificationAccess() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            runCatching {
                context.startActivity(
                    Intent(AndroidSettings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(AndroidSettings.EXTRA_APP_PACKAGE, context.packageName)
                    },
                )
            }
        } else {
            notificationsAllowed = true
        }
    }

    fun updateSettings(next: NotificationSettings) {
        val normalized = next.normalized()
        settings = normalized
        settingsStore.save(normalized)
        BackgroundRefreshScheduler.sync(context, normalized)
    }

    fun checkNow() {
        if (checking) return
        checking = true
        statusMessage = null
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) { BackgroundCheckEngine.runCheck(context) }
            }
            checking = false
            result.onSuccess { outcome ->
                lastOutcome = outcome
                statusMessage = outcome.message
                statusIsError = outcome.errorCount > 0
            }.onFailure { error ->
                lastOutcome = stateStore.loadLastOutcome()
                statusMessage = "检查失败：${error.message ?: "请检查网络后重试"}"
                statusIsError = true
            }
        }
    }

    fun openFluidCloudSettings() {
        FluidCloudNotifications.openSystemSettings(context)
    }

    fun sendFluidCloudTest() {
        fluidCloudAllowed = FluidCloudNotifications.canPost(context)
        if (!fluidCloudAllowed) {
            statusMessage = if (!FluidCloudNotifications.isSupported()) {
                "当前系统版本不支持流体云提醒"
            } else {
                "系统尚未允许本应用使用流体云，请先点「去系统开启流体云」授权"
            }
            statusIsError = true
            return
        }
        if (!settings.fluidCloudEnabled) {
            statusMessage = "请先开启「流体云实时提醒」开关"
            statusIsError = true
            return
        }
        val ok = FluidCloudNotifications.postTest(context)
        statusMessage = if (ok) "测试提醒已发送：先显示悬浮横幅，随后转入流体云（约 1 分钟后自动收起）" else "测试提醒发送失败，请检查系统通知权限"
        statusIsError = !ok
    }

    val screenContent: @Composable () -> Unit = {
        if (isApple) {
            AppleNotificationSettingsScreen(
                settings = settings,
                notificationsAllowed = notificationsAllowed,
                lastOutcome = lastOutcome,
                checking = checking,
                statusMessage = statusMessage,
                statusIsError = statusIsError,
                onBack = onBack,
                onSettingsChange = ::updateSettings,
                onRequestPermission = ::requestNotificationAccess,
                onCheckNow = ::checkNow,
                onCustomInterval = { showCustomInterval = true },
                fluidCloudSupported = FluidCloudNotifications.isSupported(),
                fluidCloudAllowed = fluidCloudAllowed,
                onOpenFluidCloudSettings = ::openFluidCloudSettings,
                onSendFluidCloudTest = ::sendFluidCloudTest,
            )
        } else {
            MiuixNotificationSettingsScreen(
                settings = settings,
                notificationsAllowed = notificationsAllowed,
                lastOutcome = lastOutcome,
                checking = checking,
                statusMessage = statusMessage,
                statusIsError = statusIsError,
                onBack = onBack,
                onSettingsChange = ::updateSettings,
                onRequestPermission = ::requestNotificationAccess,
                onCheckNow = ::checkNow,
                onCustomInterval = { showCustomInterval = true },
                fluidCloudSupported = FluidCloudNotifications.isSupported(),
                fluidCloudAllowed = fluidCloudAllowed,
                onOpenFluidCloudSettings = ::openFluidCloudSettings,
                onSendFluidCloudTest = ::sendFluidCloudTest,
            )
        }
    }
    screenContent()

    if (showCustomInterval) {
        CustomIntervalDialog(
            currentMinutes = settings.intervalMinutes,
            palette = notificationDialogPalette(themePack),
            isApple = isApple,
            onDismiss = { showCustomInterval = false },
            onConfirm = { minutes ->
                updateSettings(settings.copy(intervalMinutes = minutes))
                showCustomInterval = false
            },
        )
    }
}

@Composable
private fun AppleNotificationSettingsScreen(
    settings: NotificationSettings,
    notificationsAllowed: Boolean,
    lastOutcome: CheckOutcome?,
    checking: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onBack: () -> Unit,
    onSettingsChange: (NotificationSettings) -> Unit,
    onRequestPermission: () -> Unit,
    onCheckNow: () -> Unit,
    onCustomInterval: () -> Unit,
    fluidCloudSupported: Boolean,
    fluidCloudAllowed: Boolean,
    onOpenFluidCloudSettings: () -> Unit,
    onSendFluidCloudTest: () -> Unit,
) {
    val palette = AppleTheme.palette
    val dialogPalette = NotificationUiPalette(
        accent = palette.blue,
        accentSoft = palette.blue.copy(alpha = 0.13f),
        text = palette.label,
        secondary = palette.secondaryLabel,
        card = palette.card,
        field = palette.secondaryFill,
        border = palette.cardBorder,
        success = palette.green,
        danger = palette.red,
        dark = palette.isDark,
    )
    val intervals = listOf(60, 180, 360, 720)
    val openCodeThresholds = listOf(1, 5, 10, 20)
    val deepSeekThresholds = listOf(5, 10, 20, 50)
    val quotaThresholds = listOf(10, 20, 30, 50)
    val spikeThresholds = listOf(50, 100, 200)

    AppleLiquidBackground(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(0.6.dp, palette.cardBorder, CircleShape)
                            .noticeCleanClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "返回",
                            colorFilter = ColorFilter.tint(palette.label),
                            modifier = Modifier.size(27.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    BasicText(
                        text = "通知与后台检查",
                        style = AppleType.title1.copy(color = palette.label),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    AppleBadge(
                        text = if (settings.backgroundEnabled) "已开启" else "未开启",
                        color = if (settings.backgroundEnabled) palette.green else palette.secondaryLabel,
                    )
                }
            }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(17.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoticeIconBox(
                            icon = Icons.Rounded.Notifications,
                            accent = if (notificationsAllowed) palette.green else palette.orange,
                            background = if (notificationsAllowed) palette.green.copy(alpha = 0.13f) else palette.orange.copy(alpha = 0.13f),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = if (notificationsAllowed) "系统通知已允许" else "系统通知未开启",
                                style = AppleType.headline.copy(color = palette.label),
                            )
                            Spacer(Modifier.height(3.dp))
                            BasicText(
                                text = if (notificationsAllowed) {
                                    "提醒会显示在系统通知中心，点击可直接回到大肥鱼账单。"
                                } else {
                                    "仍可执行后台检查，但在授权前不会弹出提醒。"
                                },
                                style = AppleType.footnote.copy(color = palette.secondaryLabel),
                            )
                        }
                    }
                    if (!notificationsAllowed) {
                        Spacer(Modifier.height(13.dp))
                        NoticeOutlineButton(
                            text = "开启通知权限",
                            palette = dialogPalette,
                            isApple = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onRequestPermission,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    AppleHairline()
                    Spacer(Modifier.height(13.dp))
                    BasicText(
                        text = lastOutcome?.message ?: "尚未执行后台检查",
                        style = AppleType.subheadline.copy(
                            color = palette.label,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = lastOutcome?.let { "上次检查：${formatNoticeTime(it.completedAt)}" }
                            ?: "开启后台检查后，系统会在联网时按设定间隔自动同步。",
                        style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    )
                    Spacer(Modifier.height(13.dp))
                    ApplePrimaryButton(
                        text = if (checking) "正在检查…" else "立即检查一次",
                        icon = Icons.Rounded.Refresh,
                        onClick = onCheckNow,
                        enabled = !checking,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (!statusMessage.isNullOrBlank()) {
                item {
                    NoticeStatusBanner(
                        message = statusMessage,
                        isError = statusIsError,
                        palette = dialogPalette,
                        isApple = true,
                    )
                }
            }
            item { AppleSectionHeader(title = "流体云提醒") }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    if (!fluidCloudSupported) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NoticeIconBox(
                                icon = Icons.Rounded.CloudOff,
                                accent = palette.secondaryLabel,
                                background = palette.secondaryFill,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "当前系统不支持流体云实时提醒",
                                    style = AppleType.headline.copy(color = palette.label),
                                )
                                Spacer(Modifier.height(3.dp))
                                BasicText(
                                    text = "流体云提醒需要 Android 16 及以上版本；普通通知不受影响。",
                                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .noticeCleanClickable {
                                    onSettingsChange(settings.copy(fluidCloudEnabled = !settings.fluidCloudEnabled))
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NoticeIconBox(
                                icon = Icons.Rounded.Cloud,
                                accent = palette.teal,
                                background = palette.teal.copy(alpha = 0.13f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "流体云实时提醒",
                                    style = AppleType.headline.copy(color = palette.label),
                                )
                                Spacer(Modifier.height(3.dp))
                                BasicText(
                                    text = if (fluidCloudAllowed) {
                                        "已开启流体云；若未看到悬浮横幅，请在系统设置中同时开启「横幅」"
                                    } else {
                                        "需在系统设置中开启「流体云显示实时活动」"
                                    },
                                    style = AppleType.footnote.copy(
                                        color = if (fluidCloudAllowed) palette.teal else palette.orange,
                                    ),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            NoticeSwitch(checked = settings.fluidCloudEnabled, palette = dialogPalette)
                        }
                        Spacer(Modifier.height(12.dp))
                        AppleHairline()
                        Spacer(Modifier.height(12.dp))
                        BasicText(
                            text = "提醒触发时先弹出悬浮横幅，随后转为流体云胶囊，约 1 分钟后自动收起，不会常驻。低余额、低额度、登录失效、额度重置、用量突增均适用。",
                            style = AppleType.footnote.copy(color = palette.secondaryLabel, lineHeight = 18.sp),
                        )
                        if (!fluidCloudAllowed) {
                            Spacer(Modifier.height(12.dp))
                            NoticeOutlineButton(
                                text = "去系统开启流体云",
                                palette = dialogPalette,
                                isApple = true,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onOpenFluidCloudSettings,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        NoticeOutlineButton(
                            text = "发送测试流体云通知",
                            palette = dialogPalette,
                            isApple = true,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onSendFluidCloudTest,
                        )
                    }
                }
            }
            item { AppleSectionHeader(title = "后台定时检查") }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    NoticeToggleRow(
                        title = "开启后台检查",
                        subtitle = "联网时由 Android 后台定期刷新 OpenCode 与 DeepSeek 数据",
                        checked = settings.backgroundEnabled,
                        palette = dialogPalette,
                        isApple = true,
                        onClick = { onSettingsChange(settings.copy(backgroundEnabled = !settings.backgroundEnabled)) },
                    )
                    Spacer(Modifier.height(12.dp))
                    AppleHairline()
                    Spacer(Modifier.height(13.dp))
                    BasicText(
                        text = "检查间隔",
                        style = AppleType.subheadline.copy(
                            color = palette.label,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                    Spacer(Modifier.height(9.dp))
                    AppleSegmentedControl(
                        options = listOf("1 小时", "3 小时", "6 小时", "12 小时", "自定义"),
                        selectedIndex = backgroundIntervalIndex(settings.intervalMinutes, intervals),
                        onSelected = { index ->
                            if (index < intervals.size) {
                                onSettingsChange(settings.copy(intervalMinutes = intervals[index]))
                            } else {
                                onCustomInterval()
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (settings.intervalMinutes !in intervals) {
                        Spacer(Modifier.height(8.dp))
                        BasicText(
                            text = "当前自定义：每 ${formatBackgroundInterval(settings.intervalMinutes)}",
                            style = AppleType.footnote.copy(
                                color = palette.blue,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
            item { AppleSectionHeader(title = "提醒项目") }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    NoticeToggleRow(
                        title = "低余额提醒",
                        subtitle = "余额跌破阈值时提醒一次；余额恢复后，下次跌破会重新提醒",
                        checked = settings.notifyLowBalance,
                        palette = dialogPalette,
                        isApple = true,
                        onClick = { onSettingsChange(settings.copy(notifyLowBalance = !settings.notifyLowBalance)) },
                    )
                    AppleHairline(Modifier.padding(start = 36.dp))
                    NoticeToggleRow(
                        title = "低额度提醒",
                        subtitle = "任一 5 小时、本周或本月额度剩余不高于设定百分比时提醒",
                        checked = settings.notifyLowQuota,
                        palette = dialogPalette,
                        isApple = true,
                        onClick = { onSettingsChange(settings.copy(notifyLowQuota = !settings.notifyLowQuota)) },
                    )
                    AppleHairline(Modifier.padding(start = 36.dp))
                    NoticeToggleRow(
                        title = "登录失效提醒",
                        subtitle = "账号会话过期、授权失效或 Cookie 失效时提醒重新登录",
                        checked = settings.notifyLoginFailure,
                        palette = dialogPalette,
                        isApple = true,
                        onClick = { onSettingsChange(settings.copy(notifyLoginFailure = !settings.notifyLoginFailure)) },
                    )
                    AppleHairline(Modifier.padding(start = 36.dp))
                    NoticeToggleRow(
                        title = "额度重置提醒",
                        subtitle = "同一额度周期已用比例下降至少 25 个百分点时提醒",
                        checked = settings.notifyQuotaReset,
                        palette = dialogPalette,
                        isApple = true,
                        onClick = { onSettingsChange(settings.copy(notifyQuotaReset = !settings.notifyQuotaReset)) },
                    )
                    AppleHairline(Modifier.padding(start = 36.dp))
                    NoticeToggleRow(
                        title = "用量突增提醒",
                        subtitle = "账期累计费用相对上次检查增长达到设定比例时提醒",
                        checked = settings.notifyUsageSpike,
                        palette = dialogPalette,
                        isApple = true,
                        onClick = { onSettingsChange(settings.copy(notifyUsageSpike = !settings.notifyUsageSpike)) },
                    )
                }
            }
            item { AppleSectionHeader(title = "提醒阈值") }
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(16.dp),
                    shape = RoundedCornerShape(26.dp),
                ) {
                    NoticeThresholdBlock(
                        title = "OpenCode 低余额（USD）",
                        options = openCodeThresholds.map { "$$it" },
                        selectedIndex = nearestPresetIndex(settings.openCodeLowBalanceUsd, openCodeThresholds),
                        onSelected = { onSettingsChange(settings.copy(openCodeLowBalanceUsd = openCodeThresholds[it])) },
                        isApple = true,
                    )
                    Spacer(Modifier.height(13.dp))
                    AppleHairline()
                    Spacer(Modifier.height(13.dp))
                    NoticeThresholdBlock(
                        title = "DeepSeek 低余额（CNY）",
                        options = deepSeekThresholds.map { "¥$it" },
                        selectedIndex = nearestPresetIndex(settings.deepSeekLowBalanceCny, deepSeekThresholds),
                        onSelected = { onSettingsChange(settings.copy(deepSeekLowBalanceCny = deepSeekThresholds[it])) },
                        isApple = true,
                    )
                    Spacer(Modifier.height(13.dp))
                    AppleHairline()
                    Spacer(Modifier.height(13.dp))
                    NoticeThresholdBlock(
                        title = "低额度提醒（剩余不高于）",
                        options = quotaThresholds.map { "$it%" },
                        selectedIndex = nearestPresetIndex(settings.lowQuotaPercent, quotaThresholds),
                        onSelected = { onSettingsChange(settings.copy(lowQuotaPercent = quotaThresholds[it])) },
                        isApple = true,
                    )
                    Spacer(Modifier.height(13.dp))
                    AppleHairline()
                    Spacer(Modifier.height(13.dp))
                    NoticeThresholdBlock(
                        title = "用量突增阈值",
                        options = spikeThresholds.map { "+$it%" },
                        selectedIndex = nearestPresetIndex(settings.usageSpikePercent, spikeThresholds),
                        onSelected = { onSettingsChange(settings.copy(usageSpikePercent = spikeThresholds[it])) },
                        isApple = true,
                    )
                }
            }
            item {
                BasicText(
                    text = "Android / ColorOS 可能限制后台任务；低电量时会自动延后检查以节省电量。若长期未自动检查，可在系统设置中允许自启动和后台耗电无限制；提醒仅在本机生成，不经过云端。",
                    style = AppleType.caption.copy(
                        color = palette.secondaryLabel,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun MiuixNotificationSettingsScreen(
    settings: NotificationSettings,
    notificationsAllowed: Boolean,
    lastOutcome: CheckOutcome?,
    checking: Boolean,
    statusMessage: String?,
    statusIsError: Boolean,
    onBack: () -> Unit,
    onSettingsChange: (NotificationSettings) -> Unit,
    onRequestPermission: () -> Unit,
    onCheckNow: () -> Unit,
    onCustomInterval: () -> Unit,
    fluidCloudSupported: Boolean,
    fluidCloudAllowed: Boolean,
    onOpenFluidCloudSettings: () -> Unit,
    onSendFluidCloudTest: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val uiPalette = NotificationUiPalette(
        accent = colors.primary,
        accentSoft = colors.secondaryContainer,
        text = colors.onSurface,
        secondary = colors.onSurfaceVariantSummary,
        card = colors.surfaceContainerHigh,
        field = colors.surfaceContainer,
        border = colors.dividerLine,
        success = Color(0xFF2A9D62),
        danger = colors.error,
        dark = false,
    )
    val intervals = listOf(60, 180, 360, 720)
    val openCodeThresholds = listOf(1, 5, 10, 20)
    val deepSeekThresholds = listOf(5, 10, 20, 50)
    val quotaThresholds = listOf(10, 20, 30, 50)
    val spikeThresholds = listOf(50, 100, 200)

    Box(modifier = Modifier.fillMaxSize().background(colors.surface)) {
        LazyColumn(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 880.dp)
                .fillMaxWidth()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .noticeCleanClickable(onClick = onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "返回",
                            // 深色模式下避免“灰底灰箭头”：改用与卡片同级的容器色配高对比前景色。
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(27.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MiuixText(
                        text = "通知与后台检查",
                        color = colors.onSurface,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (settings.backgroundEnabled) uiPalette.accentSoft else colors.surfaceContainer,
                            )
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                    ) {
                        MiuixText(
                            text = if (settings.backgroundEnabled) "已开启" else "未开启",
                            color = if (settings.backgroundEnabled) colors.primary else colors.onSurfaceVariantSummary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(17.dp),
                    cornerRadius = 22.dp,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NoticeIconBox(
                            icon = Icons.Rounded.Notifications,
                            accent = if (notificationsAllowed) uiPalette.success else Color(0xFFF39A2E),
                            background = if (notificationsAllowed) uiPalette.success.copy(alpha = 0.13f) else Color(0xFFF39A2E).copy(alpha = 0.13f),
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            MiuixText(
                                text = if (notificationsAllowed) "系统通知已允许" else "系统通知未开启",
                                color = colors.onSurface,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.height(3.dp))
                            MiuixText(
                                text = if (notificationsAllowed) {
                                    "提醒会显示在系统通知中心，点击可直接回到大肥鱼账单。"
                                } else {
                                    "仍可执行后台检查，但在授权前不会弹出提醒。"
                                },
                                color = colors.onSurfaceVariantSummary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                            )
                        }
                    }
                    if (!notificationsAllowed) {
                        Spacer(Modifier.height(13.dp))
                        NoticeOutlineButton(
                            text = "开启通知权限",
                            palette = uiPalette,
                            isApple = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onRequestPermission,
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                    Spacer(Modifier.height(13.dp))
                    MiuixText(
                        text = lastOutcome?.message ?: "尚未执行后台检查",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.height(4.dp))
                    MiuixText(
                        text = lastOutcome?.let { "上次检查：${formatNoticeTime(it.completedAt)}" }
                            ?: "开启后台检查后，系统会在联网时按设定间隔自动同步。",
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                    Spacer(Modifier.height(13.dp))
                    MiuixButton(
                        onClick = onCheckNow,
                        enabled = !checking,
                        modifier = Modifier.fillMaxWidth(),
                        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
                    ) {
                        Image(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            colorFilter = ColorFilter.tint(colors.onPrimary),
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(7.dp))
                        MiuixText(
                            text = if (checking) "正在检查…" else "立即检查一次",
                            color = colors.onPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
            if (!statusMessage.isNullOrBlank()) {
                item {
                    NoticeStatusBanner(
                        message = statusMessage,
                        isError = statusIsError,
                        palette = uiPalette,
                        isApple = false,
                    )
                }
            }
            item { SmallTitle(text = "流体云提醒") }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 22.dp,
                ) {
                    if (!fluidCloudSupported) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NoticeIconBox(
                                icon = Icons.Rounded.CloudOff,
                                accent = colors.onSurfaceVariantSummary,
                                background = colors.surfaceContainer,
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                MiuixText(
                                    text = "当前系统不支持流体云实时提醒",
                                    color = colors.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(3.dp))
                                MiuixText(
                                    text = "流体云提醒需要 Android 16 及以上版本；普通通知不受影响。",
                                    color = colors.onSurfaceVariantSummary,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .noticeCleanClickable {
                                    onSettingsChange(settings.copy(fluidCloudEnabled = !settings.fluidCloudEnabled))
                                },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NoticeIconBox(
                                icon = Icons.Rounded.Cloud,
                                accent = Color(0xFF2AA8C4),
                                background = Color(0xFF2AA8C4).copy(alpha = 0.13f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                MiuixText(
                                    text = "流体云实时提醒",
                                    color = colors.onSurface,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(Modifier.height(3.dp))
                                MiuixText(
                                    text = if (fluidCloudAllowed) {
                                        "已开启流体云；若未看到悬浮横幅，请在系统设置中同时开启「横幅」"
                                    } else {
                                        "需在系统设置中开启「流体云显示实时活动」"
                                    },
                                    color = if (fluidCloudAllowed) Color(0xFF2A9D62) else Color(0xFFF39A2E),
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            NoticeSwitch(checked = settings.fluidCloudEnabled, palette = uiPalette)
                        }
                        Spacer(Modifier.height(12.dp))
                        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                        Spacer(Modifier.height(12.dp))
                        MiuixText(
                            text = "提醒触发时先弹出悬浮横幅，随后转为流体云胶囊，约 1 分钟后自动收起，不会常驻。低余额、低额度、登录失效、额度重置、用量突增均适用。",
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                        if (!fluidCloudAllowed) {
                            Spacer(Modifier.height(12.dp))
                            NoticeOutlineButton(
                                text = "去系统开启流体云",
                                palette = uiPalette,
                                isApple = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onOpenFluidCloudSettings,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        NoticeOutlineButton(
                            text = "发送测试流体云通知",
                            palette = uiPalette,
                            isApple = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onSendFluidCloudTest,
                        )
                    }
                }
            }
            item { SmallTitle(text = "后台定时检查") }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 22.dp,
                ) {
                    NoticeToggleRow(
                        title = "开启后台检查",
                        subtitle = "联网时由 Android 后台定期刷新 OpenCode 与 DeepSeek 数据",
                        checked = settings.backgroundEnabled,
                        palette = uiPalette,
                        isApple = false,
                        onClick = { onSettingsChange(settings.copy(backgroundEnabled = !settings.backgroundEnabled)) },
                    )
                    Spacer(Modifier.height(12.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                    Spacer(Modifier.height(13.dp))
                    MiuixText(
                        text = "检查间隔",
                        color = colors.onSurface,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(9.dp))
                    MiuixSegmentedControl(
                        options = listOf("1 小时", "3 小时", "6 小时", "12 小时", "自定义"),
                        selectedIndex = backgroundIntervalIndex(settings.intervalMinutes, intervals),
                        onSelected = { index ->
                            if (index < intervals.size) {
                                onSettingsChange(settings.copy(intervalMinutes = intervals[index]))
                            } else {
                                onCustomInterval()
                            }
                        },
                    )
                    if (settings.intervalMinutes !in intervals) {
                        Spacer(Modifier.height(8.dp))
                        MiuixText(
                            text = "当前自定义：每 ${formatBackgroundInterval(settings.intervalMinutes)}",
                            color = colors.primary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
            item { SmallTitle(text = "提醒项目") }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    cornerRadius = 22.dp,
                ) {
                    NoticeToggleRow(
                        title = "低余额提醒",
                        subtitle = "余额跌破阈值时提醒一次；余额恢复后，下次跌破会重新提醒",
                        checked = settings.notifyLowBalance,
                        palette = uiPalette,
                        isApple = false,
                        onClick = { onSettingsChange(settings.copy(notifyLowBalance = !settings.notifyLowBalance)) },
                    )
                    Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(colors.dividerLine))
                    NoticeToggleRow(
                        title = "低额度提醒",
                        subtitle = "任一 5 小时、本周或本月额度剩余不高于设定百分比时提醒",
                        checked = settings.notifyLowQuota,
                        palette = uiPalette,
                        isApple = false,
                        onClick = { onSettingsChange(settings.copy(notifyLowQuota = !settings.notifyLowQuota)) },
                    )
                    Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(colors.dividerLine))
                    NoticeToggleRow(
                        title = "登录失效提醒",
                        subtitle = "账号会话过期、授权失效或 Cookie 失效时提醒重新登录",
                        checked = settings.notifyLoginFailure,
                        palette = uiPalette,
                        isApple = false,
                        onClick = { onSettingsChange(settings.copy(notifyLoginFailure = !settings.notifyLoginFailure)) },
                    )
                    Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(colors.dividerLine))
                    NoticeToggleRow(
                        title = "额度重置提醒",
                        subtitle = "同一额度周期已用比例下降至少 25 个百分点时提醒",
                        checked = settings.notifyQuotaReset,
                        palette = uiPalette,
                        isApple = false,
                        onClick = { onSettingsChange(settings.copy(notifyQuotaReset = !settings.notifyQuotaReset)) },
                    )
                    Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(colors.dividerLine))
                    NoticeToggleRow(
                        title = "用量突增提醒",
                        subtitle = "账期累计费用相对上次检查增长达到设定比例时提醒",
                        checked = settings.notifyUsageSpike,
                        palette = uiPalette,
                        isApple = false,
                        onClick = { onSettingsChange(settings.copy(notifyUsageSpike = !settings.notifyUsageSpike)) },
                    )
                }
            }
            item { SmallTitle(text = "提醒阈值") }
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(16.dp),
                    cornerRadius = 22.dp,
                ) {
                    NoticeThresholdBlock(
                        title = "OpenCode 低余额（USD）",
                        options = openCodeThresholds.map { "$$it" },
                        selectedIndex = nearestPresetIndex(settings.openCodeLowBalanceUsd, openCodeThresholds),
                        onSelected = { onSettingsChange(settings.copy(openCodeLowBalanceUsd = openCodeThresholds[it])) },
                        isApple = false,
                    )
                    Spacer(Modifier.height(13.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                    Spacer(Modifier.height(13.dp))
                    NoticeThresholdBlock(
                        title = "DeepSeek 低余额（CNY）",
                        options = deepSeekThresholds.map { "¥$it" },
                        selectedIndex = nearestPresetIndex(settings.deepSeekLowBalanceCny, deepSeekThresholds),
                        onSelected = { onSettingsChange(settings.copy(deepSeekLowBalanceCny = deepSeekThresholds[it])) },
                        isApple = false,
                    )
                    Spacer(Modifier.height(13.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                    Spacer(Modifier.height(13.dp))
                    NoticeThresholdBlock(
                        title = "低额度提醒（剩余不高于）",
                        options = quotaThresholds.map { "$it%" },
                        selectedIndex = nearestPresetIndex(settings.lowQuotaPercent, quotaThresholds),
                        onSelected = { onSettingsChange(settings.copy(lowQuotaPercent = quotaThresholds[it])) },
                        isApple = false,
                    )
                    Spacer(Modifier.height(13.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
                    Spacer(Modifier.height(13.dp))
                    NoticeThresholdBlock(
                        title = "用量突增阈值",
                        options = spikeThresholds.map { "+$it%" },
                        selectedIndex = nearestPresetIndex(settings.usageSpikePercent, spikeThresholds),
                        onSelected = { onSettingsChange(settings.copy(usageSpikePercent = spikeThresholds[it])) },
                        isApple = false,
                    )
                }
            }
            item {
                MiuixText(
                    text = "Android / ColorOS 可能限制后台任务；低电量时会自动延后检查以节省电量。若长期未自动检查，可在系统设置中允许自启动和后台耗电无限制；提醒仅在本机生成，不经过云端。",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                )
            }
        }
    }
}

private data class NotificationUiPalette(
    val accent: Color,
    val accentSoft: Color,
    val text: Color,
    val secondary: Color,
    val card: Color,
    val field: Color,
    val border: Color,
    val success: Color,
    val danger: Color,
    val dark: Boolean,
)

@Composable
private fun NoticeIconBox(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    background: Color,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            imageVector = icon,
            contentDescription = null,
            colorFilter = ColorFilter.tint(accent),
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
private fun NoticeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: NotificationUiPalette,
    isApple: Boolean,
    onClick: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.body.fontFamily else null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .noticeCleanClickable(onClick = onClick)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            BasicText(
                text = title,
                style = TextStyle(
                    color = palette.text,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = fontFamily,
                ),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = subtitle,
                style = TextStyle(
                    color = palette.secondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    fontFamily = fontFamily,
                ),
            )
        }
        Spacer(Modifier.width(12.dp))
        NoticeSwitch(checked = checked, palette = palette)
    }
}

@Composable
private fun NoticeSwitch(
    checked: Boolean,
    palette: NotificationUiPalette,
) {
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 25.dp else 3.dp,
        label = "notice-switch-thumb",
    )
    val trackColor = if (checked) {
        palette.accent
    } else {
        palette.field
    }
    Box(
        modifier = Modifier
            .width(52.dp)
            .height(30.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(0.7.dp, if (checked) palette.accent else palette.border, CircleShape),
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset, y = 3.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(0.5.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
        )
    }
}

@Composable
private fun NoticeOutlineButton(
    text: String,
    palette: NotificationUiPalette,
    isApple: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val fontFamily = if (isApple) AppleType.subheadline.fontFamily else null
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(if (isApple) CircleShape else RoundedCornerShape(16.dp))
            .background(palette.accentSoft)
            .noticeCleanClickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = palette.accent,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun NoticeThresholdBlock(
    title: String,
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    isApple: Boolean,
) {
    val fontFamily = if (isApple) AppleType.subheadline.fontFamily else null
    val textColor = if (isApple) AppleTheme.palette.label else MiuixTheme.colorScheme.onSurface
    Column {
        BasicText(
            text = title,
            style = TextStyle(
                color = textColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
            ),
        )
        Spacer(Modifier.height(9.dp))
        if (isApple) {
            AppleSegmentedControl(
                options = options,
                selectedIndex = selectedIndex,
                onSelected = onSelected,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            MiuixSegmentedControl(
                options = options,
                selectedIndex = selectedIndex,
                onSelected = onSelected,
            )
        }
    }
}

@Composable
private fun NoticeStatusBanner(
    message: String,
    isError: Boolean,
    palette: NotificationUiPalette,
    isApple: Boolean,
) {
    val accent = if (isError) palette.danger else palette.success
    val fontFamily = if (isApple) AppleType.footnote.fontFamily else null
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(if (isApple) 18.dp else 14.dp))
            .background(accent.copy(alpha = 0.12f))
            .border(0.7.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(if (isApple) 18.dp else 14.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(accent),
        )
        Spacer(Modifier.width(9.dp))
        BasicText(
            text = message,
            style = TextStyle(
                color = accent,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun Modifier.noticeCleanClickable(onClick: () -> Unit): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    return clickable(
        interactionSource = interactionSource,
        indication = null,
        role = Role.Button,
        onClick = onClick,
    )
}

private fun nearestPresetIndex(value: Int, presets: List<Int>): Int {
    val valid = presets.indices
    return valid.minByOrNull { kotlin.math.abs(presets[it] - value) } ?: 0
}

private fun formatNoticeTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return "未知时间"
    return SimpleDateFormat("MM月dd日 HH:mm", Locale.SIMPLIFIED_CHINESE).format(Date(epochMillis))
}

private fun hasUsableNotificationPermission(context: android.content.Context): Boolean =
    NotificationManagerCompat.from(context).areNotificationsEnabled()

@Composable
private fun notificationDialogPalette(themePack: ThemePack): NotificationUiPalette {
    return if (themePack == ThemePack.APPLE) {
        val palette = AppleTheme.palette
        NotificationUiPalette(
            accent = palette.blue,
            accentSoft = palette.blue.copy(alpha = 0.13f),
            text = palette.label,
            secondary = palette.secondaryLabel,
            card = palette.cardStrong,
            field = palette.secondaryFill,
            border = palette.cardBorder,
            success = palette.green,
            danger = palette.red,
            dark = palette.isDark,
        )
    } else {
        val colors = MiuixTheme.colorScheme
        NotificationUiPalette(
            accent = colors.primary,
            accentSoft = colors.secondaryContainer,
            text = colors.onSurface,
            secondary = colors.onSurfaceVariantSummary,
            card = colors.surfaceContainerHigh,
            field = colors.surfaceContainer,
            border = colors.dividerLine,
            success = Color(0xFF2A9D62),
            danger = colors.error,
            dark = false,
        )
    }
}

@Composable
private fun CustomIntervalDialog(
    currentMinutes: Int,
    palette: NotificationUiPalette,
    isApple: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var hoursText by remember(currentMinutes) { mutableStateOf((currentMinutes / 60).toString()) }
    var minutesText by remember(currentMinutes) { mutableStateOf((currentMinutes % 60).toString()) }
    val fontFamily = if (isApple) AppleType.headline.fontFamily else null
    val shape = RoundedCornerShape(if (isApple) 30.dp else 24.dp)
    val hours = hoursText.toIntOrNull()
    val minutes = minutesText.toIntOrNull()
    val totalMinutes = if (hours != null && minutes != null) hours * 60 + minutes else null
    val valid = hours != null && minutes != null &&
        hours in 1..24 && minutes in 0..59 &&
        totalMinutes != null && totalMinutes in 60..1440

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .background(palette.card)
                    .border(0.8.dp, palette.border, shape)
                    .padding(20.dp),
            ) {
                BasicText(
                    text = "自定义检查间隔",
                    style = TextStyle(
                        color = palette.text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "可设置 1–24 小时，最低 1 小时；间隔越长越省电。",
                    style = TextStyle(
                        color = palette.secondary,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(17.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    IntervalNumberField(
                        label = "小时",
                        value = hoursText,
                        onValueChange = { hoursText = it.filter(Char::isDigit).take(2) },
                        palette = palette,
                        isApple = isApple,
                        fontFamily = fontFamily,
                        imeAction = ImeAction.Next,
                        modifier = Modifier.weight(1f),
                    )
                    IntervalNumberField(
                        label = "分钟",
                        value = minutesText,
                        onValueChange = { minutesText = it.filter(Char::isDigit).take(2) },
                        palette = palette,
                        isApple = isApple,
                        fontFamily = fontFamily,
                        imeAction = ImeAction.Done,
                        onDone = { if (valid && totalMinutes != null) onConfirm(totalMinutes) },
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                BasicText(
                    text = when {
                        valid && totalMinutes != null -> "每 ${formatBackgroundInterval(totalMinutes)} 检查一次"
                        else -> "请输入 1–24 小时；分钟范围为 0–59"
                    },
                    style = TextStyle(
                        color = if (valid) palette.accent else palette.danger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = fontFamily,
                    ),
                )
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    NoticeDialogButton(
                        text = "取消",
                        background = palette.field,
                        contentColor = palette.text,
                        fontFamily = fontFamily,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss,
                    )
                    NoticeDialogButton(
                        text = "保存",
                        background = if (valid) palette.accent else palette.accent.copy(alpha = 0.35f),
                        contentColor = Color.White.copy(alpha = if (valid) 1f else 0.75f),
                        fontFamily = fontFamily,
                        enabled = valid,
                        modifier = Modifier.weight(1f),
                        onClick = { if (valid && totalMinutes != null) onConfirm(totalMinutes) },
                    )
                }
            }
        }
    }
}

@Composable
private fun IntervalNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    palette: NotificationUiPalette,
    isApple: Boolean,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    imeAction: ImeAction,
    modifier: Modifier = Modifier,
    onDone: () -> Unit = {},
) {
    Column(modifier = modifier) {
        BasicText(
            text = label,
            style = TextStyle(
                color = palette.secondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = fontFamily,
            ),
        )
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = palette.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontFamily = fontFamily,
            ),
            cursorBrush = SolidColor(palette.accent),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(if (isApple) 16.dp else 13.dp))
                        .background(palette.field)
                        .border(0.8.dp, palette.border, RoundedCornerShape(if (isApple) 16.dp else 13.dp))
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun NoticeDialogButton(
    text: String,
    background: Color,
    contentColor: Color,
    fontFamily: androidx.compose.ui.text.font.FontFamily?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(CircleShape)
            .background(background)
            .then(if (enabled) Modifier.noticeCleanClickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = TextStyle(
                color = contentColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = fontFamily,
            ),
            maxLines = 1,
        )
    }
}

private fun backgroundIntervalIndex(minutes: Int, presets: List<Int>): Int {
    val index = presets.indexOf(minutes)
    return if (index >= 0) index else presets.size
}

private fun formatBackgroundInterval(minutes: Int): String {
    val safe = minutes.coerceAtLeast(60)
    val hours = safe / 60
    val remain = safe % 60
    return when {
        remain == 0 -> "$hours 小时"
        hours == 0 -> "$remain 分钟"
        else -> "$hours 小时 $remain 分钟"
    }
}
