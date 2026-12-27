package com.dafeiyu.bills.design.apple

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.BuildConfig
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.AppIconPack
import com.dafeiyu.bills.ui.AppIconSelection
import com.dafeiyu.bills.ui.CustomIconStore
import com.dafeiyu.bills.ui.DafeiyuBrandIcon
import com.dafeiyu.bills.ui.LocalAppIconSelection

@Composable
internal fun AppleMeScreen(
    data: DashboardData,
    expanded: Boolean,
    statusTop: Dp,
    bottomPadding: Dp,
    appearanceMode: AppearanceMode,
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onManageAccounts: () -> Unit = {},
    onBackupRestore: () -> Unit = {},
    onOpenConsoleTools: () -> Unit = {},
    notificationSettings: NotificationSettings = NotificationSettings(),
    onOpenNotificationSettings: () -> Unit = {},
    onOpenUpdate: () -> Unit = {},
    appLockEnabled: Boolean = false,
    onToggleAppLock: () -> Unit = {},
    quotaShowsRemaining: Boolean = true,
    onQuotaShowsRemainingChange: (Boolean) -> Unit = {},
    onOpenGuide: () -> Unit = {},
    onAppIconChange: (AppIconSelection) -> Unit = {},
) {
    val palette = AppleTheme.palette
    val openCodeCount = data.summary(Platform.OPENCODE).accountCount
    val deepSeekCount = data.summary(Platform.DEEPSEEK).accountCount
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (expanded) WideContentPadding else 18.dp,
            end = if (expanded) WideContentPadding else 18.dp,
            top = statusTop + 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(WideGridGap),
    ) {
        item {
            AppleScreenHeading(title = "我的")
        }
        if (expanded) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(WideGridGap)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        AppleBrandCard(
                            data = data,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        AppleAppearanceCard(
                            appearanceMode = appearanceMode,
                            onThemePackChange = onThemePackChange,
                            onAppearanceModeChange = onAppearanceModeChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                        AppleQuotaDisplayCard(
                            quotaShowsRemaining = quotaShowsRemaining,
                            onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        AppleIconLibraryCard(
                            onAppIconChange = onAppIconChange,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            expanded = true,
                        )
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(WideGridGap),
                        ) {
                            AppleAccountsDataGroup(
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
                            AppleSyncUpdateGroup(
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
            item { AppleBrandCard(data = data) }
            item {
                AppleAppearanceCard(
                    appearanceMode = appearanceMode,
                    onThemePackChange = onThemePackChange,
                    onAppearanceModeChange = onAppearanceModeChange,
                )
            }
            item { AppleIconLibraryCard(onAppIconChange = onAppIconChange) }
            item {
                AppleQuotaDisplayCard(
                    quotaShowsRemaining = quotaShowsRemaining,
                    onQuotaShowsRemainingChange = onQuotaShowsRemainingChange,
                )
            }
            item {
                AppleAccountsDataGroup(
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
                AppleSyncUpdateGroup(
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
private fun AppleAppearanceCard(
    appearanceMode: AppearanceMode,
    onThemePackChange: (ThemePack) -> Unit,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        BasicText(text = "外观风格", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(12.dp))
        AppleSegmentedControl(
            options = listOf("iOS 风格", "Miuix 风格"),
            selectedIndex = ThemePack.APPLE.ordinal,
            onSelected = { onThemePackChange(ThemePack.entries[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        AppleSegmentedControl(
            options = AppearanceMode.entries.map { it.label },
            selectedIndex = appearanceMode.ordinal,
            onSelected = { onAppearanceModeChange(AppearanceMode.entries[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppleQuotaDisplayCard(
    quotaShowsRemaining: Boolean,
    onQuotaShowsRemainingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        BasicText(text = "额度显示", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(12.dp))
        AppleSegmentedControl(
            options = listOf("进度条显示剩余", "进度条显示已用"),
            selectedIndex = if (quotaShowsRemaining) 0 else 1,
            onSelected = { onQuotaShowsRemainingChange(it == 0) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        BasicText(
            text = "进度条颜色随剩余额度由青变橙、红。",
            style = AppleType.caption.copy(color = palette.secondaryLabel),
        )
    }
}

@Composable
private fun AppleAccountsDataGroup(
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
    val palette = AppleTheme.palette
    AppleSettingsGroup(modifier = modifier) {
        BasicText(
            text = "账户与数据",
            style = AppleType.headline.copy(color = palette.label),
            modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
        )
        AppleHairline()
        AppleProfileRow(
            icon = Icons.Rounded.AccountBalanceWallet,
            title = "已添加账号",
            subtitle = "OpenCode $openCodeCount 个 · DeepSeek $deepSeekCount 个",
            iconColor = palette.blue,
            onClick = onManageAccounts,
            trailing = { AppleSettingsStatus(text = "管理", color = palette.blue) },
        )
        AppleHairline(Modifier.padding(start = 50.dp))
        AppleProfileRow(
            icon = Icons.Rounded.Tune,
            title = "控制台操作",
            subtitle = "自动充值 · 支付 · 项目 · 发票 · 退款 · API Key",
            iconColor = palette.teal,
            onClick = onOpenConsoleTools,
            trailing = { AppleSettingsStatus(text = "进入", color = palette.teal) },
        )
        AppleHairline(Modifier.padding(start = 50.dp))
        AppleProfileRow(
            icon = Icons.Rounded.Backup,
            title = "加密备份与恢复",
            subtitle = "独立密码本地加密 · 可逐项恢复",
            iconColor = palette.purple,
            onClick = onBackupRestore,
            trailing = { AppleSettingsStatus(text = "管理", color = palette.purple) },
        )
        AppleHairline(Modifier.padding(start = 50.dp))
        AppleProfileRow(
            icon = Icons.Rounded.Fingerprint,
            title = "应用锁",
            subtitle = if (appLockEnabled) {
                "每次离开 App 后回来需用系统身份验证解锁"
            } else {
                "使用系统指纹、面容或锁屏密码验证"
            },
            iconColor = palette.green,
            onClick = onToggleAppLock,
            trailing = {
                AppleSettingsStatus(
                    text = if (appLockEnabled) "已开启" else "未开启",
                    color = if (appLockEnabled) palette.green else palette.secondaryLabel,
                )
            },
        )
        AppleHairline(Modifier.padding(start = 50.dp))
        AppleProfileRow(
            icon = Icons.Rounded.Notifications,
            title = "通知与后台检查",
            subtitle = if (notificationSettings.backgroundEnabled) {
                "后台检查已开启 · 每 ${appleIntervalLabel(notificationSettings.intervalMinutes)}"
            } else {
                "低余额、低额度、登录失效等提醒"
            },
            iconColor = palette.orange,
            onClick = onOpenNotificationSettings,
            trailing = {
                AppleSettingsStatus(
                    text = if (notificationSettings.backgroundEnabled) "已开启" else "设置",
                    color = if (notificationSettings.backgroundEnabled) palette.green else palette.orange,
                )
            },
        )
    }
}

@Composable
private fun AppleSyncUpdateGroup(
    notificationSettings: NotificationSettings,
    onOpenNotificationSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    AppleSettingsGroup(modifier = modifier) {
        BasicText(
            text = "同步与更新",
            style = AppleType.headline.copy(color = palette.label),
            modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
        )
        AppleHairline()
        AppleProfileRow(
            icon = Icons.Rounded.DarkMode,
            title = "后台刷新",
            subtitle = if (notificationSettings.backgroundEnabled) {
                "已开启 · 每 ${appleIntervalLabel(notificationSettings.intervalMinutes)} 检查一次"
            } else {
                "未开启 · 点击前往通知与后台检查设置"
            },
            iconColor = palette.teal,
            onClick = onOpenNotificationSettings,
            trailing = {
                AppleSettingsStatus(
                    text = if (notificationSettings.backgroundEnabled) "已开启" else "未开启",
                    color = if (notificationSettings.backgroundEnabled) palette.green else palette.secondaryLabel,
                )
            },
        )
        AppleHairline(Modifier.padding(start = 50.dp))
        AppleProfileRow(
            icon = Icons.Rounded.SystemUpdate,
            title = "GitHub 应用内更新",
            subtitle = "当前版本 v${BuildConfig.VERSION_NAME}",
            iconColor = palette.blue,
            onClick = onOpenUpdate,
            trailing = { AppleSettingsStatus(text = "检查更新", color = palette.blue) },
        )
        AppleHairline(Modifier.padding(start = 50.dp))
        AppleProfileRow(
            icon = Icons.Rounded.Explore,
            title = "使用引导",
            subtitle = "重新查看页面、外观与图标说明",
            iconColor = palette.teal,
            onClick = onOpenGuide,
            trailing = { AppleSettingsStatus(text = "查看", color = palette.teal) },
        )
    }
}

@Composable
private fun AppleBrandCard(
    data: DashboardData,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DafeiyuBrandIcon(size = 54.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = "大肥鱼账单", style = AppleType.title2.copy(color = palette.label))
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = if (data.isDemo) {
                        "界面预览版本 · 演示数据"
                    } else {
                        "已连接 ${data.platformSummaries.sumOf { it.accountCount }} 个账号"
                    },
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                )
            }
            AppleBadge(text = "v${BuildConfig.VERSION_NAME}", color = palette.blue)
        }
        Spacer(Modifier.height(16.dp))
        AppleHairline()
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            data.platformSummaries.forEach { summary ->
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(text = summary.title, style = AppleType.caption.copy(color = palette.secondaryLabel))
                    Spacer(Modifier.height(3.dp))
                    BasicText(
                        text = formatMoney(summary.balanceTotal, summary.currency),
                        style = AppleType.moneyM.copy(color = palette.label),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleIconLibraryCard(
    onAppIconChange: (AppIconSelection) -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean = false,
) {
    val palette = AppleTheme.palette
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
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        BasicText(
            text = "大肥鱼图标库",
            style = AppleType.headline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(3.dp))
        BasicText(
            text = "选择内置表情包图标会立即切换应用内图标，并在离开应用后更新桌面入口；自定义图片用于应用内图标与引导。",
            style = AppleType.caption.copy(color = palette.secondaryLabel, lineHeight = 17.sp),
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
                        AppleIconTile(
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
private fun AppleIconTile(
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
            .padding(horizontal = 4.dp, vertical = if (large) 12.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (showAddPhoto) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.blue.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = Icons.Rounded.AddPhotoAlternate,
                    contentDescription = "选择自定义图标",
                    colorFilter = ColorFilter.tint(palette.blue),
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
private fun AppleSettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = AppleTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(palette.card)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        content = content,
    )
}


private fun appleIntervalLabel(minutes: Int): String =
    if (minutes >= 60 && minutes % 60 == 0) "${minutes / 60} 小时" else "$minutes 分钟"


@Composable
private fun AppleSettingsStatus(
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier
            .width(78.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text = text,
            style = AppleType.caption.copy(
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
