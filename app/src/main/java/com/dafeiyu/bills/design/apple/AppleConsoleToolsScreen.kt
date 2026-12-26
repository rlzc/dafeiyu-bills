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
import com.dafeiyu.bills.session.StoredSession
import com.dafeiyu.bills.ui.AutoRechargeDraft
import com.dafeiyu.bills.ui.AutoRechargeUiState
import com.dafeiyu.bills.ui.DeepSeekKeysUiState
import com.dafeiyu.bills.ui.formatConsoleDate
import com.dafeiyu.bills.ui.formatConsoleTimestamp

@Composable
internal fun AppleConsoleToolsScreen(
    section: Int,
    openCodeAccounts: List<StoredSession>,
    deepSeekAccounts: List<StoredSession>,
    selectedOpenCodeIndex: Int,
    selectedDeepSeekIndex: Int,
    autoState: AutoRechargeUiState,
    keysState: DeepSeekKeysUiState,
    onBack: () -> Unit,
    onSectionChange: (Int) -> Unit,
    onSelectOpenCode: (Int) -> Unit,
    onSelectDeepSeek: (Int) -> Unit,
    onRefresh: () -> Unit,
    onSaveAutoRecharge: (AutoRechargeUpdate) -> Unit,
    onCreateKey: () -> Unit,
    onRenameKey: (DeepSeekApiKey) -> Unit,
    onDeleteKey: (DeepSeekApiKey) -> Unit,
) {
    val palette = AppleTheme.palette
    val activeAccounts = if (section == 0) openCodeAccounts else deepSeekAccounts
    val busy = when (section) {
        0 -> autoState.loading || autoState.busy
        else -> keysState.loading || keysState.busy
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
                            .clickable(role = Role.Button, onClick = onBack),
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
                            .clickable(enabled = !busy && activeAccounts.isNotEmpty(), role = Role.Button, onClick = onRefresh),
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
                    onSelected = onSectionChange,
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
                            onSelected = if (section == 0) onSelectOpenCode else onSelectDeepSeek,
                        )
                    }
                }
                if (section == 0) {
                    item { AppleAutoRechargeCard(autoState, onSaveAutoRecharge) }
                } else {
                    item { AppleApiKeySummaryCard(keysState, onCreateKey) }
                    when {
                        keysState.loading && keysState.result == null -> item { AppleLoadingCard("正在读取 API Key…") }
                        keysState.error != null && keysState.result == null -> item {
                            AppleErrorCard(keysState.error, onRefresh)
                        }
                        keysState.result?.keys?.isEmpty() == true -> item {
                            AppleEmptyCard("还没有 API Key")
                        }
                        keysState.result != null -> {
                            items(
                                items = keysState.result.keys,
                                key = { key ->
                                    "${key.id}|${key.trackingId}|${key.name}|${key.createdAtSeconds}"
                                },
                            ) { key ->
                                AppleApiKeyCard(
                                    key = key,
                                    onRename = { onRenameKey(key) },
                                    onDelete = { onDeleteKey(key) },
                                )
                            }
                        }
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

private fun failureReasonLabel(reason: String): String = when (reason) {
    "Turned off after a refund" -> "退款后已自动关闭，重新保存后可再次开启"
    "auto_recharge_limit" -> "已达到自动充值次数上限"
    else -> "自动充值已暂停：$reason"
}
