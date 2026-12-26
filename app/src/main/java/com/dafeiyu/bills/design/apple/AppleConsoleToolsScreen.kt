package com.dafeiyu.bills.design.apple

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dafeiyu.bills.integration.AutoRechargeUpdate
import com.dafeiyu.bills.integration.DeepSeekApiKey
import com.dafeiyu.bills.integration.DeepSeekBalanceAlerts
import com.dafeiyu.bills.integration.DeepSeekFapiaoApplyRequest
import com.dafeiyu.bills.integration.DeepSeekFapiaoRecord
import com.dafeiyu.bills.integration.DeepSeekProject
import com.dafeiyu.bills.integration.OpenCodePaymentMethod
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.session.StoredSession
import com.dafeiyu.bills.ui.AutoRechargeDraft
import com.dafeiyu.bills.ui.AutoRechargeUiState
import com.dafeiyu.bills.ui.ConsoleToolsCallbacks
import com.dafeiyu.bills.ui.ConsoleToolsScreenState
import com.dafeiyu.bills.ui.DeepSeekAlertsUiState
import com.dafeiyu.bills.ui.DeepSeekFapiaoUiState
import com.dafeiyu.bills.ui.DeepSeekKeysUiState
import com.dafeiyu.bills.ui.DeepSeekProjectsUiState
import com.dafeiyu.bills.ui.DeepSeekRefundUiState
import com.dafeiyu.bills.ui.OpenCodeRefundUiState
import com.dafeiyu.bills.ui.PaymentMethodsUiState
import com.dafeiyu.bills.ui.formatConsoleDate
import com.dafeiyu.bills.ui.formatConsoleTimestamp

