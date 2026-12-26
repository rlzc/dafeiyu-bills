package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import com.dafeiyu.bills.model.AccountHealth
import com.dafeiyu.bills.model.AccountOverview
import com.dafeiyu.bills.model.BillEntry
import com.dafeiyu.bills.model.BillKind
import com.dafeiyu.bills.model.DailyUsagePoint
import com.dafeiyu.bills.model.ModelUsageStat
import com.dafeiyu.bills.model.PlatformUsage
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.QuotaPeriod
import com.dafeiyu.bills.model.QuotaTier
import com.dafeiyu.bills.model.formatMoney
import com.dafeiyu.bills.session.StoredSession
import org.json.JSONObject
import java.math.BigDecimal
import kotlin.math.roundToInt

class OpenCodeFetcher(context: Context) {
    private val userAgent = WebSettings.getDefaultUserAgent(context.applicationContext)

    fun fetch(session: StoredSession): FetchedAccountData {
        val payload = JSONObject(session.payloadJson)
        val cookie = payload.optString("cookie")
        if (cookie.isBlank()) throw SessionExpiredException("OpenCode 登录会话为空")
        val sessionJson = runCatching { JSONObject(payload.optString("sessionJson")) }.getOrNull()
        val authSession = fetchSession(cookie, sessionJson)
        val user = authSession.optJSONObject("user")
        val orgId = payload.optString("orgId").ifBlank {
            authSession.optString("org_id").ifBlank { throw SessionExpiredException("未找到 OpenCode 工作区标识，请重新授权") }
        }
        val headers = baseHeaders(cookie, orgId)

        val orgContext = runCatching { getJson("/api/orgs/current", headers).unwrapData() }.getOrNull()
        val org = orgContext?.optJSONObject("org") ?: orgContext
        val roleRaw = orgContext?.optString("role").orEmpty()
        val planRaw = orgContext?.optString("plan").orEmpty()
        val hasGo = orgContext?.optBoolean("hasGoSubscription", false) == true || planRaw.let { it.isNotBlank() && it != "none" }

        val status = getJson("/api/billing/drawer/status?fresh=true", headers).unwrapData()
        val billing = status.optJSONObject("billing") ?: status.deepFindObject("billing") ?: JSONObject()
        val balanceMicro = billing.firstDecimal("balanceMicroCents", "availableMicroCents")
            ?: status.firstDecimal("balanceMicroCents", "availableMicroCents")
            ?: throw IllegalStateException("OpenCode 余额字段缺失")
        val balance = microCentsToDollars(balanceMicro)

        val budgets = status.optJSONObject("budgets")
        val workspaceBudget = budgets?.optJSONObject("workspace")
        val personalBudget = budgets?.optJSONObject("personal")
        val budget = workspaceBudget ?: personalBudget
        val budgetLimit = budget?.decimal("limitDollars")?.takeIf { it > BigDecimal.ZERO }
        val budgetSpent = budget?.decimal("spentDollars")

        val usageRoot = runCatching { getJson("/api/billing/drawer/usage", headers).unwrapData() }.getOrNull()
        val usage = usageRoot?.optJSONObject("workspace") ?: usageRoot?.optJSONObject("personal") ?: usageRoot
        val usageTotalMicro = usage?.decimal("totalCostMicroCents")
        val periodCost = usageTotalMicro?.let(::microCentsToDollars)
            ?: budgetSpent
            ?: BigDecimal.ZERO
        val dailyUsage = usage?.optJSONArray("daily")?.objects()?.mapNotNull { item ->
            val date = item.optString("date")
            val amount = item.decimal("totalCostMicroCents")?.let(::microCentsToDollars) ?: return@mapNotNull null
            date to amount
        }.orEmpty()

        val goJson = runCatching { getJson("/api/go/status?fresh=true", headers).unwrapData() }.getOrNull()
        val meters = goJson?.let { root ->
            val access = root.optJSONObject("access") ?: root.deepFindObject("access")
            access?.optJSONObject("meters")
        }
        fun parseQuotaTier(period: QuotaPeriod, key: String): QuotaTier? {
            val meter = meters?.optJSONObject(key) ?: return null
            val used = meter.decimal("usedMicroCents") ?: return null
            val limit = meter.decimal("limitMicroCents") ?: return null
            if (limit <= BigDecimal.ZERO) return null
            val fraction = used.divide(limit, 6, java.math.RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
            val fallbackReset = when (period) {
                QuotaPeriod.FIVE_HOUR -> "5 小时窗口结束时重置"
                QuotaPeriod.WEEKLY -> "周一 00:00 重置"
                QuotaPeriod.MONTHLY -> "账单周期结束时重置"
            }
            return QuotaTier(
                period = period,
                usedPercent = (fraction * 100f).roundToInt().coerceIn(0, 100),
                usedFraction = fraction,
                resetCaption = parseResetCaption(meter.optString("resetsAt"), fallbackReset),
            )
        }
        val quotaTiers = listOfNotNull(
            parseQuotaTier(QuotaPeriod.FIVE_HOUR, "fiveHour"),
            parseQuotaTier(QuotaPeriod.WEEKLY, "week"),
            parseQuotaTier(QuotaPeriod.MONTHLY, "month"),
        )
        val monthMeter = meters?.optJSONObject("month")
        val monthTier = quotaTiers.firstOrNull { it.period == QuotaPeriod.MONTHLY }
        val meterFraction = monthTier?.usedFraction
        val budgetFraction = if (budgetLimit != null) {
            val spent = budgetSpent ?: periodCost
            spent.divide(budgetLimit, 6, java.math.RoundingMode.HALF_UP).toFloat().coerceIn(0f, 1f)
        } else {
            null
        }
        val usageFraction = quotaTiers.maxOfOrNull { it.usedFraction } ?: meterFraction ?: budgetFraction ?: 0f

        val activityUsage = runCatching { getJson("/api/activity/usage?view=workspace", headers).unwrapData() }.getOrNull()
        val goActivity = runCatching { getJson("/api/activity/go", headers).unwrapData() }.getOrNull()

        fun parseDaily(array: org.json.JSONArray?): List<DailyUsagePoint> = array?.objects()?.mapNotNull { item ->
            val date = item.optString("date").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            DailyUsagePoint(
                date = date,
                cost = item.decimal("totalCostMicroCents")?.let(::microCentsToDollars) ?: BigDecimal.ZERO,
                tokens = item.longValue("totalTokens") ?: 0L,
                requests = item.longValue("totalRequests") ?: 0L,
            )
        }?.sortedBy { it.date }.orEmpty()

        val goDaily = parseDaily(goActivity?.optJSONArray("daily"))
        val activityDaily = parseDaily(activityUsage?.optJSONArray("daily"))
        val useGoActivity = goDaily.isNotEmpty()
        val goStartsAt = goActivity?.optString("startsAt")?.takeIf { it.isNotBlank() && it != "null" }
        val fromDate = (goDaily.firstOrNull()?.date ?: goActivity?.optString("startsAt").orEmpty()).take(10)
        val toDate = (goDaily.lastOrNull()?.date ?: activityUsage?.optString("asOf").orEmpty()).take(10)

        // 官方 Go 用量页用计费周期起点 startsAt 作为 since 查询模型明细，
        // 这样模型明细的 Token / 请求 / 费用合计才会和页头（/api/activity/go）一致。
        val modelsPath = if (useGoActivity && goStartsAt != null) {
            "/api/usage/models?go=true&since=" + java.net.URLEncoder.encode(goStartsAt, "UTF-8") + "&pageSize=100"
        } else {
            val params = mutableListOf<String>()
            if (useGoActivity) params += "go=true"
            if (fromDate.length == 10 && fromDate != "null") params += "from=$fromDate"
            if (toDate.length == 10 && toDate != "null") params += "to=$toDate"
            params += "pageSize=100"
            "/api/usage/models?" + params.joinToString("&")
        }
        val usageModelsRoot = runCatching { getJson(modelsPath, headers).unwrapData() }.getOrNull()
        val modelItems = mutableListOf<JSONObject>()
        usageModelsRoot?.optJSONArray("items")?.objects()?.let(modelItems::addAll)
        val pageCount = usageModelsRoot?.optJSONObject("pageInfo")?.optInt("pageCount", 1) ?: 1
        if (pageCount > 1) {
            val separator = if (modelsPath.contains("?")) "&" else "?"
            for (page in 2..minOf(pageCount, 20)) {
                runCatching { getJson("$modelsPath${separator}page=$page", headers).unwrapData() }.getOrNull()
                    ?.optJSONArray("items")?.objects()?.let(modelItems::addAll)
            }
        }

        val modelStats = modelItems.mapNotNull { item ->
            val model = item.optString("model").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val totalInput = item.longValue("totalInputTokens") ?: 0L
            val totalOutput = item.longValue("totalOutputTokens") ?: 0L
            val cacheRead = item.longValue("totalCacheReadTokens") ?: 0L
            val cacheWrite5m = item.longValue("totalCacheWrite5mTokens") ?: 0L
            val cacheWrite1h = item.longValue("totalCacheWrite1hTokens") ?: 0L
            val totalTokens = totalInput + totalOutput + cacheRead + cacheWrite5m + cacheWrite1h
            val requests = item.longValue("totalRequests") ?: 0L
            val cost = item.decimal("totalCostMicroCents")?.let(::microCentsToDollars) ?: BigDecimal.ZERO
            if (totalTokens <= 0L && requests <= 0L && cost <= BigDecimal.ZERO) return@mapNotNull null
            ModelUsageStat(
                provider = item.optString("provider"),
                model = model,
                requests = requests,
                totalTokens = totalTokens,
                inputTokens = totalInput,
                outputTokens = totalOutput,
                cacheReadTokens = cacheRead,
                cacheWriteTokens = cacheWrite5m + cacheWrite1h,
                cost = cost,
            )
        }.sortedWith(compareByDescending<ModelUsageStat> { it.cost }.thenByDescending { it.totalTokens })

        val dailyPoints = if (useGoActivity) goDaily else activityDaily
        val dailyCost = dailyPoints.fold(BigDecimal.ZERO) { acc, point -> acc + point.cost }
        val dailyTokens = dailyPoints.sumOf { it.tokens }
        val dailyRequests = dailyPoints.sumOf { it.requests }
        val modelCost = modelStats.fold(BigDecimal.ZERO) { acc, model -> acc + model.cost }
        val modelTokens = modelStats.sumOf { it.totalTokens }
        val modelRequests = modelStats.sumOf { it.requests }

        // 总览、Token 构成与模型明细使用同一份按模型统计，保证同屏数值一致；
        // 日趋势使用官方 activity/go 每日数据。
        val totalCost = when {
            modelCost > BigDecimal.ZERO -> modelCost.roundMoney()
            dailyCost > BigDecimal.ZERO -> dailyCost.roundMoney()
            else -> activityUsage?.decimal("totalCostMicroCents")?.let(::microCentsToDollars) ?: BigDecimal.ZERO
        }
        val totalTokens = when {
            modelTokens > 0L -> modelTokens
            dailyTokens > 0L -> dailyTokens
            else -> activityUsage?.longValue("totalTokens") ?: 0L
        }
        val totalRequests = when {
            modelRequests > 0L -> modelRequests
            dailyRequests > 0L -> dailyRequests
            else -> activityUsage?.longValue("totalRequests") ?: 0L
        }
        val goTopModel = goActivity?.optJSONArray("models")?.objects()
            ?.maxByOrNull { it.longValue("totalRequests") ?: 0L }
            ?.optString("model")
            ?.takeIf { it.isNotBlank() }
        val topModelFromUsage = activityUsage?.optJSONObject("topModel")?.optString("model")?.takeIf { it.isNotBlank() }
        val topModel = modelStats.maxByOrNull { it.cost }?.model ?: modelStats.firstOrNull()?.model ?: goTopModel ?: topModelFromUsage
        // 三个用量接口全部请求失败时不要伪造 0 数据，返回 null 让界面提示“用量尚未同步”。
        val platformUsage = if (usageModelsRoot == null && goActivity == null && activityUsage == null) {
            null
        } else {
            PlatformUsage(
                platform = Platform.OPENCODE,
                currency = Currency.USD,
                totalCost = totalCost,
                totalRequests = totalRequests,
                totalTokens = totalTokens,
                previousCost = null,
                changePercent = null,
                topModel = topModel,
                daily = dailyPoints,
                models = modelStats,
                rangeLabel = if (useGoActivity) "本期 Go 周期" else null,
            )
        }

        val name = firstNonBlank(
            org?.optString("name"),
            user?.optString("name"),
            user?.optString("email"),
            session.accountName,
            "OpenCode 工作区",
        )
        val role = when (roleRaw.lowercase()) {
            "owner" -> "Owner"
            "admin" -> "Admin"
            "member" -> "Member"
            else -> roleRaw.ifBlank { "OpenCode" }
        }
        val plan = formatPlan(planRaw, hasGo)
        val quotaCaption = when {
            quotaTiers.isNotEmpty() -> "三档额度实时同步"
            budgetLimit != null && budgetSpent != null -> "预算已用 ${(usageFraction * 100).toInt()}%"
            periodCost > BigDecimal.ZERO -> "本期消费 ${formatMoney(periodCost, Currency.USD)}"
            else -> "暂无额度数据"
        }
        val resetRaw = monthMeter?.optString("resetsAt")?.takeIf { it.isNotBlank() && it != "null" }
            ?: usage?.optString("endsAt")?.takeIf { it.isNotBlank() && it != "null" }
        val resetCaption = when {
            resetRaw != null -> parseResetCaption(resetRaw, "本周期结束时重置")
            budgetLimit != null -> "每月 1 日重置"
            else -> "余额长期有效"
        }
        val health = when {
            balance <= BigDecimal.ZERO -> AccountHealth.ATTENTION
            usageFraction >= 0.9f -> AccountHealth.WATCH
            else -> AccountHealth.HEALTHY
        }
        val account = AccountOverview(
            id = session.id,
            platform = Platform.OPENCODE,
            name = name,
            role = role,
            balance = balance,
            currency = Currency.USD,
            plan = plan,
            usageFraction = usageFraction,
            quotaCaption = quotaCaption,
            resetCaption = resetCaption,
            health = health,
            quotaTiers = quotaTiers,
        )
        val bills = buildList {
            addAll(runCatching { fetchLedger(session.id, headers) }.getOrDefault(emptyList()))
            addAll(runCatching { fetchInvoices(session.id, headers) }.getOrDefault(emptyList()))
            addAll(runCatching { fetchCreditInvoices(session.id, headers) }.getOrDefault(emptyList()))
        }.distinctBy { it.id }
        return FetchedAccountData(
            account = account,
            periodCost = periodCost,
            budgetLimit = budgetLimit,
            budgetSpent = budgetSpent ?: if (budgetLimit != null) periodCost else null,
            dailyUsage = dailyUsage,
            usage = platformUsage,
            bills = bills,
        )
    }

    private fun fetchLedger(sessionId: String, headers: Map<String, String>): List<BillEntry> {
        val items = getObjects("/api/billing/ledger", headers, "ledger", "entries", "items")
        return items.mapIndexedNotNull { index, item ->
            val rawType = item.optString("entryType").ifBlank { item.optString("entry_type") }
            val amountMicroCents = item.firstDecimal("amountMicroCents", "amount_micro_cents")
                ?: return@mapIndexedNotNull null
            val amount = microCentsToDollars(amountMicroCents)
            if (amount.compareTo(BigDecimal.ZERO) == 0) return@mapIndexedNotNull null
            val timestamp = item.epochMillis("createdAt", "created_at")
            val entryId = item.optString("id").ifBlank { "$index-${timestamp ?: 0L}" }
            val (title, kind) = ledgerDisplay(rawType)
            BillEntry(
                id = "oc-$sessionId-ledger-$entryId",
                platform = Platform.OPENCODE,
                title = title,
                detail = "额度流水",
                dateLabel = formatDateLabel(timestamp).ifBlank { parseDateLabel(item.optString("createdAt")) },
                amount = amount,
                currency = parseCurrency(item.optString("currency"), Currency.USD),
                kind = kind,
                sortTimestamp = timestamp ?: 0L,
            )
        }
    }

    private fun fetchInvoices(sessionId: String, headers: Map<String, String>): List<BillEntry> {
        val items = getObjects("/api/billing/invoices", headers, "invoices", "items")
        return items.mapIndexedNotNull { index, item ->
            val id = item.optString("id")
            val status = item.optString("status").lowercase()
            if (status == "draft") return@mapIndexedNotNull null
            val totalMicroCents = item.firstDecimal("totalMicroCents", "total_micro_cents")
                ?: return@mapIndexedNotNull null
            val amount = microCentsToDollars(totalMicroCents)
            if (amount <= BigDecimal.ZERO) return@mapIndexedNotNull null
            val timestamp = item.epochMillis("paidAt", "issuedAt", "createdAt", "periodEnd", "periodStart")
            val period = invoicePeriodLabel(
                item.optString("periodStart"),
                item.optString("periodEnd"),
            )
            val detail = listOfNotNull(invoiceStatusLabel(status), period)
                .joinToString(" · ")
                .ifBlank { "账单发票" }
            BillEntry(
                id = "oc-$sessionId-invoice-${id.ifBlank { "$index-${timestamp ?: 0L}" }}",
                platform = Platform.OPENCODE,
                title = invoiceTitle(item.optString("purpose")),
                detail = detail,
                dateLabel = formatDateLabel(timestamp).ifBlank { parseDateLabel(item.optString("periodEnd")) },
                amount = amount,
                currency = parseCurrency(item.optString("currency"), Currency.USD),
                kind = BillKind.INVOICE,
                sortTimestamp = timestamp ?: 0L,
            )
        }
    }

    private fun fetchCreditInvoices(sessionId: String, headers: Map<String, String>): List<BillEntry> {
        val items = getObjects(
            "/api/billing/credit-invoices",
            headers,
            "creditInvoices",
            "credit_invoices",
            "invoices",
            "items",
        )
        return items.mapIndexedNotNull { index, item ->
            val id = item.optString("id")
            val amountMinor = item.firstDecimal("amountMinor", "amount_minor")
                ?: return@mapIndexedNotNull null
            val amount = minorUnitsToAmount(amountMinor)
            if (amount <= BigDecimal.ZERO) return@mapIndexedNotNull null
            val status = item.optString("status").lowercase()
            val timestamp = item.epochMillis("paidAt", "createdAt")
                ?: item.optJSONObject("refund")?.epochMillis("refundedAt")
            val number = item.optString("number").takeIf { it.isNotBlank() && it != "null" }
            val card = item.optJSONObject("card")?.let { card ->
                val brand = card.optString("brand").ifBlank { "银行卡" }
                val last4 = card.optString("last4")
                if (last4.isNotBlank()) "$brand ••$last4" else brand
            }
            val detail = listOfNotNull(
                when (status) {
                    "paid" -> "已支付"
                    "refunded" -> "已退款"
                    else -> status.takeIf { it.isNotBlank() }
                },
                number?.let { "No.$it" },
                card,
            ).joinToString(" · ").ifBlank { "账单记录" }
            BillEntry(
                id = "oc-$sessionId-credit-${id.ifBlank { "$index-${timestamp ?: 0L}" }}",
                platform = Platform.OPENCODE,
                title = creditInvoiceTitle(item.optString("attemptType"), item.optString("document")),
                detail = detail,
                dateLabel = formatDateLabel(timestamp).ifBlank { "—" },
                amount = amount,
                currency = parseCurrency(item.optString("currency"), Currency.USD),
                kind = BillKind.INVOICE,
                sortTimestamp = timestamp ?: 0L,
            )
        }
    }

    private fun ledgerDisplay(entryType: String): Pair<String, BillKind> = when (entryType) {
        "credit_purchase" -> "额度充值" to BillKind.TOP_UP
        "usage_debit" -> "用量扣费" to BillKind.USAGE
        "invoice_payment" -> "发票支付" to BillKind.ADJUSTMENT
        "invoice_discount" -> "发票折扣" to BillKind.ADJUSTMENT
        "inference_prepayment_applied" -> "预付额度抵扣" to BillKind.ADJUSTMENT
        "promotion_grant" -> "活动赠金" to BillKind.ADJUSTMENT
        "migration_opening_balance" -> "期初余额" to BillKind.ADJUSTMENT
        "refund" -> "额度退款" to BillKind.REFUND
        "prepaid_overshoot_credit" -> "用量调整" to BillKind.ADJUSTMENT
        "go_payment" -> "Go 订阅支付" to BillKind.SUBSCRIPTION
        "go_payment_refund" -> "Go 订阅退款" to BillKind.REFUND
        "box_payment" -> "Box 订阅支付" to BillKind.SUBSCRIPTION
        "box_payment_refund" -> "Box 订阅退款" to BillKind.REFUND
        "batch_hold" -> "批量预留" to BillKind.ADJUSTMENT
        "video_hold" -> "视频预留" to BillKind.ADJUSTMENT
        else -> entryType.replace('_', ' ').ifBlank { "额度变动" } to BillKind.ADJUSTMENT
    }

    private fun invoiceTitle(purpose: String): String = when (purpose.lowercase()) {
        "go" -> "Go 订阅发票"
        "go-plus", "go_plus" -> "Go Plus 订阅发票"
        "go-teams", "go_teams" -> "Go Teams 订阅发票"
        "go-teams-member", "go_teams_member" -> "Go Teams 成员发票"
        "usage" -> "用量账单发票"
        else -> "账单发票"
    }

    private fun creditInvoiceTitle(attemptType: String, document: String): String {
        val receipt = document.equals("receipt", ignoreCase = true)
        val label = when {
            attemptType.startsWith("credit_purchase") || attemptType.startsWith("auto_recharge") -> "充值"
            attemptType.startsWith("go_") -> "订阅"
            attemptType.startsWith("box_") -> "Box 订阅"
            else -> "账单"
        }
        return if (receipt) "${label}收据" else "${label}发票"
    }

    private fun invoiceStatusLabel(status: String): String? = when (status.lowercase()) {
        "paid" -> "已支付"
        "open" -> "待支付"
        "void" -> "已作废"
        "building" -> "生成中"
        "draft" -> null
        else -> status.takeIf { it.isNotBlank() }
    }

    private fun invoicePeriodLabel(start: String?, end: String?): String? {
        val startLabel = parseDateLabel(start)
        val endLabel = parseDateLabel(end)
        return when {
            startLabel.isNotBlank() && endLabel.isNotBlank() -> "$startLabel–$endLabel"
            endLabel.isNotBlank() -> endLabel
            startLabel.isNotBlank() -> startLabel
            else -> null
        }
    }

    private fun fetchSession(cookie: String, saved: JSONObject?): JSONObject {
        val response = NativeHttp.get(
            "https://opencode.ai/console/auth/session",
            mapOf(
                "Cookie" to cookie,
                "User-Agent" to userAgent,
                "Referer" to "https://opencode.ai/console",
            ),
        )
        if (response.code in 300..399 || response.code == 401 || response.code == 403) {
            throw SessionExpiredException("OpenCode 登录已失效，请重新授权")
        }
        if (response.code !in 200..299) throw IllegalStateException("OpenCode 会话检查失败（${response.code}）")
        if (!response.contentType.contains("json", ignoreCase = true)) {
            throw SessionExpiredException("OpenCode 登录已失效，请重新授权")
        }
        val fresh = runCatching { JSONObject(response.body) }.getOrNull()
            ?: throw IllegalStateException("OpenCode 会话返回格式异常")
        if (fresh.optString("org_id").isNotBlank()) return fresh
        if (saved != null && !fresh.has("user")) return saved
        return fresh
    }

    private fun getBody(path: String, headers: Map<String, String>): String {
        val response = NativeHttp.get("https://opencode.ai/console$path", headers)
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            throw SessionExpiredException("OpenCode 登录已失效或没有权限（${response.code}）")
        }
        if (response.code !in 200..299) throw IllegalStateException("OpenCode 请求失败：$path（${response.code}）")
        return response.body
    }

