package com.dafeiyu.bills.design.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dafeiyu.bills.integration.DeepSeekBalanceAlertRule
import com.dafeiyu.bills.integration.DeepSeekBalanceAlerts
import com.dafeiyu.bills.integration.DeepSeekFapiaoApplyRequest
import com.dafeiyu.bills.integration.DeepSeekFapiaoRecord
import com.dafeiyu.bills.integration.DeepSeekProject
import com.dafeiyu.bills.integration.OpenCodePaymentMethod
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.ui.DeepSeekAlertsUiState
import com.dafeiyu.bills.ui.DeepSeekFapiaoUiState
import com.dafeiyu.bills.ui.DeepSeekProjectsUiState
import com.dafeiyu.bills.ui.DeepSeekRefundUiState
import com.dafeiyu.bills.ui.OpenCodeRefundUiState
import com.dafeiyu.bills.ui.PaymentMethodsUiState
import com.dafeiyu.bills.ui.formatConsoleDate
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun MiuixConsoleSectionHeader(title: String) {
    val colors = MiuixTheme.colorScheme
    MiuixText(
        text = title,
        color = colors.onSurface,
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp),
    )
}

@Composable
internal fun MiuixPaymentMethodsCard(
    state: PaymentMethodsUiState,
    onSetDefault: (OpenCodePaymentMethod) -> Unit,
    onRemove: (OpenCodePaymentMethod) -> Unit,
    onOpenBilling: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "已保存的支付方式",
                color = colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            state.methods?.let { MiuixPill(text = "${it.size} 个", color = colors.primary) }
        }
        if (state.loading && state.methods == null) {
            Spacer(Modifier.height(10.dp))
            MiuixText(text = "正在读取支付方式…", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
            return@MiuixCard
        }
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            MiuixText(text = error, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        }
        val methods = state.methods.orEmpty()
        if (!state.loading && state.methods != null && methods.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = "还没有已保存的支付方式", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
        }
        methods.forEachIndexed { index, method ->
            if (index > 0) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MiuixText(
                            text = method.displayName,
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (method.isDefault) {
                            Spacer(Modifier.width(7.dp))
                            MiuixPill(text = "默认", color = Color(0xFF34C759))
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
                    MiuixText(text = detail, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
                }
                Spacer(Modifier.width(8.dp))
                if (!method.isDefault) {
                    MiuixSmallAction(text = "设为默认", color = colors.primary) { onSetDefault(method) }
                    Spacer(Modifier.width(6.dp))
                }
                MiuixSmallAction(text = "移除", color = colors.error) { onRemove(method) }
            }
        }
        Spacer(Modifier.height(14.dp))
        MiuixSmallAction(text = "添加支付方式", color = colors.primary, onClick = onOpenBilling)
        if (state.busy) {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = "正在更新支付方式…", color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        }
    }
}

