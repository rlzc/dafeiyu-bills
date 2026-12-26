package com.dafeiyu.bills.design.miuix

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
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
import com.dafeiyu.bills.design.ThemePack
import com.dafeiyu.bills.model.AnnouncementEntry
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.ArticleReaderActivity
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixNewsScreen(
    data: DashboardData,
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
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MiuixSegmentedControl(
                options = listOf("全部", "DeepSeek", "OpenCode"),
                selectedIndex = filter,
                onSelected = { filter = it },
            )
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
        } else {
            items(entries, key = { it.id }) { entry -> MiuixAnnouncementCard(entry) }
        }
    }
}

@Composable
private fun MiuixAnnouncementCard(entry: AnnouncementEntry) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(entry.platform, colors.primary)
    val hasUrl = !entry.url.isNullOrBlank()
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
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
    scrollBehavior: ScrollBehavior,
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
    val colors = MiuixTheme.colorScheme
    val openCodeCount = data.summary(Platform.OPENCODE).accountCount
    val deepSeekCount = data.summary(Platform.DEEPSEEK).accountCount
    LazyColumn(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(18.dp),
                cornerRadius = 24.dp,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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
        item { SmallTitle(text = "外观风格") }
        item {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 22.dp,
            ) {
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
        item { SmallTitle(text = "额度显示") }
        item {
            MiuixCard(
                modifier = Modifier.fillMaxWidth(),
                insideMargin = PaddingValues(16.dp),
                cornerRadius = 22.dp,
            ) {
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
        item { SmallTitle(text = "账户与数据") }
        item {
            MiuixSettingsGroup {
                MiuixSettingRow(
                    icon = Icons.Rounded.AccountBalanceWallet,
                    title = "已添加账号",
                    subtitle = "OpenCode " + openCodeCount + " 个 · DeepSeek " + deepSeekCount + " 个",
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
        item { SmallTitle(text = "同步与更新") }
        item {
            MiuixSettingsGroup {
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
            }
        }
    }
}

@Composable
private fun MiuixSettingsGroup(content: @Composable ColumnScope.() -> Unit) {
    // 与页面顶部「外观风格」「额度显示」保持同一套 Miuix Card 容器，避免上下区域一个有卡片底、一个直接落在页面底色上。
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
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
