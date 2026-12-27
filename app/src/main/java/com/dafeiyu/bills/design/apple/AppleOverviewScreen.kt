package com.dafeiyu.bills.design.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.model.AccountHealth
import com.dafeiyu.bills.model.AccountOverview
import com.dafeiyu.bills.model.AnnouncementEntry
import com.dafeiyu.bills.model.BalancePart
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.PlatformSummary
import com.dafeiyu.bills.model.QuotaTier
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.MainTab
import com.dafeiyu.bills.ui.displayTitle

@Composable
internal fun AppleOverviewScreen(
    data: DashboardData,
    expanded: Boolean,
    statusTop: Dp,
    bottomPadding: Dp,
    onOpenTab: (MainTab) -> Unit,
    onAddAccount: () -> Unit,
    quotaShowsRemaining: Boolean = true,
) {
    val palette = AppleTheme.palette
    val updateLabel = when {
        data.isLoading -> "正在同步"
        data.isDemo -> "演示数据"
        else -> data.lastUpdatedLabel
    }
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
            AppleScreenHeading(
                title = "总览",
                trailingText = updateLabel,
                trailingColor = when {
                    data.isDemo -> palette.orange
                    data.isLoading -> palette.blue
                    else -> palette.blue
                },
            )
        }
        if (data.isDemo) {
            item { AppleDemoNotice() }
        }
        if (data.syncMessages.isNotEmpty()) {
            item { AppleSyncMessagesCard(data.syncMessages) }
        }
        if (data.isLoading) {
            item { AppleLoadingCard() }
        } else if (expanded) {
            items(data.platformSummaries, key = { "wide-${it.platform.name}" }) { summary ->
                ApplePlatformSummaryCard(
                    summary = summary,
                    quotaShowsRemaining = quotaShowsRemaining,
                    expanded = true,
                )
            }
        } else {
            items(data.platformSummaries, key = { it.platform.name }) { summary ->
                ApplePlatformSummaryCard(summary = summary, quotaShowsRemaining = quotaShowsRemaining)
            }
        }
        item {
            AppleAnnouncementPreview(
                announcement = data.announcements.firstOrNull(),
                onClick = { onOpenTab(MainTab.NEWS) },
            )
        }
        item {
            if (expanded) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    ApplePrimaryButton(
                        text = "添加账号",
                        onClick = onAddAccount,
                        icon = Icons.Rounded.Add,
                        modifier = Modifier.width(320.dp),
                    )
                }
            } else {
                ApplePrimaryButton(
                    text = "添加账号",
                    onClick = onAddAccount,
                    icon = Icons.Rounded.Add,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AppleLoadingCard() {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        BasicText(text = "正在同步真实账号数据", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(5.dp))
        BasicText(
            text = "正在读取余额、额度与用量…",
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
        )
    }
}

@Composable
private fun ApplePlatformSummaryCard(
    summary: PlatformSummary,
    quotaShowsRemaining: Boolean,
    expanded: Boolean = false,
) {
    when (summary.platform) {
        Platform.OPENCODE -> AppleOpenCodeSummaryCard(summary, quotaShowsRemaining, expanded)
        Platform.DEEPSEEK -> AppleDeepSeekSummaryCard(summary, expanded)
    }
}

@Composable
private fun AppleOpenCodeSummaryCard(
    summary: PlatformSummary,
    quotaShowsRemaining: Boolean,
    expanded: Boolean = false,
) {
    val palette = AppleTheme.palette
    val accent = palette.teal
    val hasTiers = summary.accounts.any { it.quotaTiers.isNotEmpty() }
    val single = summary.accounts.singleOrNull()
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlatformGlyph(platform = summary.platform, accent = accent, size = 44)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = summary.title, style = AppleType.title3.copy(color = palette.label))
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = when {
                        single != null -> single.name + " · " + single.plan
                        summary.accounts.isNotEmpty() -> summary.accounts.size.toString() + " 个工作区 · 分开显示额度"
                        else -> "尚未连接工作区"
                    },
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppleBadge(
                text = if (hasTiers) "3 档额度" else "OpenCode",
                color = accent,
            )
        }

        if (summary.accounts.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            AppleEmptyInline(
                title = "还没有 OpenCode 账号",
                message = "添加后会显示 5 小时、本周和本月三档真实额度。",
            )
        } else {
            Spacer(Modifier.height(16.dp))
            if (summary.accounts.size > 1) {
                if (expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        summary.accounts.forEach { account ->
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AppleOpenCodeAccountBlock(
                                    account = account,
                                    accent = accent,
                                    quotaShowsRemaining = quotaShowsRemaining,
                                    showHeader = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        summary.accounts.forEach { account ->
                            AppleOpenCodeAccountBlock(
                                account = account,
                                accent = accent,
                                quotaShowsRemaining = quotaShowsRemaining,
                                showHeader = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            } else {
                AppleOpenCodeAccountBlock(
                    account = summary.accounts.first(),
                    accent = accent,
                    quotaShowsRemaining = quotaShowsRemaining,
                    showHeader = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(16.dp))
            AppleHairline()
            Spacer(Modifier.height(13.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppleStatCell(
                    label = if (summary.accountCount > 1) "可用余额合计" else "可用余额",
                    value = formatMoney(summary.balanceTotal, summary.currency),
                    modifier = Modifier.weight(1f),
                )
                AppleStatCell(
                    label = summary.secondaryLabel,
                    value = summary.secondaryValue,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            BasicText(
                text = summary.footnote,
                style = AppleType.caption.copy(color = palette.tertiaryLabel),
            )
        }
    }
}

@Composable
private fun AppleOpenCodeAccountBlock(
    account: AccountOverview,
    accent: Color,
    quotaShowsRemaining: Boolean,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Column(modifier = modifier) {
        if (showHeader) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    BasicText(
                        text = account.name,
                        style = AppleType.headline.copy(color = palette.label),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    BasicText(
                        text = account.plan + " · " + account.role,
                        style = AppleType.caption.copy(color = palette.secondaryLabel),
                    )
                }
                BasicText(
                    text = formatMoney(account.balance, account.currency),
                    style = AppleType.moneyM.copy(color = palette.label),
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        if (account.quotaTiers.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(palette.secondaryFill.copy(alpha = if (palette.isDark) 0.72f else 0.64f))
                    .padding(horizontal = 14.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                account.quotaTiers.forEach { tier ->
                    AppleQuotaTierRow(tier = tier, accent = accent, showRemaining = quotaShowsRemaining)
                }
            }
        } else {
            BasicText(
                text = account.quotaCaption,
                style = AppleType.footnote.copy(color = palette.secondaryLabel),
            )
            Spacer(Modifier.height(8.dp))
            AppleMeter(progress = account.usageFraction, color = accent)
        }
    }
}

@Composable
private fun AppleQuotaTierRow(
    tier: QuotaTier,
    accent: Color,
    showRemaining: Boolean,
) {
    val palette = AppleTheme.palette
    val targetColor = when {
        tier.usedPercent >= 95 -> palette.red
        tier.usedPercent >= 80 -> palette.orange
        tier.usedPercent >= 60 -> Color(0xFFE0A100)
        else -> accent
    }
    val tierColor by animateColorAsState(targetValue = targetColor, label = "apple-quota-color")
    val progress = if (showRemaining) 1f - tier.usedFraction else tier.usedFraction
    val primaryText = if (showRemaining) "剩余 ${tier.remainingPercent}%" else "已用 ${tier.usedPercent}%"
    val secondaryText = if (showRemaining) "已用 ${tier.usedPercent}%" else "剩余 ${tier.remainingPercent}%"
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = tier.period.displayTitle(),
                style = AppleType.subheadline.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
            )
            BasicText(
                text = primaryText,
                style = AppleType.subheadline.copy(color = tierColor, fontWeight = FontWeight.Bold),
            )
        }
        Spacer(Modifier.height(8.dp))
        AppleMeter(
            progress = progress,
            color = tierColor,
            trackColor = palette.tertiaryFill,
            height = 8.dp,
        )
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = secondaryText,
                style = AppleType.caption.copy(color = palette.secondaryLabel),
            )
            BasicText(
                text = tier.resetCaption,
                style = AppleType.caption.copy(color = palette.tertiaryLabel),
            )
        }
    }
}

@Composable
private fun AppleDeepSeekSummaryCard(
    summary: PlatformSummary,
    expanded: Boolean = false,
) {
    val palette = AppleTheme.palette
    val accent = palette.blue
    val single = summary.accounts.singleOrNull()
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(28.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PlatformGlyph(platform = summary.platform, accent = accent, size = 44)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(text = summary.title, style = AppleType.title3.copy(color = palette.label))
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = when {
                        single != null -> single.name + " · 按量付费"
                        summary.accounts.isNotEmpty() -> summary.accounts.size.toString() + " 个账号 · 按量扣费"
                        else -> "尚未连接账号"
                    },
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            AppleBadge(text = "按量计费", color = accent)
        }

        if (summary.accounts.isEmpty()) {
            Spacer(Modifier.height(16.dp))
            AppleEmptyInline(
                title = "还没有 DeepSeek 账号",
                message = "添加后会显示可用余额、充值余额、赠金余额和累计消费。",
            )
        } else {
            Spacer(Modifier.height(16.dp))
            BasicText(
                text = if (summary.accountCount > 1) "可用余额合计" else "可用余额",
                style = AppleType.footnote.copy(color = palette.secondaryLabel),
            )
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = formatMoney(summary.balanceTotal, summary.currency),
                style = AppleType.moneyXL.copy(color = palette.label),
            )

            if (single != null && single.balanceParts.isNotEmpty()) {
                Spacer(Modifier.height(13.dp))
                AppleBalancePartsRow(parts = single.balanceParts)
            } else if (summary.accounts.size > 1) {
                Spacer(Modifier.height(15.dp))
                if (expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        summary.accounts.forEach { account ->
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                AppleDeepSeekAccountBlock(
                                    account = account,
                                    accent = accent,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        summary.accounts.forEach { account ->
                            AppleDeepSeekAccountBlock(
                                account = account,
                                accent = accent,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(15.dp))
            AppleHairline()
            Spacer(Modifier.height(13.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AppleStatCell(
                    label = summary.secondaryLabel,
                    value = summary.secondaryValue,
                    modifier = Modifier.weight(1f),
                )
                AppleStatCell(
                    label = "已连接账号",
                    value = summary.accountCount.toString() + " 个",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            BasicText(
                text = summary.footnote,
                style = AppleType.caption.copy(color = palette.tertiaryLabel),
            )
        }
    }
}

@Composable
private fun AppleDeepSeekAccountBlock(
    account: AccountOverview,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(palette.secondaryFill.copy(alpha = if (palette.isDark) 0.72f else 0.64f))
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = account.name,
                    style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = account.resetCaption,
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                )
            }
            BasicText(
                text = formatMoney(account.balance, account.currency),
                style = AppleType.moneyM.copy(color = palette.label),
            )
        }
        if (account.balanceParts.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            AppleBalancePartsRow(parts = account.balanceParts)
        }
        Spacer(Modifier.height(11.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            BasicText(
                text = account.quotaCaption,
                style = AppleType.caption.copy(color = palette.secondaryLabel),
            )
            BasicText(
                text = "${(account.usageFraction.coerceIn(0f, 1f) * 100f).toInt()}%",
                style = AppleType.caption.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
            )
        }
        Spacer(Modifier.height(6.dp))
        AppleMeter(progress = account.usageFraction, color = accent)
    }
}

@Composable
private fun AppleBalancePartsRow(parts: List<BalancePart>) {
    val palette = AppleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        parts.take(2).forEach { part ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.secondaryFill.copy(alpha = if (palette.isDark) 0.72f else 0.72f))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
                BasicText(
                    text = part.label,
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                )
                Spacer(Modifier.height(4.dp))
                BasicText(
                    text = formatMoney(part.amount, part.currency),
                    style = AppleType.moneyM.copy(color = palette.label, fontSize = 18.sp),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun AppleStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Column(modifier = modifier) {
        BasicText(
            text = label,
            style = AppleType.caption.copy(color = palette.secondaryLabel),
        )
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = value,
            style = AppleType.moneyM.copy(color = palette.label),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AppleEmptyInline(
    title: String,
    message: String,
) {
    val palette = AppleTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(palette.secondaryFill.copy(alpha = 0.62f))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        BasicText(
            text = title,
            style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(3.dp))
        BasicText(
            text = message,
            style = AppleType.caption.copy(color = palette.secondaryLabel),
        )
    }
}

@Composable
private fun AppleAnnouncementPreview(
    announcement: AnnouncementEntry?,
    onClick: () -> Unit,
) {
    if (announcement == null) return
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        padding = PaddingValues(17.dp),
        shape = RoundedCornerShape(24.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppleBadge(
                text = if (announcement.platform == Platform.DEEPSEEK) "DeepSeek" else "OpenCode",
                color = platformAccent(announcement.platform, palette),
            )
            Spacer(Modifier.weight(1f))
            BasicText(text = announcement.dateLabel, style = AppleType.caption.copy(color = palette.tertiaryLabel))
        }
        Spacer(Modifier.height(10.dp))
        BasicText(
            text = announcement.title,
            style = AppleType.headline.copy(color = palette.label),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = announcement.summary,
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = "查看公告", style = AppleType.subheadline.copy(color = palette.blue))
            Spacer(Modifier.width(2.dp))
            Image(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                colorFilter = ColorFilter.tint(palette.blue),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun AppleSyncMessagesCard(messages: List<String>) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(15.dp),
        shape = RoundedCornerShape(22.dp),
        color = palette.red.copy(alpha = if (palette.isDark) 0.18f else 0.08f),
    ) {
        BasicText(
            text = "部分账号同步失败",
            style = AppleType.callout.copy(color = palette.red, fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.height(5.dp))
        messages.forEach { message ->
            BasicText(
                text = "• $message",
                style = AppleType.caption.copy(color = palette.secondaryLabel),
            )
        }
    }
}
