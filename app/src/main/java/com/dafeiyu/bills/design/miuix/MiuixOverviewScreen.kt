package com.dafeiyu.bills.design.miuix

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.model.AccountHealth
import com.dafeiyu.bills.model.AccountOverview
import com.dafeiyu.bills.model.BalancePart
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.PlatformSummary
import com.dafeiyu.bills.model.QuotaTier
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.ProviderLogo
import com.dafeiyu.bills.ui.displayTitle
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixOverviewScreen(
    data: DashboardData,
    expanded: Boolean = false,
    scrollBehavior: ScrollBehavior,
    onAddAccount: () -> Unit,
    quotaShowsRemaining: Boolean = true,
) {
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
        if (data.isDemo) {
            item { MiuixDemoNotice() }
        }
        if (data.syncMessages.isNotEmpty()) {
            item { MiuixSyncMessagesCard(data.syncMessages) }
        }
        if (data.isLoading) {
            item { MiuixLoadingCard() }
        } else if (expanded) {
            items(data.platformSummaries, key = { "wide-${it.platform.name}" }) { summary ->
                MiuixPlatformCard(
                    summary = summary,
                    quotaShowsRemaining = quotaShowsRemaining,
                    expanded = true,
                )
            }
        } else {
            items(data.platformSummaries, key = { it.platform.name }) { summary ->
                MiuixPlatformCard(summary = summary, quotaShowsRemaining = quotaShowsRemaining)
            }
        }
        if (expanded && data.announcements.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    Column(modifier = Modifier.weight(1.9f)) {
                        SmallTitle(text = "最新公告")
                        MiuixAnnouncementPreview(data)
                    }
                    Column(
                        modifier = Modifier.weight(0.85f).fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        SmallTitle(text = "快捷操作")
                        MiuixAddAccountButton(onClick = onAddAccount)
                    }
                }
            }
        } else {
            item { MiuixAddAccountButton(onClick = onAddAccount) }
            if (data.announcements.isNotEmpty()) {
                item { SmallTitle(text = "最新公告") }
                item { MiuixAnnouncementPreview(data) }
            }
        }
    }
}

