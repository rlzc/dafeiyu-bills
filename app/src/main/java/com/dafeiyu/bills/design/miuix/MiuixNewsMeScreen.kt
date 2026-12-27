package com.dafeiyu.bills.design.miuix

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.BuildConfig
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.model.AnnouncementEntry
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.AppIconPack
import com.dafeiyu.bills.ui.AppIconSelection
import com.dafeiyu.bills.ui.ArticleReaderActivity
import com.dafeiyu.bills.ui.CustomIconStore
import com.dafeiyu.bills.ui.DafeiyuBrandIcon
import com.dafeiyu.bills.ui.LocalAppIconSelection
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixNewsScreen(
    data: DashboardData,
    expanded: Boolean = false,
    scrollBehavior: ScrollBehavior,
) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val entries = when (filter) {
        1 -> data.announcements.filter { it.platform == Platform.DEEPSEEK }
        2 -> data.announcements.filter { it.platform == Platform.OPENCODE }
        else -> data.announcements
    }
    val colors = MiuixTheme.colorScheme
    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 14.dp,
            end = if (expanded) WideContentPadding else 14.dp,
            top = 4.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (expanded) WideGridGap else 12.dp),
    ) {
        item {
            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        MiuixSegmentedControl(
                            options = listOf("全部", "DeepSeek", "OpenCode"),
                            selectedIndex = filter,
                            onSelected = { filter = it },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            } else {
                MiuixSegmentedControl(
                    options = listOf("全部", "DeepSeek", "OpenCode"),
                    selectedIndex = filter,
                    onSelected = { filter = it },
                )
            }
        }
        if (entries.isEmpty()) {
            item {
                MiuixCard(
                    modifier = Modifier.fillMaxWidth(),
                    insideMargin = PaddingValues(20.dp),
                    cornerRadius = 22.dp,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MiuixText(
                            text = when {
                                data.isLoading -> "正在获取官方公告"
                                filter != 0 -> "该平台暂无公告"
                                else -> "暂无公告"
                            },
                            color = colors.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(6.dp))
                        MiuixText(
                            text = when {
                                data.isLoading -> "正在从 OpenCode 与 DeepSeek 官方站点获取最新动态，请稍候。"
                                filter != 0 -> "切换到“全部”查看其他公告，或点击右上角刷新按钮重试。"
                                else -> "暂时无法获取官方公告，点击右上角刷新按钮重试。"
                            },
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }
            }
        } else if (expanded) {
            items(
                items = entries.chunked(2),
                key = { row -> row.joinToString("|") { it.id } },
            ) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    row.forEach { entry ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            MiuixAnnouncementCard(entry = entry, modifier = Modifier.fillMaxSize())
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(entries, key = { it.id }) { entry -> MiuixAnnouncementCard(entry) }
        }
    }
}

@Composable
private fun MiuixAnnouncementCard(
    entry: AnnouncementEntry,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(entry.platform, colors.primary)
    val hasUrl = !entry.url.isNullOrBlank()
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(17.dp),
        cornerRadius = 22.dp,
        onClick = { ArticleReaderActivity.open(context, entry) },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.13f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                MiuixText(
                    text = if (entry.platform == Platform.DEEPSEEK) "DeepSeek" else "OpenCode",
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            if (entry.isTranslated) {
                Spacer(Modifier.width(7.dp))
                MiuixText(text = "机翻", color = colors.onSurfaceVariantSummary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
            if (entry.isImportant) {
                Spacer(Modifier.width(7.dp))
                MiuixText(text = "重要", color = colors.error, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.weight(1f))
            MiuixText(text = entry.dateLabel, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        }
        Spacer(Modifier.height(11.dp))
        MiuixText(
            text = entry.title,
            color = colors.onSurface,
            fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold,
            lineHeight = 25.sp,
        )
        if (entry.summary.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            MiuixText(
                text = entry.summary,
                color = colors.onSurfaceVariantSummary,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = entry.sourceLabel,
                color = colors.onSurfaceVariantSummary,
                fontSize = 11.sp,
                modifier = Modifier.weight(1f),
            )
            if (hasUrl) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.13f))
                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiuixText(
                        text = "查看原文",
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(1.dp))
                    Image(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(accent),
                        modifier = Modifier.size(15.dp),
                    )
                }
            } else {
                MiuixText(text = "暂无原文", color = colors.onSurfaceVariantSummary, fontSize = 11.sp)
            }
        }
    }
}

