package com.dafeiyu.bills.design.miuix

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixConsoleToolsScreen(
    section: Int,
    openCodeAccounts: List<StoredSession>,
    deepSeekAccounts: List<StoredSession>,
    selectedOpenCodeIndex: Int,
    selectedDeepSeekIndex: Int,
    state: ConsoleToolsScreenState,
    callbacks: ConsoleToolsCallbacks,
) {
    val colors = MiuixTheme.colorScheme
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
                            .clickable(role = Role.Button, onClick = callbacks.onBack),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.ChevronLeft,
                            contentDescription = "返回",
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(27.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MiuixText(
                        text = "控制台操作",
                        color = colors.onSurface,
                        fontSize = 25.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceContainerHigh)
                            .clickable(enabled = !busy && activeAccounts.isNotEmpty(), role = Role.Button, onClick = callbacks.onRefresh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "刷新",
                            colorFilter = ColorFilter.tint(if (busy) colors.onSurfaceVariantSummary else colors.onSurface),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            item {
                MiuixSegmentedControl(
                    options = listOf("OpenCode", "DeepSeek"),
                    selectedIndex = section,
                    onSelected = callbacks.onSectionChange,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (activeAccounts.isEmpty()) {
                item {
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        insideMargin = PaddingValues(18.dp),
                        cornerRadius = 22.dp,
                    ) {
                        MiuixText(
                            text = if (section == 0) "尚未添加 OpenCode 账号" else "尚未添加 DeepSeek 账号",
                            color = colors.onSurface,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            } else {
                if (activeAccounts.size > 1) {
                    item {
                        MiuixAccountPicker(
                            accounts = activeAccounts,
                            selectedIndex = if (section == 0) selectedOpenCodeIndex else selectedDeepSeekIndex,
                            onSelected = if (section == 0) callbacks.onSelectOpenCode else callbacks.onSelectDeepSeek,
                        )
                    }
                }
                if (section == 0) {
                    item { MiuixConsoleSectionHeader("自动充值") }
                    item { MiuixAutoRechargeCard(state.autoRecharge, callbacks.onSaveAutoRecharge) }
                    item { MiuixConsoleSectionHeader("支付方式") }
                    item {
                        MiuixPaymentMethodsCard(
                            state = state.paymentMethods,
                            onSetDefault = callbacks.onSetDefaultPayment,
                            onRemove = callbacks.onRemovePayment,
                            onOpenBilling = callbacks.onOpenBillingWeb,
                        )
                    }
                    item { MiuixConsoleSectionHeader("额度退款") }
                    item {
                        MiuixCreditRefundCard(
                            state = state.openCodeRefund,
                            onRequestRefund = callbacks.onRequestCreditRefund,
                            onOpenBilling = callbacks.onOpenBillingWeb,
                        )
                    }
                    item { MiuixConsoleSectionHeader("账单与 API Key") }
                    item {
                        MiuixConsoleLinksCard(
                            title = "更多账单操作",
                            subtitle = "在应用内完成充值、添加支付方式、查看发票等官方流程。",
                            primaryLabel = "打开账单页",
                            onPrimary = callbacks.onOpenBillingWeb,
                            secondaryLabel = "管理服务账号 / API Key",
                            onSecondary = callbacks.onOpenApiKeysWeb,
                        )
                    }
                } else {
                    item { MiuixConsoleSectionHeader("API Key") }
                    item { MiuixApiKeySummaryCard(state.deepSeekKeys, callbacks.onCreateKey) }
                    when {
                        state.deepSeekKeys.loading && state.deepSeekKeys.result == null -> item { MiuixLoadingCard("正在读取 API Key…") }
                        state.deepSeekKeys.error != null && state.deepSeekKeys.result == null -> item {
                            MiuixErrorCard(state.deepSeekKeys.error, callbacks.onRefresh)
                        }
                        state.deepSeekKeys.result?.keys?.isEmpty() == true -> item {
                            MiuixEmptyCard("还没有 API Key")
                        }
                        state.deepSeekKeys.result != null -> {
                            items(
                                items = state.deepSeekKeys.result.keys,
                                key = { key ->
                                    "${key.id}|${key.trackingId}|${key.name}|${key.createdAtSeconds}"
                                },
                            ) { key ->
                                MiuixApiKeyCard(
                                    key = key,
                                    onRename = { callbacks.onRenameKey(key) },
                                    onDelete = { callbacks.onDeleteKey(key) },
                                )
                            }
                        }
                    }
                    item { MiuixConsoleSectionHeader("余额提醒") }
                    item { MiuixBalanceAlertsCard(state.deepSeekAlerts, callbacks.onSaveBalanceAlerts) }
                    item { MiuixConsoleSectionHeader("项目") }
                    item {
                        MiuixProjectsCard(
                            state = state.deepSeekProjects,
                            onCreate = callbacks.onCreateProject,
                            onRename = callbacks.onRenameProject,
                            onEditDescription = callbacks.onEditProjectDescription,
                            onArchive = callbacks.onArchiveProject,
                        )
                    }
                    item { MiuixConsoleSectionHeader("发票") }
                    item {
                        MiuixFapiaoCard(
                            state = state.deepSeekFapiao,
                            onApply = callbacks.onApplyFapiao,
                            onVoid = callbacks.onVoidFapiao,
                            onOpenUrl = callbacks.onOpenFapiaoUrl,
                        )
                    }
                    item { MiuixConsoleSectionHeader("退款") }
                    item {
                        MiuixDeepSeekRefundCard(
                            state = state.deepSeekRefund,
                            onRequestRefund = callbacks.onRequestRefund,
                        )
                    }
                    item { MiuixConsoleSectionHeader("充值") }
                    item {
                        MiuixConsoleLinksCard(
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
private fun MiuixAccountPicker(
    accounts: List<StoredSession>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        accounts.forEachIndexed { index, account ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (selected) colors.secondaryContainer else colors.surfaceContainerHigh)
                    .clickable(role = Role.Tab) { onSelected(index) }
                    .padding(horizontal = 13.dp, vertical = 8.dp),
            ) {
                MiuixText(
                    text = account.accountName.ifBlank { "账号 ${index + 1}" },
                    color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MiuixAutoRechargeCard(
    state: AutoRechargeUiState,
    onSave: (AutoRechargeUpdate) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val config = state.config
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        if (state.loading && config == null) {
            MiuixText(text = "自动充值", color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(10.dp))
            MiuixText(text = "正在读取设置…", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
            return@MiuixCard
        }
        if (config == null) {
            MiuixText(text = "自动充值", color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = state.error ?: "无法读取自动充值设置",
                color = colors.error,
                fontSize = 13.sp,
            )
            return@MiuixCard
        }

        var draft by remember(config) { mutableStateOf(AutoRechargeDraft.from(config)) }
        val validationError = draft.validationError()
        val turningOff = !draft.enabled && config.enabled
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "自动充值",
                color = colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            MiuixPill(
                text = if (config.enabled) "已开启" else "已关闭",
                color = if (config.enabled) Color(0xFF34C759) else colors.onSurfaceVariantSummary,
            )
        }
        config.failureReason?.let { reason ->
            Spacer(Modifier.height(7.dp))
            MiuixText(
                text = failureReasonLabel(reason),
                color = Color(0xFFE9860B),
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        MiuixSegmentedControl(
            options = listOf("关闭", "开启"),
            selectedIndex = if (draft.enabled) 1 else 0,
            onSelected = { draft = draft.copy(enabled = it == 1) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(14.dp))
        MiuixNumberField(
            label = "余额低于（USD）",
            value = draft.thresholdText,
            onValueChange = { draft = draft.copy(thresholdText = it) },
        )
        Spacer(Modifier.height(12.dp))
        MiuixNumberField(
            label = "每次充值（USD）",
            value = draft.amountText,
            onValueChange = { draft = draft.copy(amountText = it) },
        )
        Spacer(Modifier.height(10.dp))
        MiuixText(
            text = "余额低于触发值时，会通过默认支付方式自动充值；实际扣款可能另收处理费。",
            color = colors.onSurfaceVariantSummary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
        val message = validationError ?: state.error
        if (!message.isNullOrBlank()) {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = message, color = colors.error, fontSize = 12.sp, lineHeight = 17.sp)
        }
        Spacer(Modifier.height(16.dp))
        MiuixButton(
            onClick = { draft.toUpdate()?.let(onSave) },
            enabled = !state.busy && validationError == null,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(
                text = when {
                    state.busy -> "正在保存…"
                    turningOff -> "关闭自动充值"
                    else -> "保存自动充值"
                },
                color = colors.onPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MiuixNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        MiuixText(text = label, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = { next ->
                if (next.length <= 5 && next.all(Char::isDigit)) onValueChange(next)
            },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = colors.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surfaceContainerHigh),
            decorationBox = { inner ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiuixText(text = "$", color = colors.onSurfaceVariantSummary, fontSize = 16.sp)
                    Spacer(Modifier.width(5.dp))
                    Box(modifier = Modifier.weight(1f)) { inner() }
                }
            },
        )
    }
}

@Composable
private fun MiuixApiKeySummaryCard(
    state: DeepSeekKeysUiState,
    onCreate: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val result = state.result
    val quota = result?.quota
    val atLimit = quota?.used != null && quota.limit != null && quota.limit > 0 && quota.used >= quota.limit
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "DeepSeek API Key",
                color = colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (result != null) {
                MiuixPill(text = "${result.keys.size} 个", color = colors.primary)
            }
        }
        if (quota?.used != null && quota.limit != null) {
            Spacer(Modifier.height(6.dp))
            MiuixText(
                text = "配额已用 ${quota.used} / ${quota.limit}",
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
            )
        }
        if (state.error != null && result != null) {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = state.error, color = colors.error, fontSize = 12.sp)
        }
        if (atLimit) {
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = "API Key 数量已达上限",
                color = Color(0xFFE9860B),
                fontSize = 12.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        MiuixButton(
            onClick = onCreate,
            enabled = !state.busy && !state.loading && !atLimit && result != null,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            Image(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.onPrimary),
                modifier = Modifier.size(17.dp),
            )
            Spacer(Modifier.width(7.dp))
            MiuixText(
                text = if (state.busy) "处理中…" else if (state.loading) "同步中…" else "新建 API Key",
                color = colors.onPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun MiuixApiKeyCard(
    key: DeepSeekApiKey,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(16.dp),
        cornerRadius = 22.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                MiuixText(
                    text = key.name,
                    color = colors.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                MiuixText(
                    text = key.maskedKey,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (key.isExp) {
                Spacer(Modifier.width(8.dp))
                MiuixPill(text = "增强", color = Color(0xFF8C5CD9))
            }
            if (key.isBuiltInHarness) {
                Spacer(Modifier.width(8.dp))
                MiuixPill(text = "内置", color = Color(0xFF12A8B8))
            }
        }
        Spacer(Modifier.height(10.dp))
        MiuixText(
            text = "创建 ${formatConsoleDate(key.createdAtSeconds)} · 最近使用 ${formatConsoleTimestamp(key.lastUsedSeconds)}",
            color = colors.onSurfaceVariantSummary,
            fontSize = 11.sp,
        )
        key.projectName?.let { project ->
            Spacer(Modifier.height(3.dp))
            MiuixText(
                text = "项目 · $project",
                color = colors.onSurfaceVariantSummary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!key.isBuiltInHarness) {
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiuixSmallAction(text = "重命名", color = colors.primary, onClick = onRename)
                MiuixSmallAction(text = "删除", color = colors.error, onClick = onDelete)
            }
        }
    }
}

@Composable
internal fun MiuixSmallAction(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(colors.surfaceContainerHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        MiuixText(text = text, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun MiuixLoadingCard(text: String) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(text = text, color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
    }
}

@Composable
private fun MiuixEmptyCard(text: String) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(text = text, color = colors.onSurfaceVariantSummary, fontSize = 14.sp)
    }
}

@Composable
private fun MiuixErrorCard(message: String, onRetry: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 22.dp,
    ) {
        MiuixText(text = message, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(12.dp))
        MiuixButton(
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(text = "重试", color = colors.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun failureReasonLabel(reason: String): String = when (reason) {
    "Turned off after a refund" -> "退款后已自动关闭，重新保存后可再次开启"
    "auto_recharge_limit" -> "已达到自动充值次数上限"
    else -> "自动充值已暂停：$reason"
}
