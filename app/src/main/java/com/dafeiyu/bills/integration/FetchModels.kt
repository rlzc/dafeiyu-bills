package com.dafeiyu.bills.integration

import com.dafeiyu.bills.model.AccountOverview
import com.dafeiyu.bills.model.PlatformUsage
import java.math.BigDecimal

data class FetchedAccountData(
    val account: AccountOverview,
    val periodCost: BigDecimal,
    val budgetLimit: BigDecimal?,
    val budgetSpent: BigDecimal?,
    val dailyUsage: List<Pair<String, BigDecimal>> = emptyList(),
    val usage: PlatformUsage? = null,
)

class SessionExpiredException(message: String) : IllegalStateException(message)