@Composable
internal fun MiuixMeScreen(
    data: DashboardData,
    expanded: Boolean = false,
    scrollBehavior: ScrollBehavior,
    appearanceMode: AppearanceMode,
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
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
    val openCodeCount = data.summary(Platform.OPENCODE).accountCount
    val deepSeekCount = data.summary(Platform.DEEPSEEK).accountCount
    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 14.dp,
            end = if (expanded) WideContentPadding else 14.dp,
            top = 4.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(if (expanded) WideGridGap else 12.dp),
    ) {
        if (expanded) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(WideGridGap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        MiuixBrandCard(
                            data = data,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        MiuixAppearanceCard(
                            appearanceMode = appearanceMode,
                            onThemePackChange = onThemePackChange,
                            onAppearanceModeChange = onAppearanceModeChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        MiuixQuotaDisplayCard(
                            quotaShowsRemaining = quotaShowsRemaining,
                            onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        MiuixIconLibraryCard(
                            onAppIconChange = onAppIconChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            expanded = true,
                        )
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(WideGridGap),
                        ) {
                            MiuixAccountsDataGroup(
                                openCodeCount = openCodeCount,
                                deepSeekCount = deepSeekCount,
                                appLockEnabled = appLockEnabled,
                                notificationSettings = notificationSettings,
                                onManageAccounts = onManageAccounts,
                                onOpenConsoleTools = onOpenConsoleTools,
                                onBackupRestore = onBackupRestore,
                                onToggleAppLock = onToggleAppLock,
                                onOpenNotificationSettings = onOpenNotificationSettings,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            MiuixSyncUpdateGroup(
                                notificationSettings = notificationSettings,
                                onOpenNotificationSettings = onOpenNotificationSettings,
                                onOpenUpdate = onOpenUpdate,
                                onOpenGuide = onOpenGuide,
                                modifier = Modifier.fillMaxWidth().weight(1f),
                            )
                        }
                    }
                }
            }
        } else {
            item { MiuixBrandCard(data = data) }
            item {
                MiuixAppearanceCard(
                    appearanceMode = appearanceMode,
                    onThemePackChange = onThemePackChange,
                    onAppearanceModeChange = onAppearanceModeChange,
                )
            }
            item { MiuixIconLibraryCard(onAppIconChange = onAppIconChange) }
            item {
                MiuixQuotaDisplayCard(
                    quotaShowsRemaining = quotaShowsRemaining,
                    onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                )
            }
            item {
                MiuixAccountsDataGroup(
                    openCodeCount = openCodeCount,
                    deepSeekCount = deepSeekCount,
                    appLockEnabled = appLockEnabled,
                    notificationSettings = notificationSettings,
                    onManageAccounts = onManageAccounts,
                    onOpenConsoleTools = onOpenConsoleTools,
                    onBackupRestore = onBackupRestore,
                    onToggleAppLock = onToggleAppLock,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                )
            }
            item {
                MiuixSyncUpdateGroup(
                    notificationSettings = notificationSettings,
                    onOpenNotificationSettings = onOpenNotificationSettings,
                    onOpenUpdate = onOpenUpdate,
                    onOpenGuide = onOpenGuide,
                )
            }
        }
    }
}

