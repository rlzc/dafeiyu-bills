package com.dafeiyu.bills.ui

import com.dafeiyu.bills.model.QuotaPeriod

fun QuotaPeriod.displayTitle(): String = when (this) {
    QuotaPeriod.FIVE_HOUR -> "5 小时窗口"
    QuotaPeriod.WEEKLY -> "本周额度"
    QuotaPeriod.MONTHLY -> "本月额度"
}
