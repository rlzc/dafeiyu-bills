package com.dafeiyu.bills.design.apple

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.DarkMode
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.BuildConfig
import com.dafeiyu.bills.background.NotificationSettings
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.formatMoney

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
) {
    val palette = AppleTheme.palette
    val openCodeCount = data.summary(Platform.OPENCODE).accountCount
    val deepSeekCount = data.summary(Platform.DEEPSEEK).accountCount
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = if (expanded) 28.dp else 18.dp,
            end = if (expanded) 28.dp else 18.dp,
            top = statusTop + 12.dp,
            bottom = bottomPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            AppleScreenHeading(title = "我的")
        }
        item { AppleBrandCard(data = data) }
        item { AppleSectionHeader(title = "外观风格") }
        item {
            AppleCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(16.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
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
        item { AppleSectionHeader(title = "额度显示") }
        item {
            AppleCard(
                modifier = Modifier.fillMaxWidth(),
                padding = PaddingValues(16.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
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
        item { AppleSectionHeader(title = "账户与数据") }
        item {
            AppleSettingsGroup {
                AppleProfileRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "已添加账号",
                    subtitle = "OpenCode " + openCodeCount + " 个 · DeepSeek " + deepSeekCount + " 个",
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
        item { AppleSectionHeader(title = "同步与更新") }
        item {
            AppleSettingsGroup {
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
            }
        }
    }
}

@Composable
private fun AppleBrandCard(data: DashboardData) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
private fun AppleSettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    val palette = AppleTheme.palette
    Column(
        modifier = Modifier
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