@Composable
private fun MiuixBrandCard(
    data: DashboardData,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DafeiyuBrandIcon(size = 54.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(text = "大肥鱼账单", color = colors.onSurface, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(3.dp))
                MiuixText(
                    text = if (data.isDemo) "界面预览版本 · 演示数据" else "已连接 ${data.platformSummaries.sumOf { it.accountCount }} 个账号",
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.secondaryContainer)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
            ) {
                MiuixText(text = "v${BuildConfig.VERSION_NAME}", color = colors.onSecondaryContainer, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            data.platformSummaries.forEach { summary ->
                Column(modifier = Modifier.weight(1f)) {
                    MiuixText(text = summary.title, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
                    Spacer(Modifier.height(3.dp))
                    MiuixText(
                        text = formatMoney(summary.balanceTotal, summary.currency),
                        color = colors.onSurface,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiuixAppearanceCard(
    appearanceMode: AppearanceMode,
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(
            text = "外观风格",
            color = colors.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        MiuixSegmentedControl(
            options = listOf("iOS 风格", "Miuix 风格"),
            selectedIndex = ThemePack.MIUIX.ordinal,
            onSelected = { onThemePackChange(ThemePack.entries[it]) },
        )
        Spacer(Modifier.height(12.dp))
        MiuixSegmentedControl(
            options = AppearanceMode.entries.map { it.label },
            selectedIndex = appearanceMode.ordinal,
            onSelected = { onAppearanceModeChange(AppearanceMode.entries[it]) },
        )
    }
}

@Composable
private fun MiuixQuotaDisplayCard(
    quotaShowsRemaining: Boolean,
    onQuotaShowsRemainingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(
            text = "额度显示",
            color = colors.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(12.dp))
        MiuixSegmentedControl(
            options = listOf("进度条显示剩余", "进度条显示已用"),
            selectedIndex = if (quotaShowsRemaining) 0 else 1,
            onSelected = { onQuotaShowsRemainingChange(it == 0) },
        )
        Spacer(Modifier.height(12.dp))
        MiuixText(
            text = "进度条颜色随剩余额度由青变橙、红。",
            color = colors.onSurfaceVariantSummary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}

@Composable
private fun MiuixAccountsDataGroup(
    openCodeCount: Int,
    deepSeekCount: Int,
    appLockEnabled: Boolean,
    notificationSettings: NotificationSettings,
    onManageAccounts: () -> Unit,
    onOpenConsoleTools: () -> Unit,
    onBackupRestore: () -> Unit,
    onToggleAppLock: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    MiuixSettingsGroup(modifier = modifier) {
        MiuixText(
            text = "账户与数据",
            color = colors.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 11.dp, bottom = 11.dp),
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "已添加账号",
            subtitle = "OpenCode $openCodeCount 个 · DeepSeek $deepSeekCount 个",
            accent = colors.primary,
            onClick = onManageAccounts,
            trailing = { MiuixSettingsStatus(text = "管理", color = colors.primary) },
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.Tune,
            title = "控制台操作",
            subtitle = "自动充值 · 支付 · 项目 · 发票 · 退款 · API Key",
            accent = Color(0xFF12A8B8),
            onClick = onOpenConsoleTools,
            trailing = { MiuixSettingsStatus(text = "进入", color = Color(0xFF12A8B8)) },
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.Backup,
            title = "加密备份与恢复",
            subtitle = "独立密码本地加密 · 可逐项恢复",
            accent = Color(0xFF7C5CFC),
            onClick = onBackupRestore,
            trailing = { MiuixSettingsStatus(text = "管理", color = Color(0xFF7C5CFC)) },
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.Fingerprint,
            title = "应用锁",
            subtitle = if (appLockEnabled) {
                "每次离开 App 后回来需用系统身份验证解锁"
            } else {
                "使用系统指纹、面容或锁屏密码验证"
            },
            accent = colors.primary,
            onClick = onToggleAppLock,
            trailing = {
                MiuixSettingsStatus(
                    text = if (appLockEnabled) "已开启" else "未开启",
                    color = if (appLockEnabled) colors.primary else colors.onSurfaceVariantSummary,
                )
            },
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.Notifications,
            title = "通知与后台检查",
            subtitle = if (notificationSettings.backgroundEnabled) {
                "后台检查已开启 · 每 ${miuixIntervalLabel(notificationSettings.intervalMinutes)}"
            } else {
                "低余额、低额度、登录失效等提醒"
            },
            accent = colors.error,
            onClick = onOpenNotificationSettings,
            trailing = {
                MiuixSettingsStatus(
                    text = if (notificationSettings.backgroundEnabled) "已开启" else "设置",
                    color = if (notificationSettings.backgroundEnabled) colors.primary else colors.error,
                )
            },
        )
    }
}

@Composable
private fun MiuixSyncUpdateGroup(
    notificationSettings: NotificationSettings,
    onOpenNotificationSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    MiuixSettingsGroup(modifier = modifier) {
        MiuixText(
            text = "同步与更新",
            color = colors.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 11.dp, bottom = 11.dp),
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.DarkMode,
            title = "后台刷新",
            subtitle = if (notificationSettings.backgroundEnabled) {
                "已开启 · 每 ${miuixIntervalLabel(notificationSettings.intervalMinutes)} 检查一次"
            } else {
                "未开启 · 点击前往通知与后台检查设置"
            },
            accent = colors.primary,
            onClick = onOpenNotificationSettings,
            trailing = {
                MiuixSettingsStatus(
                    text = if (notificationSettings.backgroundEnabled) "已开启" else "未开启",
                    color = if (notificationSettings.backgroundEnabled) colors.primary else colors.onSurfaceVariantSummary,
                )
            },
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.SystemUpdate,
            title = "GitHub 应用内更新",
            subtitle = "当前版本 v${BuildConfig.VERSION_NAME}",
            accent = Color(0xFF7C5CFC),
            onClick = onOpenUpdate,
            trailing = { MiuixSettingsStatus(text = "检查更新", color = Color(0xFF7C5CFC)) },
        )
        MiuixDivider()
        MiuixSettingRow(
            icon = Icons.Rounded.Explore,
            title = "使用引导",
            subtitle = "重新查看页面、外观与图标说明",
            accent = colors.primary,
            onClick = onOpenGuide,
            trailing = { MiuixSettingsStatus(text = "查看", color = colors.primary) },
        )
    }
}

@Composable
private fun MiuixIconLibraryCard(
    onAppIconChange: (AppIconSelection) -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current
    val selection = LocalAppIconSelection.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            if (CustomIconStore.importFromUri(context, uri)) {
                onAppIconChange(selection.copy(useCustom = true))
            } else {
                Toast.makeText(context, "无法读取这张图片，请换一张试试", Toast.LENGTH_SHORT).show()
            }
        }
    }
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(
            text = "大肥鱼图标库",
            color = colors.onSurface,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(3.dp))
        MiuixText(
            text = "内置表情包图标会立即切换应用内图标，并在离开应用后更新桌面入口；自定义图片用于应用内图标与引导。",
            color = colors.onSurfaceVariantSummary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        Spacer(Modifier.height(12.dp))
        val tiles: List<Pair<String, AppIconPack?>> =
            AppIconPack.entries.map { pack -> pack.title to (pack as AppIconPack?) } +
                listOf("自定义" to null)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tiles.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { (label, pack) ->
                        val selected = if (pack == null) selection.useCustom else (!selection.useCustom && selection.pack == pack)
                        MiuixIconTile(
                            modifier = Modifier.weight(1f),
                            label = label,
                            selected = selected,
                            selectionOverride = if (pack == null) {
                                if (selection.useCustom) selection else null
                            } else {
                                AppIconSelection(pack = pack, useCustom = false)
                            },
                            showAddPhoto = pack == null && !selection.useCustom,
                            large = expanded,
                            onClick = {
                                if (pack == null) picker.launch("image/*")
                                else onAppIconChange(AppIconSelection(pack = pack, useCustom = false))
                            },
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun MiuixIconTile(
    label: String,
    selected: Boolean,
    selectionOverride: AppIconSelection?,
    showAddPhoto: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    large: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val iconSize = if (large) 68.dp else 64.dp
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (selected) colors.primary.copy(alpha = 0.13f) else colors.surfaceContainer)
            .border(if (selected) 1.5.dp else 0.75.dp, if (selected) colors.primary else colors.dividerLine, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = if (large) 12.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showAddPhoto) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "选择自定义图标",
                    colorFilter = ColorFilter.tint(colors.primary),
                    modifier = Modifier.size(28.dp),
                )
            }
        } else {
            DafeiyuBrandIcon(
                size = iconSize,
                selectionOverride = selectionOverride,
                contentDescription = label,
            )
        }
        Spacer(Modifier.height(5.dp))
        MiuixText(
            text = label,
            color = if (selected) colors.primary else colors.onSurfaceVariantSummary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiuixSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    MiuixCard(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 5.dp),
        cornerRadius = 22.dp,
    ) {
        content()
    }
}

@Composable
private fun MiuixDivider() {
    Box(Modifier.fillMaxWidth().padding(start = 48.dp).height(1.dp).background(MiuixTheme.colorScheme.dividerLine))
}

@Composable
private fun MiuixSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                imageVector = icon,
                contentDescription = null,
                colorFilter = ColorFilter.tint(accent),
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            MiuixText(
                text = title,
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                MiuixText(
                    text = subtitle,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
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





private fun miuixIntervalLabel(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} 小时" else "$minutes 分钟"


@Composable
private fun MiuixSettingsStatus(
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier
            .width(78.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(color.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = androidx.compose.ui.text.TextStyle(
                color = color,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                letterSpacing = if (text.length <= 2) 2.sp else 0.sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.SemiBold,
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            maxLines = 1,
        )
    }
}