    private fun getJson(path: String, headers: Map<String, String>): JSONObject =
        runCatching { JSONObject(getBody(path, headers)) }.getOrElse {
            throw IllegalStateException("OpenCode 返回了非 JSON 数据：$path")
        }

    private fun getObjects(path: String, headers: Map<String, String>, vararg keys: String): List<JSONObject> =
        parseObjectsFromJsonBody(getBody(path, headers), *keys)

    private fun baseHeaders(cookie: String, orgId: String): Map<String, String> = mapOf(
        "Cookie" to cookie,
        "x-org-id" to orgId,
        "User-Agent" to userAgent,
        "Referer" to "https://opencode.ai/console/",
        "Origin" to "https://opencode.ai",
        "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
    )

    private fun formatPlan(raw: String, hasGo: Boolean): String = when (raw.lowercase()) {
        "go" -> "Go"
        "go-plus", "go_plus" -> "Go Plus"
        "go-teams", "go_teams" -> "Go Teams"
        "go-teams-member", "go_teams_member" -> "Go Teams 成员"
        "none", "" -> if (hasGo) "Go 订阅" else "按量付费"
        else -> raw
    }

    private fun firstNonBlank(vararg values: String?): String =
        values.firstOrNull { !it.isNullOrBlank() && it != "null" } ?: ""

}