@Composable
internal fun AppleConsoleToolsScreen(
    section: Int,
    openCodeAccounts: List<StoredSession>,
    deepSeekAccounts: List<StoredSession>,
    selectedOpenCodeIndex: Int,
    selectedDeepSeekIndex: Int,
    state: ConsoleToolsScreenState,
    callbacks: ConsoleToolsCallbacks,
) {
    val palette = AppleTheme.palette
    val activeAccounts = if (section == 0) openCodeAccounts else deepSeekAccounts
    val busy = if (section == 0) {
        state.autoRecharge.loading || state.autoRecharge.busy ||
            state.paymentMethods.loading || state.paymentMethods.busy ||
            state.openCodeRefund.loading || state.openCodeRefund.busy
    } else {
        state.deepSeekKeys.loading || state.deepSeekKeys.busy ||
            state.deepSeekAlerts.loading || state.deepSeekAlerts.busy ||
            state.deepSeekProjects.loading || state.deepSeekProjects.busy ||
            state.deepSeekFapiao.loading || state.deepSeekFapiao.busy ||
            state.deepSeekRefund.loading || state.deepSeekRefund.busy
    }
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
                            .clickable(role = Role.Button, onClick = callbacks.onBack),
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
                        text = "控制台操作",
                        style = AppleType.title1.copy(color = palette.label),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(0.6.dp, palette.cardBorder, CircleShape)
                            .clickable(enabled = !busy && activeAccounts.isNotEmpty(), role = Role.Button, onClick = callbacks.onRefresh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新",
                            colorFilter = ColorFilter.tint(if (busy) palette.tertiaryLabel else palette.label),
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            item {
                AppleSegmentedControl(
                    options = listOf("OpenCode", "DeepSeek"),
                    selectedIndex = section,
                    onSelected = callbacks.onSectionChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (activeAccounts.isEmpty()) {
                item {
                    AppleCard(
                        modifier = Modifier.fillMaxWidth(),
                        padding = PaddingValues(18.dp),
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        BasicText(
                            text = if (section == 0) "尚未添加 OpenCode 账号" else "尚未添加 DeepSeek 账号",
                            style = AppleType.headline.copy(color = palette.label),
                        )
                    }
                }
            } else {
                if (activeAccounts.size > 1) {
                    item {
                        AppleAccountPicker(
                            accounts = activeAccounts,
                            selectedIndex = if (section == 0) selectedOpenCodeIndex else selectedDeepSeekIndex,
                            onSelected = if (section == 0) callbacks.onSelectOpenCode else callbacks.onSelectDeepSeek,
                        )
                    }
                }
                if (section == 0) {
                    item { AppleConsoleSectionHeader("自动充值") }
                    item { AppleAutoRechargeCard(state.autoRecharge, callbacks.onSaveAutoRecharge) }
                    item { AppleConsoleSectionHeader("支付方式") }
                    item {
                        ApplePaymentMethodsCard(
                            state = state.paymentMethods,
                            onSetDefault = callbacks.onSetDefaultPayment,
                            onRemove = callbacks.onRemovePayment,
                            onOpenBilling = callbacks.onOpenBillingWeb,
                        )
                    }
                    item { AppleConsoleSectionHeader("额度退款") }
                    item {
                        AppleCreditRefundCard(
                            state = state.openCodeRefund,
                            onRequestRefund = callbacks.onRequestCreditRefund,
                            onOpenBilling = callbacks.onOpenBillingWeb,
                        )
                    }
                    item { AppleConsoleSectionHeader("账单与 API Key") }
                    item {
                        AppleConsoleLinksCard(
                            title = "更多账单操作",
                            subtitle = "在应用内完成充值、添加支付方式、查看发票等官方流程。",
                            primaryLabel = "打开账单页",
                            onPrimary = callbacks.onOpenBillingWeb,
                            secondaryLabel = "管理服务账号 / API Key",
                            onSecondary = callbacks.onOpenApiKeysWeb,
                        )
                    }
                } else {
                    item { AppleConsoleSectionHeader("API Key") }
                    item {
                        AppleApiKeySummaryCard(state.deepSeekKeys, callbacks.onCreateKey)
                    }
                    when {
                        state.deepSeekKeys.loading && state.deepSeekKeys.result == null -> item { AppleLoadingCard("正在读取 API Key…") }
                        state.deepSeekKeys.error != null && state.deepSeekKeys.result == null -> item {
                            AppleErrorCard(state.deepSeekKeys.error, callbacks.onRefresh)
                        }
                        state.deepSeekKeys.result?.keys?.isEmpty() == true -> item {
                            AppleEmptyCard("还没有 API Key")
                        }
                        state.deepSeekKeys.result != null -> {
                            items(
                                items = state.deepSeekKeys.result.keys,
                                key = { key ->
                                    "${key.id}|${key.trackingId}|${key.name}|${key.createdAtSeconds}"
                                },
                            ) { key ->
                                AppleApiKeyCard(
                                    key = key,
                                    onRename = { callbacks.onRenameKey(key) },
                                    onDelete = { callbacks.onDeleteKey(key) },
                                )
                            }
                        }
                    }
                    item { AppleConsoleSectionHeader("余额提醒") }
                    item {
                        AppleBalanceAlertsCard(
                            state = state.deepSeekAlerts,
                            onSave = callbacks.onSaveBalanceAlerts,
                        )
                    }
                    item { AppleConsoleSectionHeader("项目") }
                    item {
                        AppleProjectsCard(
                            state = state.deepSeekProjects,
                            onCreate = callbacks.onCreateProject,
                            onRename = callbacks.onRenameProject,
                            onEditDescription = callbacks.onEditProjectDescription,
                            onArchive = callbacks.onArchiveProject,
                        )
                    }
                    item { AppleConsoleSectionHeader("发票") }
                    item {
                        AppleFapiaoCard(
                            state = state.deepSeekFapiao,
                            onApply = callbacks.onApplyFapiao,
                            onVoid = callbacks.onVoidFapiao,
                            onOpenUrl = callbacks.onOpenFapiaoUrl,
                        )
                    }
                    item { AppleConsoleSectionHeader("退款") }
                    item {
                        AppleDeepSeekRefundCard(
                            state = state.deepSeekRefund,
                            onRequestRefund = callbacks.onRequestRefund,
                        )
                    }
                    item { AppleConsoleSectionHeader("充值") }
                    item {
                        AppleConsoleLinksCard(
                            title = "充值与其他账号操作",
                            subtitle = "充值支付、实名认证和模型申请在应用内网页中完成。",
                            primaryLabel = "打开充值页",
                            onPrimary = callbacks.onOpenTopUpWeb,
                            secondaryLabel = "身份 / 模型申请",
                            onSecondary = callbacks.onOpenVerificationWeb,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleAccountPicker(
    accounts: List<StoredSession>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    val palette = AppleTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        accounts.forEachIndexed { index, account ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) palette.blue.copy(alpha = 0.14f) else palette.secondaryFill)
                    .border(0.8.dp, if (selected) palette.blue.copy(alpha = 0.5f) else palette.cardBorder, CircleShape)
                    .clickable(role = Role.Tab) { onSelected(index) }
                    .padding(horizontal = 13.dp, vertical = 8.dp),
            ) {
                BasicText(
                    text = account.accountName.ifBlank { "账号 ${index + 1}" },
                    style = AppleType.caption.copy(color = if (selected) palette.blue else palette.secondaryLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AppleAutoRechargeCard(
    state: AutoRechargeUiState,
    onSave: (AutoRechargeUpdate) -> Unit,
) {
    val palette = AppleTheme.palette
    val config = state.config
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        if (state.loading && config == null) {
            BasicText(text = "自动充值", style = AppleType.headline.copy(color = palette.label))
            Spacer(Modifier.height(10.dp))
            BasicText(text = "正在读取设置…", style = AppleType.footnote.copy(color = palette.secondaryLabel))
            return@AppleCard
        }
        if (config == null) {
            BasicText(text = "自动充值", style = AppleType.headline.copy(color = palette.label))
            Spacer(Modifier.height(8.dp))
            BasicText(
                text = state.error ?: "无法读取自动充值设置",
                style = AppleType.footnote.copy(color = palette.red),
            )
            return@AppleCard
        }

        var draft by remember(config) { mutableStateOf(AutoRechargeDraft.from(config)) }
        val validationError = draft.validationError()
        val turningOff = !draft.enabled && config.enabled
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "自动充值",
                style = AppleType.headline.copy(color = palette.label),
                modifier = Modifier.weight(1f),
            )
            AppleBadge(
                text = if (config.enabled) "已开启" else "已关闭",
                color = if (config.enabled) palette.green else palette.secondaryLabel,
            )
        }
        config.failureReason?.let { reason ->
            Spacer(Modifier.height(7.dp))
            BasicText(
                text = failureReasonLabel(reason),
                style = AppleType.footnote.copy(color = palette.orange),
            )
        }
        Spacer(Modifier.height(14.dp))
        AppleSegmentedControl(
            options = listOf("关闭", "开启"),
            selectedIndex = if (draft.enabled) 1 else 0,
            onSelected = { draft = draft.copy(enabled = it == 1) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        AppleNumberField(
            label = "余额低于（USD）",
            value = draft.thresholdText,
            onValueChange = { draft = draft.copy(thresholdText = it) },
        )
        Spacer(Modifier.height(12.dp))
        AppleNumberField(
            label = "每次充值（USD）",
            value = draft.amountText,
            onValueChange = { draft = draft.copy(amountText = it) },
        )
        Spacer(Modifier.height(10.dp))
        BasicText(
            text = "余额低于触发值时，会通过默认支付方式自动充值；实际扣款可能另收处理费。",
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
        )
        val message = validationError ?: state.error
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = message, style = AppleType.footnote.copy(color = palette.red))
        }
        Spacer(Modifier.height(16.dp))
        ApplePrimaryButton(
            text = when {
                state.busy -> "正在保存…"
                turningOff -> "关闭自动充值"
                else -> "保存自动充值"
            },
            onClick = { draft.toUpdate()?.let(onSave) },
            enabled = !state.busy && validationError == null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppleNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val palette = AppleTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        BasicText(text = label, style = AppleType.caption.copy(color = palette.secondaryLabel))
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = { next ->
                if (next.length <= 5 && next.all(Char::isDigit)) onValueChange(next)
            },
            singleLine = true,
            textStyle = AppleType.body.copy(color = palette.label),
            cursorBrush = SolidColor(palette.blue),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(palette.secondaryFill),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(text = "$", style = AppleType.body.copy(color = palette.secondaryLabel))
                    Spacer(Modifier.width(5.dp))
                    Box(modifier = Modifier.weight(1f)) { inner() }
                }
            },
        )
    }
}

@Composable
private fun AppleApiKeySummaryCard(
    state: DeepSeekKeysUiState,
    onCreate: () -> Unit,
) {
    val palette = AppleTheme.palette
    val result = state.result
    val quota = result?.quota
    val atLimit = quota?.used != null && quota.limit != null && quota.limit > 0 && quota.used >= quota.limit
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "DeepSeek API Key",
                style = AppleType.headline.copy(color = palette.label),
                modifier = Modifier.weight(1f),
            )
            if (result != null) {
                AppleBadge(
                    text = "${result.keys.size} 个",
                    color = palette.blue,
                )
            }
        }
        if (quota?.used != null && quota.limit != null) {
            Spacer(Modifier.height(6.dp))
            BasicText(
                text = "配额已用 ${quota.used} / ${quota.limit}",
                style = AppleType.footnote.copy(color = palette.secondaryLabel),
            )
        }
        if (state.error != null && result != null) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = state.error, style = AppleType.footnote.copy(color = palette.red))
        }
        if (atLimit) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = "API Key 数量已达上限", style = AppleType.footnote.copy(color = palette.orange))
        }
        Spacer(Modifier.height(14.dp))
        ApplePrimaryButton(
            text = if (state.busy) "处理中…" else if (state.loading) "同步中…" else "新建 API Key",
            onClick = onCreate,
            enabled = !state.busy && !state.loading && !atLimit && result != null,
            icon = Icons.Rounded.Add,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppleApiKeyCard(
    key: DeepSeekApiKey,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(16.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = key.name,
                    style = AppleType.headline.copy(color = palette.label),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = key.maskedKey,
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (key.isExp) {
                Spacer(Modifier.width(8.dp))
                AppleBadge(text = "增强", color = palette.purple)
            }
            if (key.isBuiltInHarness) {
                Spacer(Modifier.width(8.dp))
                AppleBadge(text = "内置", color = palette.teal)
            }
        }
        Spacer(Modifier.height(10.dp))
        BasicText(
            text = "创建 ${formatConsoleDate(key.createdAtSeconds)} · 最近使用 ${formatConsoleTimestamp(key.lastUsedSeconds)}",
            style = AppleType.caption.copy(color = palette.secondaryLabel),
        )
        key.projectName?.let { project ->
            Spacer(Modifier.height(3.dp))
            BasicText(
                text = "项目 · $project",
                style = AppleType.caption.copy(color = palette.secondaryLabel),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!key.isBuiltInHarness) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppleSmallAction(text = "重命名", color = palette.blue, onClick = onRename)
                AppleSmallAction(text = "删除", color = palette.red, onClick = onDelete)
            }
        }
    }
}