@Composable
private fun MiuixAddAccountButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    MiuixButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.buttonColorsPrimary(),
    ) {
        Image(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            colorFilter = ColorFilter.tint(colors.onPrimary),
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(7.dp))
        MiuixText(
            text = "添加账号",
            color = colors.onPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun MiuixLoadingCard() {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(
            text = "正在同步真实账号数据",
            color = colors.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(5.dp))
        MiuixText(
            text = "正在读取余额、额度与用量…",
            color = colors.onSurfaceVariantSummary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun MiuixDemoNotice() {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        cornerRadius = 18.dp,
        colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = colors.tertiaryContainer),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.onTertiaryContainer.copy(alpha = 0.12f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                MiuixText(
                    text = "预览",
                    color = colors.onTertiaryContainer,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(10.dp))
            MiuixText(
                text = "当前为界面演示数据，登录真实账号后自动替换",
                color = colors.onTertiaryContainer,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
    }
}

@Composable
private fun MiuixPlatformCard(
    summary: PlatformSummary,
    quotaShowsRemaining: Boolean,
    expanded: Boolean = false,
) {
    when (summary.platform) {
        Platform.OPENCODE -> MiuixOpenCodeCard(summary, quotaShowsRemaining, expanded)
        Platform.DEEPSEEK -> MiuixDeepSeekCard(summary, expanded)
    }
}

@Composable
private fun MiuixOpenCodeCard(
    summary: PlatformSummary,
    quotaShowsRemaining: Boolean,
    expanded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val accent = miuixPlatformAccent(Platform.OPENCODE, colors.primary)
    val hasTiers = summary.accounts.any { it.quotaTiers.isNotEmpty() }
    val single = summary.accounts.singleOrNull()
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(platform = Platform.OPENCODE, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = summary.title,
                    color = colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                MiuixText(
                    text = when {
                        single != null -> single.name + " · " + single.plan
                        summary.accounts.isNotEmpty() -> summary.accounts.size.toString() + " 个工作区 · 分开显示额度"
                        else -> "尚未连接工作区"
                    },
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MiuixPill(text = if (hasTiers) "3 档额度" else "OpenCode", color = accent)
        }

        if (summary.accounts.isEmpty()) {
            Spacer(Modifier.height(15.dp))
            MiuixInlineEmpty(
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
                                MiuixOpenCodeAccountBlock(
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
                            MiuixOpenCodeAccountBlock(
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
                MiuixOpenCodeAccountBlock(
                    account = summary.accounts.first(),
                    accent = accent,
                    quotaShowsRemaining = quotaShowsRemaining,
                    showHeader = false,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            Spacer(Modifier.height(13.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiuixStatCell(
                    label = if (summary.accountCount > 1) "可用余额合计" else "可用余额",
                    value = formatMoney(summary.balanceTotal, summary.currency),
                    modifier = Modifier.weight(1f),
                )
                MiuixStatCell(
                    label = summary.secondaryLabel,
                    value = summary.secondaryValue,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            MiuixText(text = summary.footnote, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MiuixOpenCodeAccountBlock(
    account: AccountOverview,
    accent: Color,
    quotaShowsRemaining: Boolean,
    showHeader: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier) {
        if (showHeader) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    MiuixText(
                        text = account.name,
                        color = colors.onSurface,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    MiuixText(
                        text = account.plan + " · " + account.role,
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                }
                MiuixText(
                    text = formatMoney(account.balance, account.currency),
                    color = colors.onSurface,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(Modifier.height(12.dp))
        }
        if (account.quotaTiers.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.secondaryContainer.copy(alpha = if (colors.background == Color.Black) 0.58f else 0.72f))
                    .padding(horizontal = 14.dp, vertical = 15.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                account.quotaTiers.forEach { tier ->
                    MiuixQuotaTierRow(tier = tier, accent = accent, showRemaining = quotaShowsRemaining)
                }
            }
        } else {
            MiuixText(
                text = account.quotaCaption,
                color = colors.onSurfaceVariantSummary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(8.dp))
            MiuixMeter(progress = account.usageFraction, color = accent)
        }
    }
}

@Composable
private fun MiuixQuotaTierRow(
    tier: QuotaTier,
    accent: Color,
    showRemaining: Boolean,
) {
    val colors = MiuixTheme.colorScheme
    val targetColor = when {
        tier.usedPercent >= 95 -> colors.error
        tier.usedPercent >= 80 -> Color(0xFFE9860B)
        tier.usedPercent >= 60 -> Color(0xFFE0A100)
        else -> accent
    }
    val tierColor by animateColorAsState(targetValue = targetColor, label = "miuix-quota-color")
    val progress = if (showRemaining) 1f - tier.usedFraction else tier.usedFraction
    val primaryText = if (showRemaining) "剩余 ${tier.remainingPercent}%" else "已用 ${tier.usedPercent}%"
    val secondaryText = if (showRemaining) "已用 ${tier.usedPercent}%" else "剩余 ${tier.remainingPercent}%"
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiuixText(
                text = tier.period.displayTitle(),
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            MiuixText(
                text = primaryText,
                color = tierColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(8.dp))
        MiuixMeter(progress = progress, color = tierColor, height = 8.dp)
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiuixText(
                text = secondaryText,
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
            MiuixText(
                text = tier.resetCaption,
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
        }
    }
}

@Composable
private fun MiuixDeepSeekCard(
    summary: PlatformSummary,
    expanded: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val accent = colors.primary
    val single = summary.accounts.singleOrNull()
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProviderLogo(platform = Platform.DEEPSEEK, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = summary.title,
                    color = colors.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(2.dp))
                MiuixText(
                    text = when {
                        single != null -> single.name + " · 按量付费"
                        summary.accounts.isNotEmpty() -> summary.accounts.size.toString() + " 个账号 · 按量扣费"
                        else -> "尚未连接账号"
                    },
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            MiuixPill(text = "按量计费", color = accent)
        }

        if (summary.accounts.isEmpty()) {
            Spacer(Modifier.height(15.dp))
            MiuixInlineEmpty(
                title = "还没有 DeepSeek 账号",
                message = "添加后会显示可用余额、充值余额、赠金余额和累计消费。",
            )
        } else {
            Spacer(Modifier.height(15.dp))
            MiuixText(
                text = if (summary.accountCount > 1) "可用余额合计" else "可用余额",
                color = colors.onSurfaceVariantSummary,
                fontSize = 13.sp,
            )
            Spacer(Modifier.height(3.dp))
            MiuixText(
                text = formatMoney(summary.balanceTotal, summary.currency),
                color = colors.onSurface,
                fontSize = 36.sp,
                lineHeight = 41.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.7).sp,
            )

            if (single != null && single.balanceParts.isNotEmpty()) {
                Spacer(Modifier.height(13.dp))
                MiuixBalancePartsRow(parts = single.balanceParts)
            } else if (summary.accounts.size > 1) {
                Spacer(Modifier.height(15.dp))
                if (expanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    ) {
                        summary.accounts.forEach { account ->
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                MiuixDeepSeekAccountBlock(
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
                            MiuixDeepSeekAccountBlock(
                                account = account,
                                accent = accent,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(15.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            Spacer(Modifier.height(13.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MiuixStatCell(
                    label = summary.secondaryLabel,
                    value = summary.secondaryValue,
                    modifier = Modifier.weight(1f),
                )
                MiuixStatCell(
                    label = "已连接账号",
                    value = summary.accountCount.toString() + " 个",
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            MiuixText(text = summary.footnote, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun MiuixDeepSeekAccountBlock(
    account: AccountOverview,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.secondaryContainer.copy(alpha = 0.72f))
            .padding(horizontal = 14.dp, vertical = 13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = account.name,
                    color = colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                MiuixText(
                    text = account.resetCaption,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                )
            }
            MiuixText(
                text = formatMoney(account.balance, account.currency),
                color = colors.onSurface,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
        }
        if (account.balanceParts.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            MiuixBalancePartsRow(parts = account.balanceParts)
        }
        Spacer(Modifier.height(11.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            MiuixText(
                text = account.quotaCaption,
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
            MiuixText(
                text = "${(account.usageFraction.coerceIn(0f, 1f) * 100f).toInt()}%",
                color = colors.onSurface,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(6.dp))
        MiuixMeter(progress = account.usageFraction, color = accent)
    }
}

@Composable
private fun MiuixBalancePartsRow(parts: List<BalancePart>) {
    val colors = MiuixTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        parts.take(2).forEach { part ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.secondaryContainer.copy(alpha = 0.72f))
                    .padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
                MiuixText(text = part.label, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
                Spacer(Modifier.height(4.dp))
                MiuixText(
                    text = formatMoney(part.amount, part.currency),
                    color = colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun MiuixStatCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier) {
        MiuixText(text = label, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        MiuixText(
            text = value,
            color = colors.onSurface,
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun MiuixPill(
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.13f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
    ) {
        MiuixText(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun MiuixInlineEmpty(
    title: String,
    message: String,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.secondaryContainer.copy(alpha = 0.68f))
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        MiuixText(text = title, color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(3.dp))
        MiuixText(text = message, color = colors.onSurfaceVariantSummary, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@Composable
private fun MiuixAnnouncementPreview(data: DashboardData) {
    val colors = MiuixTheme.colorScheme
    val entry = data.announcements.firstOrNull() ?: return
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 22.dp,
        onClick = {},
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = if (entry.platform == Platform.DEEPSEEK) "DeepSeek" else "OpenCode",
                color = colors.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.weight(1f))
            MiuixText(
                text = entry.dateLabel,
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(8.dp))
        MiuixText(
            text = entry.title,
            color = colors.onSurface,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(5.dp))
        MiuixText(
            text = entry.summary,
            color = colors.onSurfaceVariantSummary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(text = "查看全部公告", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Image(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.primary),
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
internal fun MiuixMeter(
    progress: Float,
    color: Color,
    height: androidx.compose.ui.unit.Dp = 8.dp,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(colors.secondaryContainer),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.82f), color))),
        )
    }
}

internal fun miuixPlatformAccent(platform: Platform, primary: Color): Color = when (platform) {
    Platform.OPENCODE -> Color(0xFF0C9C91)
    Platform.DEEPSEEK -> primary
}



@Composable
private fun MiuixSyncMessagesCard(messages: List<String>) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        cornerRadius = 18.dp,
        colors = top.yukonga.miuix.kmp.basic.CardDefaults.defaultColors(color = colors.errorContainer),
    ) {
        MiuixText(
            text = "部分账号同步失败",
            color = colors.error,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(5.dp))
        messages.forEach { message ->
            MiuixText(
                text = "• $message",
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}
