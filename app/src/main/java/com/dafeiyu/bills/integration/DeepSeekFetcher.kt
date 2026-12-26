package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import com.dafeiyu.bills.model.AccountHealth
import com.dafeiyu.bills.model.AccountOverview
import com.dafeiyu.bills.model.BalancePart
import com.dafeiyu.bills.model.BillEntry
import com.dafeiyu.bills.model.BillKind
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.DailyUsagePoint
import com.dafeiyu.bills.model.ModelUsageStat
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.PlatformUsage
import com.dafeiyu.bills.model.ToolUsageStat
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.session.StoredSession
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class DeepSeekFetcher(context: Context) {
    private val userAgent = WebSettings.getDefaultUserAgent(context.applicationContext)

    fun fetch(session: StoredSession): FetchedAccountData {
        val payload = JSONObject(session.payloadJson)
        val token = payload.optString("token")
        if (token.isBlank()) throw SessionExpiredException("DeepSeek 登录令牌为空")
        val cookie = payload.optString("cookie")
        val response = NativeHttp.get(
            "https://platform.deepseek.com/api/v0/users/get_user_summary",
            authHeaders(token, cookie, "https://platform.deepseek.com/usage"),
        )
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            throw SessionExpiredException("DeepSeek 登录已失效，请重新登录")
        }
        if (response.code !in 200..299) throw IllegalStateException("DeepSeek 请求失败（${response.code}）")
        val envelope = runCatching { JSONObject(response.body) }.getOrElse {
            throw IllegalStateException("DeepSeek 返回了非 JSON 数据")
        }
        if (envelope.optInt("code", 0) != 0) {
            throw IllegalStateException(envelope.optString("msg").ifBlank { "DeepSeek API 返回错误" })
        }
        val data = envelope.optJSONObject("data") ?: envelope
        val biz = data.optJSONObject("biz_data") ?: data

        val normalTotals = linkedMapOf<String, BigDecimal>()
        val bonusTotals = linkedMapOf<String, BigDecimal>()
        fun collectWallets(name: String, target: MutableMap<String, BigDecimal>) {
            val array: JSONArray = biz.optJSONArray(name) ?: return
            for (item in array.objects()) {
                val code = item.optString("currency").uppercase().ifBlank { "CNY" }
                val amount = item.decimal("balance") ?: continue
                target[code] = (target[code] ?: BigDecimal.ZERO) + amount
            }
        }
        collectWallets("normal_wallets", normalTotals)
        collectWallets("bonus_wallets", bonusTotals)
        val walletTotals = linkedMapOf<String, BigDecimal>()
        (normalTotals.keys + bonusTotals.keys).forEach { code ->
            walletTotals[code] = (normalTotals[code] ?: BigDecimal.ZERO) + (bonusTotals[code] ?: BigDecimal.ZERO)
        }

        val primaryCurrencyCode = walletTotals.maxByOrNull { it.value }?.key ?: "CNY"
        val currency = if (primaryCurrencyCode == "USD") Currency.USD else Currency.CNY
        val balance = walletTotals[primaryCurrencyCode]?.roundMoney() ?: BigDecimal.ZERO

        val costTotals = linkedMapOf<String, BigDecimal>()
        val costs = biz.optJSONArray("total_costs") ?: JSONArray()
        for (item in costs.objects()) {
            val code = item.optString("currency").uppercase().ifBlank { primaryCurrencyCode }
            val amount = item.decimal("amount") ?: item.decimal("cost") ?: continue
            costTotals[code] = (costTotals[code] ?: BigDecimal.ZERO) + amount
        }
        val periodCost = (costTotals[primaryCurrencyCode] ?: BigDecimal.ZERO).roundMoney()
        val balanceParts = buildList {
            normalTotals[primaryCurrencyCode]?.takeIf { it > BigDecimal.ZERO }?.let {
                add(BalancePart("充值余额", it.roundMoney(), currency))
            }
            bonusTotals[primaryCurrencyCode]?.takeIf { it > BigDecimal.ZERO }?.let {
                add(BalancePart("赠金余额", it.roundMoney(), currency))
            }
        }.ifEmpty { listOf(BalancePart("可用余额", balance, currency)) }

        val rawName = session.accountName
        val name = if (rawName.isBlank() || rawName == "DeepSeek 账号" || rawName == "null") {
            "DeepSeek ${session.id.takeLast(4)}"
        } else {
            rawName
        }
        val caption = if (periodCost > BigDecimal.ZERO) {
            "累计消费 ${formatMoney(periodCost, currency)}"
        } else {
            "暂无消费记录"
        }
        val health = when {
            balance <= BigDecimal.ZERO -> AccountHealth.ATTENTION
            balance < BigDecimal(10) -> AccountHealth.WATCH
            else -> AccountHealth.HEALTHY
        }
        val account = AccountOverview(
            id = session.id,
            platform = Platform.DEEPSEEK,
            name = name,
            role = "API 开放平台",
            balance = balance,
            currency = currency,
            plan = "按量付费",
            usageFraction = 0f,
            quotaCaption = caption,
            resetCaption = if (currency == Currency.CNY) "余额长期有效" else "余额按账户币种结算",
            health = health,
            balanceParts = balanceParts,
        )
        val usage = runCatching { fetchUsage(token, cookie, primaryCurrencyCode) }.getOrNull()
        val bills = buildList {
            addAll(runCatching { fetchBills(token, cookie, session.id) }.getOrDefault(emptyList()))
            addAll(runCatching { fetchFapiaoHistory(token, cookie, session.id) }.getOrDefault(emptyList()))
            addAll(runCatching { fetchRefundHistory(token, cookie, session.id) }.getOrDefault(emptyList()))
        }.distinctBy { it.id }
        return FetchedAccountData(
            account = account,
            periodCost = periodCost,
            budgetLimit = null,
            budgetSpent = periodCost,
            dailyUsage = emptyList(),
            usage = usage,
            bills = bills,
        )
    }

    private fun fetchBills(token: String, cookie: String, sessionId: String): List<BillEntry> {
        val envelope = getApiEnvelope(
            "/auth-api/v0/users/get_all_invoice",
            token,
            cookie,
            "https://platform.deepseek.com/transactions",
        )
        val biz = extractBizData(envelope)
        val invoices = biz.optJSONObject("invoices") ?: biz.deepFindObject("invoices") ?: biz
        val result = mutableListOf<BillEntry>()

        invoices.optJSONArray("payment_orders")?.objects().orEmpty().forEachIndexed { index, item ->
            val orderId = item.optString("payment_order_id").ifBlank { "idx-$index" }
            val rawAmount = item.decimal("amount") ?: return@forEachIndexed
            val status = item.optString("payment_order_status").uppercase()
            val refunded = item.optBoolean("refunded", false) || status == "REFUNDED"
            val currency = parseCurrency(item.optString("currency"), Currency.CNY)
            val timestamp = item.epochMillis("paid_at", "inserted_at")
            val channel = paymentChannelLabel(item.opt("payment_channel")?.toString().orEmpty())
            val detail = listOfNotNull(channel, paymentStatusLabel(status, refunded))
                .joinToString(" · ")
                .ifBlank { "充值订单" }
            val (title, kind, amount) = when {
                refunded -> Triple("账户充值", BillKind.ORDER, rawAmount.abs())
                status == "SUCCESS" -> Triple("账户充值", BillKind.TOP_UP, rawAmount.abs())
                else -> Triple("充值订单", BillKind.ORDER, rawAmount.abs())
            }
            result += BillEntry(
                id = "ds-$sessionId-payment-$orderId",
                platform = Platform.DEEPSEEK,
                title = title,
                detail = detail,
                dateLabel = formatDateLabel(timestamp).ifBlank { parseDateLabel(item.optString("inserted_at")) },
                amount = amount.roundMoney(),
                currency = currency,
                kind = kind,
                sortTimestamp = timestamp ?: 0L,
            )
        }

        invoices.optJSONArray("bonus_orders")?.objects().orEmpty().forEachIndexed { index, item ->
            val bonusId = item.optString("id").ifBlank { "idx-$index" }
            val amount = item.decimal("amount") ?: return@forEachIndexed
            if (amount <= BigDecimal.ZERO) return@forEachIndexed
            val currency = parseCurrency(item.optString("currency"), Currency.CNY)
            val timestamp = item.epochMillis("inserted_at")
            val status = item.optString("bonus_order_status").uppercase()
            val note = item.optJSONObject("note")?.let { note ->
                note.optString("zh").ifBlank { note.optString("en") }.takeIf { it.isNotBlank() }
            }
            val expiresLabel = formatDateLabel(item.epochMillis("expires_at"))
                .takeIf { it.isNotBlank() && status == "ACTIVE" }
                ?.let { "$it 到期" }
            val detail = listOfNotNull(bonusStatusLabel(status), note, expiresLabel)
                .joinToString(" · ")
                .ifBlank { "赠金记录" }
            result += BillEntry(
                id = "ds-$sessionId-bonus-$bonusId",
                platform = Platform.DEEPSEEK,
                title = "账户赠金",
                detail = detail,
                dateLabel = formatDateLabel(timestamp).ifBlank { parseDateLabel(item.optString("inserted_at")) },
                amount = amount.roundMoney(),
                currency = currency,
                kind = BillKind.ADJUSTMENT,
                sortTimestamp = timestamp ?: 0L,
            )
        }
        return result
    }

    private fun fetchFapiaoHistory(token: String, cookie: String, sessionId: String): List<BillEntry> {
        val envelope = getApiEnvelope(
            "/api/v0/fapiao/history",
            token,
            cookie,
            "https://platform.deepseek.com/usage",
        )
        val history = extractBizData(envelope).optJSONArray("history")?.objects().orEmpty()
        return history.mapIndexedNotNull { index, item ->
            val id = item.optString("id").ifBlank { "idx-$index" }
            val amount = item.decimal("amount") ?: return@mapIndexedNotNull null
            if (amount <= BigDecimal.ZERO) return@mapIndexedNotNull null
            val status = item.optString("status").uppercase()
            val specialStatus = item.optString("special_status").uppercase()
            val issuedAt = item.epochMillis("issued_at")
            val insertedAt = item.epochMillis("inserted_at")
            val timestamp = issuedAt ?: insertedAt
            val title = when (item.optString("income_type").uppercase()) {
                "TOPUP" -> "充值发票"
                "CONSUME", "CONSUMPTION" -> "消费发票"
                else -> "DeepSeek 发票"
            }
            val typeLabel = when (item.optString("fapiao_type").uppercase()) {
                "SPECIAL", "VAT_SPECIAL" -> "专用发票"
                "ORDINARY", "VAT_ORDINARY", "NORMAL" -> "普通发票"
                else -> null
            }
            val serialNo = item.optString("serial_no").takeIf { it.isNotBlank() && it != "null" }
            val detail = listOfNotNull(
                fapiaoStatusLabel(status, specialStatus),
                typeLabel,
                serialNo?.let { "No.$it" },
            ).joinToString(" · ").ifBlank { "发票记录" }
            BillEntry(
                id = "ds-$sessionId-fapiao-$id",
                platform = Platform.DEEPSEEK,
                title = title,
                detail = detail,
                dateLabel = formatDateLabel(timestamp).ifBlank { "—" },
                amount = amount.roundMoney(),
                currency = Currency.CNY,
                kind = BillKind.INVOICE,
                sortTimestamp = timestamp ?: 0L,
            )
        }
    }

    private fun fetchRefundHistory(token: String, cookie: String, sessionId: String): List<BillEntry> {
        val envelope = getApiEnvelope(
            "/api/v0/refund/history",
            token,
            cookie,
            "https://platform.deepseek.com/transactions",
        )
        val history = extractBizData(envelope).optJSONArray("history")?.objects().orEmpty()
        return history.mapIndexedNotNull { index, item ->
            val id = item.optString("id").ifBlank { "idx-$index" }
            val expected = item.decimal("expect_amount")
            val actual = item.decimal("actual_amount")?.takeIf { it > BigDecimal.ZERO }
            val rawAmount = actual ?: expected ?: return@mapIndexedNotNull null
            if (rawAmount <= BigDecimal.ZERO) return@mapIndexedNotNull null
            val status = item.optString("status").uppercase()
            val completed = status == "COMPLETED"
            val timestamp = item.epochMillis("inserted_at") ?: item.epochMillis("updated_at")
            BillEntry(
                id = "ds-$sessionId-refund-$id",
                platform = Platform.DEEPSEEK,
                title = if (completed) "充值退款" else "退款申请",
                detail = refundStatusLabel(status).ifBlank { "退款记录" },
                dateLabel = formatDateLabel(timestamp).ifBlank { "—" },
                amount = if (completed) rawAmount.abs().negate().roundMoney() else rawAmount.abs().roundMoney(),
                currency = parseCurrency(item.optString("currency"), Currency.CNY),
                kind = if (completed) BillKind.REFUND else BillKind.ORDER,
                sortTimestamp = timestamp ?: 0L,
            )
        }
    }

    private fun extractBizData(envelope: JSONObject): JSONObject {
        val data = envelope.optJSONObject("data") ?: envelope
        return data.optJSONObject("biz_data") ?: data.optJSONObject("bizData") ?: data
    }

    private fun fapiaoStatusLabel(status: String, specialStatus: String): String {
        if (specialStatus == "RED_CONFIRM_MERCHANT_CONFIRM_REQUIRED") return "待确认"
        return when (status) {
            "CREATED" -> "待开票"
            "ISSUED" -> "已开具"
            "CANCELED" -> "已取消"
            "VOID" -> "已作废"
            "VOIDING" -> "作废中"
            else -> status.takeIf { it.isNotBlank() } ?: "状态未知"
        }
    }

    private fun refundStatusLabel(status: String): String = when (status) {
        "CREATED" -> "已创建"
        "PROCESSING" -> "处理中"
        "COMPLETED" -> "已完成"
        else -> status.takeIf { it.isNotBlank() } ?: "状态未知"
    }

    private fun paymentChannelLabel(raw: String): String? = when (raw.trim().uppercase()) {
        "ALIPAY" -> "支付宝"
        "WECHAT", "WECHAT_PAY", "WECHAT_H5" -> "微信支付"
        "BANK_TRANSFER" -> "银行转账"
        "CARD" -> "银行卡"
        "PAYPAL" -> "PayPal"
        "GOOGLE_PAY" -> "Google Pay"
        "APPLE_PAY" -> "Apple Pay"
        "", "NULL" -> null
        else -> raw.trim()
    }

    private fun paymentStatusLabel(status: String, refunded: Boolean): String = when {
        refunded -> "已退款"
        status == "SUCCESS" -> "支付成功"
        status == "CREATED" -> "处理中"
        status == "PENDING" -> "待处理"
        status == "FAILED" -> "已取消"
        status == "CHARGEBACK" -> "拒付中"
        else -> status.takeIf { it.isNotBlank() } ?: "状态未知"
    }

    private fun bonusStatusLabel(status: String): String? = when (status) {
        "ACTIVE" -> "生效中"
        "EXPIRED" -> "已过期"
        "EXHAUSTED" -> "已用完"
        else -> status.takeIf { it.isNotBlank() }
    }

    private fun authHeaders(token: String, cookie: String, referer: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer $token",
        "Cookie" to cookie,
        "User-Agent" to userAgent,
        "Referer" to referer,
        "Origin" to "https://platform.deepseek.com",
        "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
    )

    private fun getApiEnvelope(path: String, token: String, cookie: String, referer: String): JSONObject {
        val response = NativeHttp.get(
            "https://platform.deepseek.com$path",
            authHeaders(token, cookie, referer),
        )
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            throw SessionExpiredException("DeepSeek 登录已失效，请重新登录")
        }
        if (response.code !in 200..299) throw IllegalStateException("DeepSeek 请求失败（${response.code}）")
        val envelope = runCatching { JSONObject(response.body) }.getOrElse {
            throw IllegalStateException("DeepSeek 返回了非 JSON 数据")
        }
        if (envelope.optInt("code", 0) != 0) {
            throw IllegalStateException(envelope.optString("msg").ifBlank { "DeepSeek 接口返回错误" })
        }
        return envelope
    }

    private fun getUsageJson(path: String, token: String, cookie: String): JSONObject {
        val envelope = getApiEnvelope(path, token, cookie, "https://platform.deepseek.com/usage")
        return envelope.optJSONObject("data")?.optJSONObject("biz_data") ?: JSONObject()
    }

    private fun fetchUsage(token: String, cookie: String, preferredCurrencyCode: String): PlatformUsage {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val tzSeconds = zone.rules.getOffset(Instant.now()).totalSeconds
        val remainder = tzSeconds - 3600 * Math.floorDiv(tzSeconds, 3600)
        val startSeconds = today.minusDays(29).atStartOfDay(zone).toEpochSecond() + remainder
        val endSeconds = today.plusDays(1).atStartOfDay(zone).toEpochSecond() + remainder
        val query = "start=$startSeconds&end=$endSeconds&tz=$tzSeconds"
        val amountBiz = getUsageJson("/api/v0/usage/by_api_key/amount?$query", token, cookie)
        val costBiz = getUsageJson("/api/v0/usage/by_api_key/cost?$query", token, cookie)

        val offset = ZoneOffset.ofTotalSeconds(tzSeconds)
        fun dateOf(epochSeconds: Long): String =
            Instant.ofEpochSecond(epochSeconds).atZone(offset).toLocalDate().toString()

        val models = linkedMapOf<String, ModelAccumulator>()
        val tools = linkedMapOf<String, ToolAccumulator>()
        val days = linkedMapOf<String, DailyAccumulator>()

        amountBiz.optJSONArray("series")?.objects()?.forEach { series ->
            val model = series.optString("model").takeIf { it.isNotBlank() } ?: return@forEach
            val acc = models.getOrPut(model) { ModelAccumulator() }
            series.optJSONArray("buckets")?.objects()?.forEach { bucket ->
                val time = bucket.longValue("time") ?: return@forEach
                val usage = bucket.optJSONObject("usage") ?: return@forEach
                val hit = usage.longValue("PROMPT_CACHE_HIT_TOKEN") ?: 0L
                val miss = usage.longValue("PROMPT_CACHE_MISS_TOKEN") ?: 0L
                val output = usage.longValue("RESPONSE_TOKEN") ?: 0L
                val requests = usage.longValue("REQUEST") ?: 0L
                acc.cacheRead += hit
                acc.input += miss
                acc.output += output
                acc.requests += requests
                val day = days.getOrPut(dateOf(time)) { DailyAccumulator() }
                day.tokens += hit + miss + output
                day.requests += requests
            }
        }
        amountBiz.optJSONArray("function_series")?.objects()?.forEach { series ->
            val name = series.optString("model").takeIf { it.isNotBlank() } ?: "工具调用"
            val unit = series.optString("unit")
            val acc = tools.getOrPut(name) { ToolAccumulator() }
            series.optJSONArray("buckets")?.objects()?.forEach { bucket ->
                val time = bucket.longValue("time") ?: return@forEach
                val usage = bucket.optJSONObject("usage") ?: return@forEach
                val fromRequest = usage.longValue("REQUEST")
                val calls = fromRequest ?: if (unit == "call") usage.longValue("FUNCTION_CALL") ?: 0L else 0L
                acc.calls += calls
                if (calls > 0L) {
                    val day = days.getOrPut(dateOf(time)) { DailyAccumulator() }
                    day.toolCalls += calls
                }
            }
        }

        val costGroups = costBiz.optJSONArray("data")?.objects().orEmpty()
        val selectedCost = costGroups.firstOrNull { it.optString("currency").equals(preferredCurrencyCode, ignoreCase = true) }
            ?: costGroups.maxByOrNull { group ->
                (group.optJSONArray("series")?.objects().orEmpty() + group.optJSONArray("function_series")?.objects().orEmpty())
                    .flatMap { series -> series.optJSONArray("buckets")?.objects().orEmpty() }
                    .fold(BigDecimal.ZERO) { sum, bucket -> sum + (bucket.decimal("cost") ?: BigDecimal.ZERO) }
            }
        val currencyCode = selectedCost?.optString("currency")?.uppercase()?.ifBlank { preferredCurrencyCode } ?: preferredCurrencyCode
        val currency = if (currencyCode == "USD") Currency.USD else Currency.CNY

        selectedCost?.optJSONArray("series")?.objects()?.forEach { series ->
            val model = series.optString("model").takeIf { it.isNotBlank() } ?: return@forEach
            val acc = models.getOrPut(model) { ModelAccumulator() }
            series.optJSONArray("buckets")?.objects()?.forEach { bucket ->
                val cost = bucket.decimal("cost") ?: return@forEach
                acc.cost += cost
                val time = bucket.longValue("time") ?: return@forEach
                val day = days.getOrPut(dateOf(time)) { DailyAccumulator() }
                day.cost += cost
            }
        }
        selectedCost?.optJSONArray("function_series")?.objects()?.forEach { series ->
            val name = series.optString("model").takeIf { it.isNotBlank() } ?: "工具调用"
            val acc = tools.getOrPut(name) { ToolAccumulator() }
            series.optJSONArray("buckets")?.objects()?.forEach { bucket ->
                val cost = bucket.decimal("cost") ?: return@forEach
                acc.cost += cost
                val time = bucket.longValue("time") ?: return@forEach
                val day = days.getOrPut(dateOf(time)) { DailyAccumulator() }
                day.cost += cost
            }
        }

        val modelStats = models.mapNotNull { (model, acc) ->
            val totalTokens = acc.input + acc.output + acc.cacheRead
            if (totalTokens <= 0L && acc.requests <= 0L && acc.cost <= BigDecimal.ZERO) return@mapNotNull null
            ModelUsageStat(
                provider = "deepseek",
                model = model,
                requests = acc.requests,
                totalTokens = totalTokens,
                inputTokens = acc.input,
                outputTokens = acc.output,
                cacheReadTokens = acc.cacheRead,
                cacheWriteTokens = 0L,
                cost = acc.cost.roundMoney(),
            )
        }.sortedWith(compareByDescending<ModelUsageStat> { it.cost }.thenByDescending { it.totalTokens })

        val toolStats = tools.mapNotNull { (name, acc) ->
            if (acc.calls <= 0L && acc.cost <= BigDecimal.ZERO) return@mapNotNull null
            ToolUsageStat(name = name, calls = acc.calls, cost = acc.cost.roundMoney())
        }.sortedWith(compareByDescending<ToolUsageStat> { it.cost }.thenByDescending { it.calls })

        val toolCost = tools.values.fold(BigDecimal.ZERO) { sum, tool -> sum + tool.cost }.roundMoney()
        val modelCost = models.values.fold(BigDecimal.ZERO) { sum, model -> sum + model.cost }.roundMoney()
        val totalTokens = modelStats.sumOf { it.totalTokens }
        val totalRequests = modelStats.sumOf { it.requests }
        val totalCost = modelCost.add(toolCost).roundMoney()
        val toolCalls = tools.values.sumOf { it.calls }
        val topModel = modelStats.maxByOrNull { it.cost }?.model?.takeIf { totalCost > BigDecimal.ZERO }
            ?: modelStats.maxByOrNull { it.totalTokens }?.model

        val daily = buildList {
            var date = today.minusDays(29)
            while (date <= today) {
                val key = date.toString()
                val acc = days[key]
                add(
                    DailyUsagePoint(
                        date = key,
                        cost = (acc?.cost ?: BigDecimal.ZERO).roundMoney(),
                        tokens = acc?.tokens ?: 0L,
                        requests = acc?.requests ?: 0L,
                    ),
                )
                date = date.plusDays(1)
            }
        }

        return PlatformUsage(
            platform = Platform.DEEPSEEK,
            currency = currency,
            totalCost = totalCost,
            totalRequests = totalRequests,
            totalTokens = totalTokens,
            previousCost = null,
            changePercent = null,
            topModel = topModel,
            daily = daily,
            models = modelStats,
            rangeLabel = "近 30 天",
            tools = toolStats,
            toolCalls = toolCalls,
            toolCost = toolCost,
        )
    }

    private class ModelAccumulator {
        var requests: Long = 0L
        var input: Long = 0L
        var output: Long = 0L
        var cacheRead: Long = 0L
        var cost: BigDecimal = BigDecimal.ZERO
    }

    private class ToolAccumulator {
        var calls: Long = 0L
        var cost: BigDecimal = BigDecimal.ZERO
    }

    private class DailyAccumulator {
        var tokens: Long = 0L
        var requests: Long = 0L
        var toolCalls: Long = 0L
        var cost: BigDecimal = BigDecimal.ZERO
    }
}