@Composable
private fun AppleSmallAction(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
) {
    val palette = AppleTheme.palette
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.secondaryFill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        BasicText(text = text, style = AppleType.footnote.copy(color = color, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun AppleLoadingCard(text: String) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        BasicText(text = text, style = AppleType.footnote.copy(color = palette.secondaryLabel))
    }
}

@Composable
private fun AppleEmptyCard(text: String) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        BasicText(text = text, style = AppleType.callout.copy(color = palette.secondaryLabel))
    }
}

@Composable
private fun AppleErrorCard(message: String, onRetry: () -> Unit) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(22.dp),
    ) {
        BasicText(text = message, style = AppleType.footnote.copy(color = palette.red))
        Spacer(Modifier.height(12.dp))
        ApplePrimaryButton(text = "重试", onClick = onRetry, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun AppleConsoleSectionHeader(title: String) {
    val palette = AppleTheme.palette
    BasicText(
        text = title,
        style = AppleType.title3.copy(color = palette.label),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp),
    )
}

@Composable
private fun ApplePaymentMethodsCard(
    state: PaymentMethodsUiState,
    onSetDefault: (OpenCodePaymentMethod) -> Unit,
    onRemove: (OpenCodePaymentMethod) -> Unit,
    onOpenBilling: () -> Unit,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "已保存的支付方式",
                style = AppleType.headline.copy(color = palette.label),
                modifier = Modifier.weight(1f),
            )
            state.methods?.let { AppleBadge(text = "${it.size} 个", color = palette.blue) }
        }
        if (state.loading && state.methods == null) {
            Spacer(Modifier.height(10.dp))
            BasicText(text = "正在读取支付方式…", style = AppleType.footnote.copy(color = palette.secondaryLabel))
            return@AppleCard
        }
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            BasicText(text = error, style = AppleType.footnote.copy(color = palette.red))
        }
        val methods = state.methods.orEmpty()
        if (!state.loading && state.methods != null && methods.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = "还没有已保存的支付方式", style = AppleType.footnote.copy(color = palette.secondaryLabel))
        }
        methods.forEachIndexed { index, method ->
            if (index > 0) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.separator))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BasicText(
                            text = method.displayName,
                            style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (method.isDefault) {
                            Spacer(Modifier.width(7.dp))
                            AppleBadge(text = "默认", color = palette.green)
                        }
                    }
                    val expiry = method.cardExpMonth?.let { month ->
                        method.cardExpYear?.let { year -> "有效期 ${String.format("%02d/%02d", month, year % 100)}" }
                    }
                    val detail = buildList {
                        if (expiry != null) add(expiry)
                        add(if (method.supportsOffSession) "支持自动扣款" else "不支持自动扣款")
                    }.joinToString(" · ")
                    Spacer(Modifier.height(2.dp))
                    BasicText(text = detail, style = AppleType.caption.copy(color = palette.secondaryLabel))
                }
                Spacer(Modifier.width(8.dp))
                if (!method.isDefault) {
                    AppleSmallAction(text = "设为默认", color = palette.blue) { onSetDefault(method) }
                    Spacer(Modifier.width(6.dp))
                }
                AppleSmallAction(text = "移除", color = palette.red) { onRemove(method) }
            }
        }
        Spacer(Modifier.height(14.dp))
        AppleSmallAction(text = "添加支付方式", color = palette.blue, onClick = onOpenBilling)
        if (state.busy) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = "正在更新支付方式…", style = AppleType.caption.copy(color = palette.secondaryLabel))
        }
    }
}

