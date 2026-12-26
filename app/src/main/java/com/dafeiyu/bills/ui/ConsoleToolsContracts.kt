package com.dafeiyu.bills.ui

import com.dafeiyu.bills.integration.AutoRechargeUpdate
import com.dafeiyu.bills.integration.DeepSeekApiKey
import com.dafeiyu.bills.integration.DeepSeekApiKeyList
import com.dafeiyu.bills.integration.DeepSeekBalanceAlerts
import com.dafeiyu.bills.integration.DeepSeekFapiaoApplyRequest
import com.dafeiyu.bills.integration.DeepSeekFapiaoQuota
import com.dafeiyu.bills.integration.DeepSeekFapiaoRecord
import com.dafeiyu.bills.integration.DeepSeekProject
import com.dafeiyu.bills.integration.DeepSeekProjectList
import com.dafeiyu.bills.integration.DeepSeekRefundQuota
import com.dafeiyu.bills.integration.DeepSeekRefundRecord
import com.dafeiyu.bills.integration.OpenCodeAutoRecharge
import com.dafeiyu.bills.integration.OpenCodeCreditRefundPreview
import com.dafeiyu.bills.integration.OpenCodePaymentMethod
import com.dafeiyu.bills.model.Currency
import java.math.BigDecimal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AutoRechargeUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val config: OpenCodeAutoRecharge? = null,
    val error: String? = null,
)

data class PaymentMethodsUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val methods: List<OpenCodePaymentMethod>? = null,
    val error: String? = null,
)

data class OpenCodeRefundUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val preview: OpenCodeCreditRefundPreview? = null,
    val notice: String? = null,
    val error: String? = null,
)

data class DeepSeekKeysUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val result: DeepSeekApiKeyList? = null,
    val error: String? = null,
)

data class DeepSeekAlertsUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val alerts: DeepSeekBalanceAlerts? = null,
    val error: String? = null,
)

data class DeepSeekProjectsUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val result: DeepSeekProjectList? = null,
    val error: String? = null,
)

data class DeepSeekFapiaoUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val quotas: Map<String, DeepSeekFapiaoQuota> = emptyMap(),
    val records: List<DeepSeekFapiaoRecord> = emptyList(),
    val notice: String? = null,
    val error: String? = null,
)

data class DeepSeekRefundUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val quotas: Map<Currency, DeepSeekRefundQuota> = emptyMap(),
    val records: List<DeepSeekRefundRecord> = emptyList(),
    val notice: String? = null,
    val error: String? = null,
)

data class ConsoleToolsScreenState(
    val autoRecharge: AutoRechargeUiState = AutoRechargeUiState(),
    val paymentMethods: PaymentMethodsUiState = PaymentMethodsUiState(),
    val openCodeRefund: OpenCodeRefundUiState = OpenCodeRefundUiState(),
    val deepSeekKeys: DeepSeekKeysUiState = DeepSeekKeysUiState(),
    val deepSeekAlerts: DeepSeekAlertsUiState = DeepSeekAlertsUiState(),
    val deepSeekProjects: DeepSeekProjectsUiState = DeepSeekProjectsUiState(),
    val deepSeekFapiao: DeepSeekFapiaoUiState = DeepSeekFapiaoUiState(),
    val deepSeekRefund: DeepSeekRefundUiState = DeepSeekRefundUiState(),
)

data class ConsoleToolsCallbacks(
    val onBack: () -> Unit = {},
    val onSectionChange: (Int) -> Unit = {},
    val onSelectOpenCode: (Int) -> Unit = {},
    val onSelectDeepSeek: (Int) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onSaveAutoRecharge: (AutoRechargeUpdate) -> Unit = {},
    val onSetDefaultPayment: (OpenCodePaymentMethod) -> Unit = {},
    val onRemovePayment: (OpenCodePaymentMethod) -> Unit = {},
    val onRequestCreditRefund: () -> Unit = {},
    val onOpenBillingWeb: () -> Unit = {},
    val onOpenApiKeysWeb: () -> Unit = {},
    val onCreateKey: () -> Unit = {},
    val onRenameKey: (DeepSeekApiKey) -> Unit = {},
    val onDeleteKey: (DeepSeekApiKey) -> Unit = {},
    val onSaveBalanceAlerts: (DeepSeekBalanceAlerts) -> Unit = {},
    val onCreateProject: () -> Unit = {},
    val onRenameProject: (DeepSeekProject) -> Unit = {},
    val onEditProjectDescription: (DeepSeekProject) -> Unit = {},
    val onArchiveProject: (DeepSeekProject) -> Unit = {},
    val onApplyFapiao: (DeepSeekFapiaoApplyRequest) -> Unit = {},
    val onVoidFapiao: (DeepSeekFapiaoRecord) -> Unit = {},
    val onOpenFapiaoUrl: (String) -> Unit = {},
    val onRequestRefund: (Currency, String) -> Unit = { _, _ -> },
    val onOpenTopUpWeb: () -> Unit = {},
    val onOpenVerificationWeb: () -> Unit = {},
)

data class AutoRechargeDraft(
    val enabled: Boolean,
    val thresholdText: String,
    val amountText: String,
) {
    fun validationError(): String? {
        val threshold = thresholdText.trim().toIntOrNull()
            ?: return "触发余额需为 1–10000 的整数"
        if (threshold !in 1..10_000) return "触发余额需为 1–10000 的整数"
        val amount = amountText.trim().toIntOrNull()
            ?: return "单次充值金额需为 5–10000 的整数"
        if (amount !in 5..10_000) return "单次充值金额需为 5–10000 的整数"
        if (amount < threshold) return "单次充值金额不能低于触发余额"
        return null
    }

    fun toUpdate(): AutoRechargeUpdate? {
        if (validationError() != null) return null
        return AutoRechargeUpdate(
            enabled = enabled,
            thresholdDollars = thresholdText.trim().toInt(),
            rechargeAmountDollars = amountText.trim().toInt(),
        )
    }

    companion object {
        fun from(config: OpenCodeAutoRecharge?): AutoRechargeDraft = AutoRechargeDraft(
            enabled = config?.enabled ?: false,
            thresholdText = (config?.thresholdDollars ?: 10).toString(),
            amountText = (config?.rechargeAmountDollars ?: 50).toString(),
        )
    }
}

internal fun formatConsoleTimestamp(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "—"
    return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.CHINA).format(Date(seconds * 1000L))
}

internal fun formatConsoleDate(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "—"
    return SimpleDateFormat("yyyy/MM/dd", Locale.CHINA).format(Date(seconds * 1000L))
}

internal fun addConsoleAmount(a: BigDecimal?, b: BigDecimal?): BigDecimal =
    (a ?: BigDecimal.ZERO) + (b ?: BigDecimal.ZERO)
