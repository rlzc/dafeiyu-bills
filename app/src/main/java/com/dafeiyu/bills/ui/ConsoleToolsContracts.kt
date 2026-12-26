package com.dafeiyu.bills.ui

import com.dafeiyu.bills.integration.DeepSeekApiKeyList
import com.dafeiyu.bills.integration.AutoRechargeUpdate
import com.dafeiyu.bills.integration.OpenCodeAutoRecharge
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AutoRechargeUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val config: OpenCodeAutoRecharge? = null,
    val error: String? = null,
)

data class DeepSeekKeysUiState(
    val loading: Boolean = false,
    val busy: Boolean = false,
    val result: DeepSeekApiKeyList? = null,
    val error: String? = null,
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