@Composable
private fun AppleCreditRefundCard(
    state: OpenCodeRefundUiState,
    onRequestRefund: () -> Unit,
    onOpenBilling: () -> Unit,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(
                text = "充值额度退款",
                style = AppleType.headline.copy(color = palette.label),
                modifier = Modifier.weight(1f),
            )
            state.preview?.let { preview ->
                AppleBadge(
                    text = refundModeShort(preview.mode),
                    color = if (preview.directRefundEligible) palette.green else palette.orange,
                )
            }
        }
        state.notice?.let { notice ->
            Spacer(Modifier.height(8.dp))
            BasicText(text = notice, style = AppleType.footnote.copy(color = palette.green))
        }
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            BasicText(text = error, style = AppleType.footnote.copy(color = palette.red))
        }
        if (state.loading && state.preview == null) {
            Spacer(Modifier.height(10.dp))
            BasicText(text = "正在检查可退额度…", style = AppleType.footnote.copy(color = palette.secondaryLabel))
            return@AppleCard
        }
        val preview = state.preview
        if (preview == null) {
            Spacer(Modifier.height(8.dp))
            BasicText(
                text = "暂时无法读取退款状态，可在应用内打开账单页查看。",
                style = AppleType.footnote.copy(color = palette.secondaryLabel),
            )
        } else if (preview.directRefundEligible) {
            Spacer(Modifier.height(10.dp))
            BasicText(text = "可退款金额", style = AppleType.caption.copy(color = palette.secondaryLabel))
            Spacer(Modifier.height(2.dp))
            BasicText(
                text = formatMoney(preview.refundableAmount ?: java.math.BigDecimal.ZERO, preview.currency),
                style = AppleType.title2.copy(color = palette.label),
            )
            if (preview.autoRecharge) {
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "提交退款后会自动关闭自动充值。",
                    style = AppleType.footnote.copy(color = palette.orange),
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
            BasicText(
                text = refundModeDescription(preview.mode),
                style = AppleType.footnote.copy(color = palette.secondaryLabel),
            )
        }
        Spacer(Modifier.height(14.dp))
        if (preview?.directRefundEligible == true) {
            ApplePrimaryButton(
                text = if (state.busy) "正在提交…" else "申请退款",
                onClick = onRequestRefund,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
        }
        AppleSmallAction(text = "打开账单页", color = palette.blue, onClick = onOpenBilling)
    }
}