@Composable
internal fun MiuixCreditRefundCard(
    state: OpenCodeRefundUiState,
    onRequestRefund: () -> Unit,
    onOpenBilling: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "充值额度退款",
                color = colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            state.preview?.let { preview ->
                MiuixPill(
                    text = refundModeShort(preview.mode),
                    color = if (preview.directRefundEligible) Color(0xFF34C759) else Color(0xFFE9860B),
                )
            }
        }
        state.notice?.let { notice ->
            Spacer(Modifier.height(8.dp))
            MiuixText(text = notice, color = Color(0xFF34C759), fontSize = 13.sp, lineHeight = 18.sp)
        }
        state.error?.let { error ->
            Spacer(Modifier.height(8.dp))
            MiuixText(text = error, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (state.loading && state.preview == null) {
            Spacer(Modifier.height(10.dp))
            MiuixText(text = "正在检查可退额度…", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
            return@MiuixCard
        }
        val preview = state.preview
        if (preview == null) {
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = "暂时无法读取退款状态，可在应用内打开账单页查看。",
                color = colors.onSurfaceVariantSummary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        } else if (preview.directRefundEligible) {
            Spacer(Modifier.height(10.dp))
            MiuixText(text = "可退款金额", color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
            Spacer(Modifier.height(2.dp))
            MiuixText(
                text = formatMoney(preview.refundableAmount ?: java.math.BigDecimal.ZERO, preview.currency),
                color = colors.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
            )
            if (preview.autoRecharge) {
                Spacer(Modifier.height(6.dp))
                MiuixText(
                    text = "提交退款后会自动关闭自动充值。",
                    color = Color(0xFFE9860B),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                )
            }
        } else {
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = refundModeDescription(preview.mode),
                color = colors.onSurfaceVariantSummary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
        }
        Spacer(Modifier.height(14.dp))
        if (preview?.directRefundEligible == true) {
            MiuixButton(
                onClick = onRequestRefund,
                enabled = !state.busy,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColorsPrimary(),
            ) {
                MiuixText(
                    text = if (state.busy) "正在提交…" else "申请退款",
                    color = colors.onPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
        }
        MiuixSmallAction(text = "打开账单页", color = colors.primary, onClick = onOpenBilling)
    }
}

@Composable
internal fun MiuixConsoleLinksCard(
    title: String,
    subtitle: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(text = title, color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(5.dp))
        MiuixText(text = subtitle, color = colors.onSurfaceVariantSummary, fontSize = 13.sp, lineHeight = 18.sp)
        Spacer(Modifier.height(14.dp))
        MiuixButton(
            onClick = onPrimary,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(text = primaryLabel, color = colors.onPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
        MiuixSmallAction(text = secondaryLabel, color = colors.primary, onClick = onSecondary)
    }
}

@Composable
internal fun MiuixBalanceAlertsCard(
    state: DeepSeekAlertsUiState,
    onSave: (DeepSeekBalanceAlerts) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(text = "平台余额提醒", color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        MiuixText(
            text = "保存后由 DeepSeek 平台按余额阈值发送提醒。",
            color = colors.onSurfaceVariantSummary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        if (state.loading && state.alerts == null) {
            Spacer(Modifier.height(10.dp))
            MiuixText(text = "正在读取提醒设置…", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
            return@MiuixCard
        }
        val alerts = state.alerts
        if (alerts == null) {
            Spacer(Modifier.height(8.dp))
            MiuixText(
                text = state.error ?: "无法读取余额提醒设置",
                color = colors.error,
                fontSize = 13.sp,
                lineHeight = 18.sp,
            )
            return@MiuixCard
        }
        var cnyEnabled by remember(alerts) { mutableStateOf(alerts.cny.enabled) }
        var cnyBound by remember(alerts) { mutableStateOf(alerts.cny.bound) }
        var usdEnabled by remember(alerts) { mutableStateOf(alerts.usd.enabled) }
        var usdBound by remember(alerts) { mutableStateOf(alerts.usd.bound) }
        val cnyError = alertRuleError(cnyEnabled, cnyBound, 1, 100_000)
        val usdError = alertRuleError(usdEnabled, usdBound, 2, 20_000)

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "人民币（CNY）",
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            MiuixSegmentedControl(
                options = listOf("关闭", "开启"),
                selectedIndex = if (cnyEnabled) 1 else 0,
                onSelected = { cnyEnabled = it == 1 },
                compact = true,
                modifier = Modifier.width(132.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        MiuixTextInput(
            label = "低于多少元时提醒",
            value = cnyBound,
            onValueChange = { next -> cnyBound = next.filter(Char::isDigit).take(6) },
            numeric = true,
        )
        cnyError?.let {
            Spacer(Modifier.height(4.dp))
            MiuixText(text = it, color = colors.error, fontSize = 12.sp)
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "美元（USD）",
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
            )
            MiuixSegmentedControl(
                options = listOf("关闭", "开启"),
                selectedIndex = if (usdEnabled) 1 else 0,
                onSelected = { usdEnabled = it == 1 },
                compact = true,
                modifier = Modifier.width(132.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        MiuixTextInput(
            label = "低于多少美元时提醒",
            value = usdBound,
            onValueChange = { next -> usdBound = next.filter(Char::isDigit).take(5) },
            numeric = true,
        )
        usdError?.let {
            Spacer(Modifier.height(4.dp))
            MiuixText(text = it, color = colors.error, fontSize = 12.sp)
        }
        state.error?.let {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = it, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(16.dp))
        MiuixButton(
            onClick = {
                onSave(
                    DeepSeekBalanceAlerts(
                        cny = DeepSeekBalanceAlertRule(cnyEnabled, cnyBound.trim().ifBlank { "0" }),
                        usd = DeepSeekBalanceAlertRule(usdEnabled, usdBound.trim().ifBlank { "0" }),
                    ),
                )
            },
            enabled = !state.busy && cnyError == null && usdError == null,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(
                text = if (state.busy) "正在保存…" else "保存余额提醒",
                color = colors.onPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun MiuixProjectsCard(
    state: DeepSeekProjectsUiState,
    onCreate: () -> Unit,
    onRename: (DeepSeekProject) -> Unit,
    onEditDescription: (DeepSeekProject) -> Unit,
    onArchive: (DeepSeekProject) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MiuixText(
                text = "DeepSeek 项目",
                color = colors.onSurface,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            state.result?.let { result ->
                MiuixPill(
                    text = "${result.projects.size} 个",
                    color = colors.primary,
                )
            }
        }
        state.error?.let {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = it, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        }
        if (state.loading && state.result == null) {
            Spacer(Modifier.height(10.dp))
            MiuixText(text = "正在读取项目…", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
            return@MiuixCard
        }
        val projects = state.result?.projects.orEmpty()
        if (projects.isEmpty()) {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = "还没有项目", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
        }
        projects.forEachIndexed { index, project ->
            if (index > 0) {
                Spacer(Modifier.height(12.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                MiuixText(
                    text = project.name,
                    color = colors.onSurface,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (!project.isActive) {
                    MiuixPill(text = "已归档", color = colors.onSurfaceVariantSummary)
                } else if (!project.editableName) {
                    MiuixPill(text = project.type.lowercase(), color = Color(0xFF12A8B8))
                }
            }
            if (project.description.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                MiuixText(
                    text = project.description,
                    color = colors.onSurfaceVariantSummary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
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
            MiuixText(text = meta, color = colors.onSurfaceVariantSummary, fontSize = 11.sp, lineHeight = 16.sp)
            if (project.isActive && project.editableName) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiuixSmallAction(text = "重命名", color = colors.primary) { onRename(project) }
                    MiuixSmallAction(text = "改描述", color = colors.primary) { onEditDescription(project) }
                    MiuixSmallAction(text = "归档", color = colors.error) { onArchive(project) }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        MiuixButton(
            onClick = onCreate,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(
                text = if (state.busy) "处理中…" else "新建项目",
                color = colors.onPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun MiuixFapiaoCard(
    state: DeepSeekFapiaoUiState,
    onApply: (DeepSeekFapiaoApplyRequest) -> Unit,
    onVoid: (DeepSeekFapiaoRecord) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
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

    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(text = "申请发票", color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        MiuixSegmentedControl(
            options = listOf("充值开票", "消费开票"),
            selectedIndex = if (incomeType == "TOPUP") 0 else 1,
            onSelected = { incomeType = if (it == 0) "TOPUP" else "CONSUME"; amount = "" },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        MiuixText(
            text = if (state.loading && quota == null) {
                "正在读取可开票金额…"
            } else if (quota != null) {
                "可开票 ${formatMoney(quota.availableAmount, Currency.CNY)} · 最低 ${formatMoney(quota.minAmount, Currency.CNY)}"
            } else {
                "暂时无法读取可开票金额"
            },
            color = colors.onSurfaceVariantSummary,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(12.dp))
        MiuixTextInput(
            label = "开票金额（CNY）",
            value = amount,
            onValueChange = { next -> if (next.length <= 11 && next.all { it.isDigit() || it == '.' }) amount = next },
            numeric = true,
        )
        Spacer(Modifier.height(10.dp))
        MiuixTextInput(
            label = "接收邮箱",
            value = email,
            onValueChange = { email = it.take(254) },
        )
        Spacer(Modifier.height(12.dp))
        MiuixSegmentedControl(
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
            MiuixTextInput(
                label = "企业抬头",
                value = title,
                onValueChange = { title = it.take(120) },
            )
            Spacer(Modifier.height(10.dp))
            MiuixTextInput(
                label = "纳税人识别号",
                value = creditNo,
                onValueChange = { creditNo = it.take(40) },
            )
            Spacer(Modifier.height(12.dp))
            MiuixSegmentedControl(
                options = listOf("普通发票", "专用发票"),
                selectedIndex = if (fapiaoType == "SPECIAL") 1 else 0,
                onSelected = { fapiaoType = if (it == 0) "ORDINARY" else "SPECIAL" },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Spacer(Modifier.height(10.dp))
            MiuixTextInput(
                label = "个人抬头（可选）",
                value = title,
                onValueChange = { title = it.take(120) },
            )
        }
        Spacer(Modifier.height(10.dp))
        MiuixTextInput(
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
            MiuixText(text = message, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        }
        state.notice?.let {
            Spacer(Modifier.height(8.dp))
            MiuixText(text = it, color = Color(0xFF34C759), fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(14.dp))
        MiuixButton(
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
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(
                text = if (state.busy) "正在提交…" else "申请发票",
                color = colors.onPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }

        if (state.records.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            Spacer(Modifier.height(12.dp))
            MiuixText(text = "开票记录", color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            state.records.forEachIndexed { index, record ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        MiuixText(
                            text = "${fapiaoTypeLabel(record.incomeType)} · ${formatMoney(record.amount, record.currency)}",
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(2.dp))
                        MiuixText(
                            text = "${fapiaoStatusLabel(record.status, record.specialStatus)} · ${formatConsoleDate(record.insertedAtSeconds)}",
                            color = colors.onSurfaceVariantSummary,
                            fontSize = 12.sp,
                        )
                    }
                    record.downloadUrl?.let { url ->
                        MiuixSmallAction(text = "查看", color = colors.primary) { onOpenUrl(url) }
                        Spacer(Modifier.width(6.dp))
                    }
                    if ((record.status == "ISSUED" || record.status == "CREATED") && !record.serialNo.isNullOrBlank()) {
                        MiuixSmallAction(text = "作废", color = colors.error) { onVoid(record) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun MiuixDeepSeekRefundCard(
    state: DeepSeekRefundUiState,
    onRequestRefund: (Currency, String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var currency by remember { mutableStateOf(Currency.CNY) }
    var description by remember { mutableStateOf("") }
    val quota = state.quotas[currency]
    MiuixCard(
        modifier = Modifier.fillMaxWidth(),
        insideMargin = PaddingValues(18.dp),
        cornerRadius = 24.dp,
    ) {
        MiuixText(text = "充值余额退款", color = colors.onSurface, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        MiuixSegmentedControl(
            options = listOf("人民币", "美元"),
            selectedIndex = if (currency == Currency.CNY) 0 else 1,
            onSelected = { currency = if (it == 0) Currency.CNY else Currency.USD },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        if (state.loading && quota == null) {
            MiuixText(text = "正在读取可退金额…", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
        } else if (quota != null) {
            MiuixText(
                text = "可退金额 ${formatMoney(quota.refundableAmount, currency)}",
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(3.dp))
            MiuixText(
                text = "充值余额 ${formatMoney(quota.topupBalance, currency)} · 发票占用 ${formatMoney(quota.fapiaoOccupiedAmount, currency)}",
                color = colors.onSurfaceVariantSummary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
            if (!quota.refundable) {
                Spacer(Modifier.height(6.dp))
                MiuixText(
                    text = "当前账号或币种暂不支持在线退款。",
                    color = Color(0xFFE9860B),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                )
            }
        } else {
            MiuixText(text = "暂时无法读取退款额度", color = colors.onSurfaceVariantSummary, fontSize = 13.sp)
        }
        Spacer(Modifier.height(10.dp))
        MiuixTextInput(
            label = "退款说明（可选）",
            value = description,
            onValueChange = { description = it.take(2000) },
        )
        MiuixText(
            text = "退款处理周期约 3–5 个工作日；存在已开或开票中的发票时可能无法退款。",
            color = colors.onSurfaceVariantSummary,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            modifier = Modifier.padding(top = 8.dp),
        )
        state.error?.let {
            Spacer(Modifier.height(6.dp))
            MiuixText(text = it, color = colors.error, fontSize = 13.sp, lineHeight = 18.sp)
        }
        state.notice?.let {
            Spacer(Modifier.height(6.dp))
            MiuixText(text = it, color = Color(0xFF34C759), fontSize = 13.sp, lineHeight = 18.sp)
        }
        Spacer(Modifier.height(14.dp))
        MiuixButton(
            onClick = { onRequestRefund(currency, description.trim()) },
            enabled = !state.busy && quota?.refundable == true && (quota.refundableAmount > java.math.BigDecimal.ZERO),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColorsPrimary(),
        ) {
            MiuixText(
                text = if (state.busy) "正在提交…" else "申请退款",
                color = colors.onPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
        if (state.records.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.dividerLine))
            Spacer(Modifier.height(12.dp))
            MiuixText(text = "退款记录", color = colors.onSurface, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            state.records.forEachIndexed { index, record ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MiuixText(
                        text = "${formatMoney(record.actualAmount ?: record.expectAmount, record.currency)} · ${refundStatusLabel(record.status)}",
                        color = colors.onSurface,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f),
                    )
                    MiuixText(
                        text = formatConsoleDate(record.insertedAtSeconds),
                        color = colors.onSurfaceVariantSummary,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MiuixTextInput(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    numeric: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        MiuixText(text = label, color = colors.onSurfaceVariantSummary, fontSize = 12.sp)
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(
                color = colors.onSurface,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            ),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.surfaceContainerHigh),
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
