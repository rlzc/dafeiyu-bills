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
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dafeiyu.bills.design.WideContentPadding
import com.dafeiyu.bills.design.WideGridGap
import com.dafeiyu.bills.model.BillEntry
import com.dafeiyu.bills.model.BillKind
import com.dafeiyu.bills.model.DashboardData
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.formatMoney

@Composable
internal fun AppleBillsScreen(
    data: DashboardData,
    expanded: Boolean,
    statusTop: Dp,
    bottomPadding: Dp,
) {
    val palette = AppleTheme.palette
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val bills = when (filter) {
        1 -> data.bills.filter { it.platform == Platform.OPENCODE }
        2 -> data.bills.filter { it.platform == Platform.DEEPSEEK }
        else -> data.bills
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
            AppleScreenHeading(title = "账单")
        }
        if (expanded) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        AppleSegmentedControl(
                            options = listOf("全部", "OpenCode", "DeepSeek"),
                            selectedIndex = filter,
                            onSelected = { filter = it },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    AppleBalanceStrip(data = data, modifier = Modifier.weight(1f))
                }
            }
        } else {
            item {
                AppleSegmentedControl(
                    options = listOf("全部", "OpenCode", "DeepSeek"),
                    selectedIndex = filter,
                    onSelected = { filter = it },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item { AppleBalanceStrip(data = data) }
        }
        if (bills.isEmpty()) {
            item {
                AppleCard(
                    modifier = Modifier.fillMaxWidth(),
                    padding = PaddingValues(18.dp),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    BasicText(
                        text = if (data.bills.isEmpty()) "暂无账单记录" else "当前筛选下暂无记录",
                        style = AppleType.headline.copy(color = palette.label),
                    )
                }
            }
        } else if (expanded) {
            items(
                items = bills.chunked(2),
                key = { row -> row.joinToString("|") { it.id } },
            ) { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(WideGridGap),
                ) {
                    row.forEach { bill ->
                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            AppleBillRow(bill = bill, modifier = Modifier.fillMaxSize())
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(bills, key = { it.id }) { bill -> AppleBillRow(bill = bill) }
        }
    }
}

@Composable
private fun AppleBalanceStrip(
    data: DashboardData,
    modifier: Modifier = Modifier,
) {
    if (data.platformSummaries.size < 2) return
    val palette = AppleTheme.palette
    val first = data.platformSummaries[0]
    val second = data.platformSummaries[1]
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AppleMiniBalanceCard(
            title = first.title,
            amount = formatMoney(first.balanceTotal, first.currency),
            accent = platformAccent(first.platform, palette),
            modifier = Modifier.weight(1f),
        )
        AppleMiniBalanceCard(
            title = second.title,
            amount = formatMoney(second.balanceTotal, second.currency),
            accent = platformAccent(second.platform, palette),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun AppleMiniBalanceCard(
    title: String,
    amount: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(palette.card)
            .padding(15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(6.dp))
            BasicText(
                text = title,
                style = AppleType.caption.copy(color = palette.secondaryLabel),
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(8.dp))
        BasicText(text = amount, style = AppleType.moneyM.copy(color = palette.label), maxLines = 1)
    }
}

@Composable
private fun AppleBillRow(
    bill: BillEntry,
    modifier: Modifier = Modifier,
) {
    val palette = AppleTheme.palette
    val accent = platformAccent(bill.platform, palette)
    val inflow = bill.amount.signum() > 0 && bill.kind != BillKind.ORDER && bill.kind != BillKind.INVOICE
    val amountColor = if (inflow) palette.green else palette.label
    val icon: ImageVector = when (bill.kind) {
        BillKind.TOP_UP -> Icons.Rounded.Add
        BillKind.SUBSCRIPTION -> Icons.Rounded.AutoGraph
        BillKind.USAGE -> Icons.Rounded.Payments
        BillKind.REFUND -> Icons.Rounded.Backup
        BillKind.ADJUSTMENT -> Icons.Rounded.AccountBalanceWallet
        BillKind.ORDER -> Icons.Rounded.CreditCard
        BillKind.INVOICE -> Icons.AutoMirrored.Rounded.ReceiptLong
    }
    AppleCard(
        modifier = modifier.fillMaxWidth(),
        padding = PaddingValues(14.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    imageVector = icon,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(accent),
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = bill.title,
                    style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = "${if (bill.platform == Platform.OPENCODE) "OpenCode" else "DeepSeek"} · ${bill.detail}",
                    style = AppleType.caption.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                BasicText(
                    text = (if (inflow) "+" else "") + formatMoney(bill.amount, bill.currency),
                    style = AppleType.subheadline.copy(color = amountColor, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                )
                Spacer(Modifier.height(2.dp))
                BasicText(text = bill.dateLabel, style = AppleType.caption.copy(color = palette.tertiaryLabel))
            }
        }
    }
}