@Composable
private fun AppleConsoleLinksCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        BasicText(text = title, style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(5.dp))
        BasicText(text = subtitle, style = AppleType.footnote.copy(color = palette.secondaryLabel))
        Spacer(Modifier.height(14.dp))
        ApplePrimaryButton(text = primaryLabel, onClick = onPrimary, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        AppleSmallAction(text = secondaryLabel, color = palette.blue, onClick = onSecondary)
    }
}

@Composable
private fun AppleBalanceAlertsCard(
    state: DeepSeekAlertsUiState,
    onSave: (DeepSeekBalanceAlerts) -> Unit,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        BasicText(text = "平台余额提醒", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(4.dp))
        BasicText(
            text = "保存后由 DeepSeek 平台按余额阈值发送提醒。",
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
        )
        if (state.loading && state.alerts == null) {
            Spacer(Modifier.height(10.dp))
            BasicText(text = "正在读取提醒设置…", style = AppleType.footnote.copy(color = palette.secondaryLabel))
            return@AppleCard
        }
        val alerts = state.alerts
        if (alerts == null) {
            Spacer(Modifier.height(8.dp))
            BasicText(
                text = state.error ?: "无法读取余额提醒设置",
                style = AppleType.footnote.copy(color = palette.red),
            )
            return@AppleCard
        }
        var cnyEnabled by remember(alerts) { mutableStateOf(alerts.cny.enabled) }
        var cnyBound by remember(alerts) { mutableStateOf(alerts.cny.bound) }
        var usdEnabled by remember(alerts) { mutableStateOf(alerts.usd.enabled) }
        var usdBound by remember(alerts) { mutableStateOf(alerts.usd.bound) }
        val cnyError = alertRuleError(cnyEnabled, cnyBound, 1, 100_000)
        val usdError = alertRuleError(usdEnabled, usdBound, 2, 20_000)

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = "人民币（CNY）", style = AppleType.callout.copy(color = palette.label), modifier = Modifier.weight(1f))
            AppleSegmentedControl(
                options = listOf("关闭", "开启"),
                selectedIndex = if (cnyEnabled) 1 else 0,
                onSelected = { cnyEnabled = it == 1 },
                modifier = Modifier.width(132.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        AppleTextInput(
            label = "低于多少元时提醒",
            value = cnyBound,
            onValueChange = { next -> cnyBound = next.filter(Char::isDigit).take(6) },
            numeric = true,
        )
        cnyError?.let {
            Spacer(Modifier.height(4.dp))
            BasicText(text = it, style = AppleType.caption.copy(color = palette.red))
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = "美元（USD）", style = AppleType.callout.copy(color = palette.label), modifier = Modifier.weight(1f))
            AppleSegmentedControl(
                options = listOf("关闭", "开启"),
                selectedIndex = if (usdEnabled) 1 else 0,
                onSelected = { usdEnabled = it == 1 },
                modifier = Modifier.width(132.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        AppleTextInput(
            label = "低于多少美元时提醒",
            value = usdBound,
            onValueChange = { next -> usdBound = next.filter(Char::isDigit).take(5) },
            numeric = true,
        )
        usdError?.let {
            Spacer(Modifier.height(4.dp))
            BasicText(text = it, style = AppleType.caption.copy(color = palette.red))
        }
        state.error?.let {
            Spacer(Modifier.height(8.dp))
            BasicText(text = it, style = AppleType.footnote.copy(color = palette.red))
        }
        Spacer(Modifier.height(16.dp))
        ApplePrimaryButton(
            text = if (state.busy) "正在保存…" else "保存余额提醒",
            onClick = {
                onSave(
                    DeepSeekBalanceAlerts(
                        cny = com.dafeiyu.bills.integration.DeepSeekBalanceAlertRule(cnyEnabled, cnyBound.trim().ifBlank { "0" }),
                        usd = com.dafeiyu.bills.integration.DeepSeekBalanceAlertRule(usdEnabled, usdBound.trim().ifBlank { "0" }),
                    ),
                )
            },
            enabled = !state.busy && cnyError == null && usdError == null,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppleProjectsCard(
    state: DeepSeekProjectsUiState,
    onCreate: () -> Unit,
    onRename: (DeepSeekProject) -> Unit,
    onEditDescription: (DeepSeekProject) -> Unit,
    onArchive: (DeepSeekProject) -> Unit,
) {
    val palette = AppleTheme.palette
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BasicText(text = "DeepSeek 项目", style = AppleType.headline.copy(color = palette.label), modifier = Modifier.weight(1f))
            state.result?.let { result ->
                AppleBadge(text = "${result.projects.size} 个", color = palette.blue)
            }
        }
        state.error?.let {
            Spacer(Modifier.height(8.dp))
            BasicText(text = it, style = AppleType.footnote.copy(color = palette.red))
        }
        if (state.loading && state.result == null) {
            Spacer(Modifier.height(10.dp))
            BasicText(text = "正在读取项目…", style = AppleType.footnote.copy(color = palette.secondaryLabel))
            return@AppleCard
        }
        val projects = state.result?.projects.orEmpty()
        if (projects.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = "还没有项目", style = AppleType.footnote.copy(color = palette.secondaryLabel))
        }
        projects.forEachIndexed { index, project ->
            if (index > 0) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(palette.separator))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    text = project.name,
                    style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!project.isActive) {
                    AppleBadge(text = "已归档", color = palette.secondaryLabel)
                } else if (!project.editableName) {
                    AppleBadge(text = project.type.lowercase(), color = palette.teal)
                }
            }
            if (project.description.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                BasicText(
                    text = project.description,
                    style = AppleType.footnote.copy(color = palette.secondaryLabel),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(4.dp))
            val budgetText = project.budgets.entries.joinToString(" · ") { (code, pair) ->
                "$code ${formatMoney(pair.second, currencyFor(code))} / ${formatMoney(pair.first, currencyFor(code))}"
            }
            val meta = buildList {
                add("API Key ${project.apiKeyCount} 个")
                add(if (project.hasMonthlyLimit) "月限额开启" else "无月限额")
                if (budgetText.isNotBlank()) add(budgetText)
            }.joinToString(" · ")
            BasicText(text = meta, style = AppleType.caption.copy(color = palette.secondaryLabel))
            if (project.isActive && project.editableName) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppleSmallAction(text = "重命名", color = palette.blue) { onRename(project) }
                    AppleSmallAction(text = "改描述", color = palette.blue) { onEditDescription(project) }
                    AppleSmallAction(text = "归档", color = palette.red) { onArchive(project) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        ApplePrimaryButton(
            text = if (state.busy) "处理中…" else "新建项目",
            onClick = onCreate,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun AppleFapiaoCard(
    state: DeepSeekFapiaoUiState,
    onApply: (DeepSeekFapiaoApplyRequest) -> Unit,
    onVoid: (DeepSeekFapiaoRecord) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val palette = AppleTheme.palette
    var incomeType by remember { mutableStateOf("TOPUP") }
    var amount by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var titleType by remember { mutableStateOf("BUSSINESS") }
    var fapiaoType by remember { mutableStateOf("ORDINARY") }
    var title by remember { mutableStateOf("") }
    var creditNo by remember { mutableStateOf("") }
    var remarks by remember { mutableStateOf("") }
    val quota = state.quotas[incomeType]
    val parsedAmount = amount.trim().toBigDecimalOrNull()
    val amountError = when {
        quota == null -> null
        parsedAmount == null || parsedAmount <= java.math.BigDecimal.ZERO -> "请输入开票金额"
        parsedAmount < quota.minAmount -> "最低开票金额 ${formatMoney(quota.minAmount, Currency.CNY)}"
        parsedAmount > quota.availableAmount -> "超过当前可开票金额"
        else -> null
    }
    val emailError = when {
        email.isBlank() -> "请输入接收发票的邮箱"
        '+' in email || !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email.trim()) -> "邮箱格式不正确或包含 + 号"
        else -> null
    }
    val businessInfoError = if (titleType == "BUSSINESS" && (title.isBlank() || creditNo.isBlank())) {
        "企业抬头和纳税人识别号不能为空"
    } else null
    val valid = quota != null && amountError == null && emailError == null && businessInfoError == null && remarks.length <= 500

    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        BasicText(text = "申请发票", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(10.dp))
        AppleSegmentedControl(
            options = listOf("充值开票", "消费开票"),
            selectedIndex = if (incomeType == "TOPUP") 0 else 1,
            onSelected = { incomeType = if (it == 0) "TOPUP" else "CONSUME"; amount = "" },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = if (state.loading && quota == null) {
                "正在读取可开票金额…"
            } else if (quota != null) {
                "可开票 ${formatMoney(quota.availableAmount, Currency.CNY)} · 最低 ${formatMoney(quota.minAmount, Currency.CNY)}"
            } else {
                "暂时无法读取可开票金额"
            },
            style = AppleType.footnote.copy(color = palette.secondaryLabel),
        )
        Spacer(Modifier.height(12.dp))
        AppleTextInput(
            label = "开票金额（CNY）",
            value = amount,
            onValueChange = { next -> if (next.length <= 11 && next.all { it.isDigit() || it == '.' }) amount = next },
            numeric = true,
        )
        Spacer(Modifier.height(10.dp))
        AppleTextInput(
            label = "接收邮箱",
            value = email,
            onValueChange = { email = it.take(254) },
        )
        Spacer(Modifier.height(12.dp))
        AppleSegmentedControl(
            options = listOf("企业", "个人"),
            selectedIndex = if (titleType == "BUSSINESS") 0 else 1,
            onSelected = {
                titleType = if (it == 0) "BUSSINESS" else "INDIVIDUAL"
                if (titleType == "INDIVIDUAL") fapiaoType = "ORDINARY"
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (titleType == "BUSSINESS") {
            Spacer(Modifier.height(10.dp))
            AppleTextInput(
                label = "企业抬头",
                value = title,
                onValueChange = { title = it.take(120) },
            )
            Spacer(Modifier.height(10.dp))
            AppleTextInput(
                label = "纳税人识别号",
                value = creditNo,
                onValueChange = { creditNo = it.take(40) },
            )
            Spacer(Modifier.height(12.dp))
            AppleSegmentedControl(
                options = listOf("普通发票", "专用发票"),
                selectedIndex = if (fapiaoType == "SPECIAL") 1 else 0,
                onSelected = { fapiaoType = if (it == 0) "ORDINARY" else "SPECIAL" },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Spacer(Modifier.height(10.dp))
            AppleTextInput(
                label = "个人抬头（可选）",
                value = title,
                onValueChange = { title = it.take(120) },
            )
        }
        Spacer(Modifier.height(10.dp))
        AppleTextInput(
            label = "备注（可选）",
            value = remarks,
            onValueChange = { remarks = it.take(500) },
        )
        val message = when {
            amount.isNotBlank() && amountError != null -> amountError
            email.isNotBlank() && emailError != null -> emailError
            (title.isNotBlank() || creditNo.isNotBlank()) && businessInfoError != null -> businessInfoError
            state.error != null -> state.error
            else -> null
        }
        if (message != null) {
            Spacer(Modifier.height(8.dp))
            BasicText(text = message, style = AppleType.footnote.copy(color = palette.red))
        }
        state.notice?.let {
            Spacer(Modifier.height(8.dp))
            BasicText(text = it, style = AppleType.footnote.copy(color = palette.green))
        }
        Spacer(Modifier.height(14.dp))
        ApplePrimaryButton(
            text = if (state.busy) "正在提交…" else "申请发票",
            onClick = {
                onApply(
                    DeepSeekFapiaoApplyRequest(
                        incomeType = incomeType,
                        amount = amount.trim(),
                        email = email.trim(),
                        fapiaoType = if (titleType == "INDIVIDUAL") "ORDINARY" else fapiaoType,
                        titleType = titleType,
                        title = title.trim().takeIf { it.isNotBlank() },
                        creditNo = if (titleType == "BUSSINESS") creditNo.trim() else null,
                        remarks = remarks.trim(),
                    ),
                )
            },
            enabled = valid && !state.busy,
            modifier = Modifier.fillMaxWidth(),
        )

        if (state.records.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(palette.separator))
            Spacer(Modifier.height(12.dp))
            BasicText(text = "开票记录", style = AppleType.subheadline.copy(color = palette.label))
            state.records.forEachIndexed { index, record ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            text = "${fapiaoTypeLabel(record.incomeType)} · ${formatMoney(record.amount, record.currency)}",
                            style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            text = "${fapiaoStatusLabel(record.status, record.specialStatus)} · ${formatConsoleDate(record.insertedAtSeconds)}",
                            style = AppleType.caption.copy(color = palette.secondaryLabel),
                        )
                    }
                    record.downloadUrl?.let { url ->
                        AppleSmallAction(text = "查看", color = palette.blue) { onOpenUrl(url) }
                        Spacer(Modifier.width(6.dp))
                    }
                    if ((record.status == "ISSUED" || record.status == "CREATED") && !record.serialNo.isNullOrBlank()) {
                        AppleSmallAction(text = "作废", color = palette.red) { onVoid(record) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleDeepSeekRefundCard(
    state: DeepSeekRefundUiState,
    onRequestRefund: (Currency, String) -> Unit,
) {
    val palette = AppleTheme.palette
    var currency by remember { mutableStateOf(Currency.CNY) }
    var description by remember { mutableStateOf("") }
    val quota = state.quotas[currency]
    AppleCard(
        modifier = Modifier.fillMaxWidth(),
        padding = PaddingValues(18.dp),
        shape = RoundedCornerShape(26.dp),
    ) {
        BasicText(text = "充值余额退款", style = AppleType.headline.copy(color = palette.label))
        Spacer(Modifier.height(10.dp))
        AppleSegmentedControl(
            options = listOf("人民币", "美元"),
            selectedIndex = if (currency == Currency.CNY) 0 else 1,
            onSelected = { currency = if (it == 0) Currency.CNY else Currency.USD },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        if (state.loading && quota == null) {
            BasicText(text = "正在读取可退金额…", style = AppleType.footnote.copy(color = palette.secondaryLabel))
        } else if (quota != null) {
            BasicText(
                text = "可退金额 ${formatMoney(quota.refundableAmount, currency)}",
                style = AppleType.callout.copy(color = palette.label, fontWeight = FontWeight.SemiBold),
            )
            Spacer(Modifier.height(3.dp))
            BasicText(
                text = "充值余额 ${formatMoney(quota.topupBalance, currency)} · 发票占用 ${formatMoney(quota.fapiaoOccupiedAmount, currency)}",
                style = AppleType.caption.copy(color = palette.secondaryLabel),
            )
            if (!quota.refundable) {
                Spacer(Modifier.height(6.dp))
                BasicText(
                    text = "当前账号或币种暂不支持在线退款。",
                    style = AppleType.footnote.copy(color = palette.orange),
                )
            }
        } else {
            BasicText(text = "暂时无法读取退款额度", style = AppleType.footnote.copy(color = palette.secondaryLabel))
        }
        Spacer(Modifier.height(10.dp))
        AppleTextInput(
            label = "退款说明（可选）",
            value = description,
            onValueChange = { description = it.take(2000) },
        )
        BasicText(
            text = "退款处理周期约 3–5 个工作日；存在已开或开票中的发票时可能无法退款。",
            style = AppleType.caption.copy(color = palette.secondaryLabel),
            modifier = Modifier.padding(top = 8.dp),
        )
        state.error?.let {
            Spacer(Modifier.height(6.dp))
            BasicText(text = it, style = AppleType.footnote.copy(color = palette.red))
        }
        state.notice?.let {
            Spacer(Modifier.height(6.dp))
            BasicText(text = it, style = AppleType.footnote.copy(color = palette.green))
        }
        Spacer(Modifier.height(14.dp))
        ApplePrimaryButton(
            text = if (state.busy) "正在提交…" else "申请退款",
            onClick = { onRequestRefund(currency, description.trim()) },
            enabled = !state.busy && quota?.refundable == true && (quota.refundableAmount > java.math.BigDecimal.ZERO),
            modifier = Modifier.fillMaxWidth(),
        )
        if (state.records.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(palette.separator))
            Spacer(Modifier.height(12.dp))
            BasicText(text = "退款记录", style = AppleType.subheadline.copy(color = palette.label))
            state.records.forEachIndexed { index, record ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BasicText(
                        text = "${formatMoney(record.actualAmount ?: record.expectAmount, record.currency)} · ${refundStatusLabel(record.status)}",
                        style = AppleType.callout.copy(color = palette.label),
                        modifier = Modifier.weight(1f),
                    )
                    BasicText(
                        text = formatConsoleDate(record.insertedAtSeconds),
                        style = AppleType.caption.copy(color = palette.secondaryLabel),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleTextInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    numeric: Boolean = false,
) {
    val palette = AppleTheme.palette
    Column(modifier = Modifier.fillMaxWidth()) {
        BasicText(text = label, style = AppleType.caption.copy(color = palette.secondaryLabel))
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = AppleType.body.copy(color = palette.label),
            cursorBrush = SolidColor(palette.blue),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(15.dp)).background(palette.secondaryFill),
            decorationBox = { inner ->
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp)) { inner() }
            },
        )
    }
}

private fun alertRuleError(enabled: Boolean, raw: String, min: Int, max: Int): String? {
    val value = raw.trim()
    if (!enabled && (value.isBlank() || value == "0")) return null
    if (!Regex("^[1-9]\\d*$").matches(value)) return "请输入正整数"
    val number = value.toLongOrNull() ?: return "金额无效"
    return if (enabled && number !in min.toLong()..max.toLong()) "范围 $min–$max" else null
}

private fun refundModeShort(mode: String): String = when (mode.lowercase()) {
    "eligible" -> "可退款"
    "pending" -> "处理中"
    "unconfirmed" -> "待确认"
    "support_request" -> "需人工申请"
    else -> "不可直接退"
}

private fun refundModeDescription(mode: String): String = when (mode.lowercase()) {
    "pending" -> "已有一笔退款申请正在处理中。"
    "unconfirmed" -> "上一笔退款结果尚未确认，请稍后刷新。"
    "support_request" -> "当前额度不能直接退款，请在应用内打开账单页提交人工退款申请。"
    "none" -> "当前没有可退款的充值记录。"
    else -> "当前额度暂不支持直接退款。"
}

private fun fapiaoTypeLabel(incomeType: String): String =
    if (incomeType.equals("CONSUME", true)) "消费开票" else "充值开票"

private fun fapiaoStatusLabel(status: String, specialStatus: String?): String {
    if (specialStatus == "RED_CONFIRM_MERCHANT_CONFIRM_REQUIRED") return "待确认"
    return when (status.uppercase()) {
        "CREATED" -> "待开票"
        "ISSUED" -> "已开具"
        "CANCELED" -> "已取消"
        "VOID" -> "已作废"
        "VOIDING" -> "作废中"
        else -> status.ifBlank { "状态未知" }
    }
}

private fun refundStatusLabel(status: String): String = when (status.uppercase()) {
    "CREATED" -> "已创建"
    "PROCESSING" -> "处理中"
    "COMPLETED" -> "已完成"
    else -> status.ifBlank { "状态未知" }
}

private fun currencyFor(code: String): Currency =
    if (code.equals("USD", true)) Currency.USD else Currency.CNY

private fun failureReasonLabel(reason: String): String = when (reason) {
    "Turned off after a refund" -> "退款后已自动关闭，重新保存后可再次开启"
    "auto_recharge_limit" -> "已达到自动充值次数上限"
    else -> "自动充值已暂停：$reason"
}
