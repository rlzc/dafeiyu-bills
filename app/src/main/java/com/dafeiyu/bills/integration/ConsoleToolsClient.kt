package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.session.StoredSession
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URLEncoder
import java.util.UUID

data class OpenCodeAutoRecharge(
    val enabled: Boolean,
    val thresholdDollars: Int?,
    val rechargeAmountDollars: Int?,
    val failureReason: String?,
)

data class AutoRechargeUpdate(
    val enabled: Boolean,
    val thresholdDollars: Int,
    val rechargeAmountDollars: Int,
)

data class DeepSeekApiKey(
    val id: String,
    val maskedKey: String,
    val name: String,
    val trackingId: String?,
    val keyType: String,
    val isExp: Boolean,
    val createdAtSeconds: Long?,
    val lastUsedSeconds: Long?,
    val projectName: String?,
) {
    val isBuiltInHarness: Boolean get() = keyType.equals("DSH", ignoreCase = true)
}

data class DeepSeekApiKeyQuota(
    val used: Int?,
    val limit: Int?,
)

data class DeepSeekApiKeyList(
    val keys: List<DeepSeekApiKey>,
    val quota: DeepSeekApiKeyQuota?,
)

data class CreatedDeepSeekApiKey(
    val key: DeepSeekApiKey,
    val secret: String,
)

data class OpenCodePaymentMethod(
    val id: String,
    val kind: String,
    val gateway: String,
    val brand: String?,
    val last4: String?,
    val cardExpMonth: Int?,
    val cardExpYear: Int?,
    val isDefault: Boolean,
    val supportsOffSession: Boolean,
    val mandateStatus: String?,
) {
    val displayName: String
        get() {
            val label = brand?.takeIf { it.isNotBlank() } ?: when (kind.lowercase()) {
                "card" -> "银行卡"
                "alipay" -> "支付宝"
                "wechat_pay" -> "微信支付"
                "upi" -> "UPI"
                "link" -> "Link"
                "pix" -> "Pix"
                "crypto" -> "加密货币"
                "credit" -> "额度"
                "bank_transfer" -> "银行转账"
                else -> "支付方式"
            }
            return if (!last4.isNullOrBlank()) "$label •••• $last4" else label
        }
}

data class OpenCodeCreditRefundPreview(
    val mode: String,
    val attemptId: String?,
    val amountMinor: BigDecimal?,
    val currency: Currency,
    val autoRecharge: Boolean,
) {
    val directRefundEligible: Boolean get() = mode.equals("eligible", ignoreCase = true) && !attemptId.isNullOrBlank()
    val refundableAmount: BigDecimal? get() = amountMinor?.let(::minorUnitsToAmount)
}

data class OpenCodeCreditRefundResult(
    val outcome: String,
    val amountMinor: BigDecimal?,
    val currency: Currency,
    val pending: Boolean,
    val autoRechargeDisabled: Boolean,
    val email: String?,
) {
    val refundedAmount: BigDecimal? get() = amountMinor?.let(::minorUnitsToAmount)
}

data class DeepSeekBalanceAlertRule(
    val enabled: Boolean,
    val bound: String,
)

data class DeepSeekBalanceAlerts(
    val cny: DeepSeekBalanceAlertRule,
    val usd: DeepSeekBalanceAlertRule,
)

data class DeepSeekFapiaoQuota(
    val totalAmount: BigDecimal,
    val issuedAmount: BigDecimal,
    val availableAmount: BigDecimal,
    val consumedSum: BigDecimal,
    val paidSum: BigDecimal,
    val minAmount: BigDecimal,
)

data class DeepSeekFapiaoRecord(
    val id: String,
    val amount: BigDecimal,
    val currency: Currency,
    val title: String,
    val incomeType: String,
    val fapiaoType: String,
    val status: String,
    val specialStatus: String?,
    val issuedAtSeconds: Long?,
    val insertedAtSeconds: Long?,
    val serialNo: String?,
    val downloadUrl: String?,
)

data class DeepSeekFapiaoApplyRequest(
    val incomeType: String,
    val amount: String,
    val email: String,
    val fapiaoType: String,
    val titleType: String,
    val title: String?,
    val creditNo: String?,
    val remarks: String,
)

data class DeepSeekRefundQuota(
    val currency: Currency,
    val refundableAmount: BigDecimal,
    val refundable: Boolean,
    val topupBalance: BigDecimal,
    val fapiaoOccupiedAmount: BigDecimal,
)

data class DeepSeekRefundRecord(
    val id: String,
    val expectAmount: BigDecimal,
    val actualAmount: BigDecimal?,
    val currency: Currency,
    val status: String,
    val insertedAtSeconds: Long?,
    val updatedAtSeconds: Long?,
)

data class DeepSeekProject(
    val id: String,
    val type: String,
    val status: String,
    val name: String,
    val description: String,
    val createdAtSeconds: Long?,
    val apiKeyCount: Int,
    val hasMonthlyLimit: Boolean,
    val budgets: Map<String, Pair<BigDecimal, BigDecimal>>,
) {
    val editableName: Boolean get() = type.equals("CUSTOM", ignoreCase = true)
    val isActive: Boolean get() = status.equals("ACTIVE", ignoreCase = true)
}

data class DeepSeekProjectList(
    val projects: List<DeepSeekProject>,
    val projectCount: Int,
    val projectLimit: Int,
)

class ApiActionException(message: String) : IllegalStateException(message)

class OpenCodeConsoleClient(context: Context) {
    private val userAgent = WebSettings.getDefaultUserAgent(context.applicationContext)

    fun fetchAutoRecharge(session: StoredSession): OpenCodeAutoRecharge {
        val headers = resolveHeaders(session)
        val response = openCodeRequest("/api/billing/auto-recharge", headers, "GET", null)
        return parseAutoRecharge(response)
    }

    fun updateAutoRecharge(session: StoredSession, update: AutoRechargeUpdate): OpenCodeAutoRecharge {
        validateAutoRecharge(update)
        val headers = resolveHeaders(session)
        val payload = JSONObject()
            .put("enabled", update.enabled)
            .put("thresholdDollars", update.thresholdDollars)
            .put("rechargeAmountDollars", update.rechargeAmountDollars)
        val response = openCodeRequest("/api/billing/auto-recharge", headers, "PUT", payload)
        return parseAutoRecharge(response)
    }

    fun fetchPaymentMethods(session: StoredSession): List<OpenCodePaymentMethod> {
        val headers = resolveHeaders(session)
        val raw = openCodeRaw("/api/billing/payment-methods", headers, "GET", null)
        return parseObjectsFromJsonBody(raw, "paymentMethods", "items").mapNotNull(::parsePaymentMethod)
    }

    fun setDefaultPaymentMethod(session: StoredSession, paymentMethodId: String): List<OpenCodePaymentMethod> {
        val headers = resolveHeaders(session)
        val payload = JSONObject().put("paymentMethodId", paymentMethodId)
        val raw = openCodeRaw("/api/billing/payment-methods/default", headers, "PUT", payload)
        return parseObjectsFromJsonBody(raw, "paymentMethods", "items").mapNotNull(::parsePaymentMethod)
    }

    fun removePaymentMethod(session: StoredSession, paymentMethodId: String): List<OpenCodePaymentMethod> {
        val headers = resolveHeaders(session)
        val encoded = URLEncoder.encode(paymentMethodId, Charsets.UTF_8.name())
        val raw = openCodeRaw("/api/billing/payment-methods/$encoded", headers, "DELETE", null)
        return runCatching {
            parseObjectsFromJsonBody(raw, "paymentMethods", "items").mapNotNull(::parsePaymentMethod)
        }.getOrDefault(emptyList())
    }

    fun fetchCreditRefundPreview(session: StoredSession): OpenCodeCreditRefundPreview {
        val headers = resolveHeaders(session)
        val response = openCodeRequest("/api/billing/credits/refund", headers, "GET", null)
        val root = response.unwrapData()
        val mode = root.optString("mode").ifBlank { "none" }
        val attemptId = root.optString("attemptId")
            .ifBlank { root.optString("attempt_id") }
            .takeIf { it.isNotBlank() && it != "null" }
        val amountMinor = root.firstDecimal("amountMinor", "amount_minor")
        val currency = parseCurrency(root.optString("currency"), Currency.USD)
        return OpenCodeCreditRefundPreview(
            mode = mode,
            attemptId = attemptId,
            amountMinor = amountMinor,
            currency = currency,
            autoRecharge = root.optBoolean("autoRecharge", root.optBoolean("auto_recharge", false)),
        )
    }

    fun requestCreditRefund(session: StoredSession): OpenCodeCreditRefundResult {
        val preview = fetchCreditRefundPreview(session)
        if (!preview.directRefundEligible) {
            throw ApiActionException(openCodeRefundModeMessage(preview.mode))
        }
        val headers = resolveHeaders(session)
        val payload = JSONObject()
            .put("attemptId", preview.attemptId)
            .put("key", UUID.randomUUID().toString())
            .put("mode", "refund")
        val response = openCodeRequest("/api/billing/credits/refund", headers, "POST", payload)
        val root = response.unwrapData()
        val currency = parseCurrency(root.optString("currency"), preview.currency)
        return OpenCodeCreditRefundResult(
            outcome = root.optString("outcome").ifBlank { "unconfirmed" },
            amountMinor = root.firstDecimal("amountMinor", "amount_minor") ?: preview.amountMinor,
            currency = currency,
            pending = root.optBoolean("pending", false),
            autoRechargeDisabled = root.optBoolean("autoRechargeDisabled", root.optBoolean("auto_recharge_disabled", false)),
            email = root.optString("email").takeIf { it.isNotBlank() && it != "null" },
        )
    }

    fun billingPageUrl(session: StoredSession): String {
        val payload = JSONObject(session.payloadJson)
        val orgId = payload.optString("orgId").trim()
        return if (orgId.isNotBlank()) {
            "https://opencode.ai/console/${URLEncoder.encode(orgId, Charsets.UTF_8.name())}/billing"
        } else {
            "https://opencode.ai/console/billing"
        }
    }

    fun apiKeysPageUrl(session: StoredSession): String {
        val payload = JSONObject(session.payloadJson)
        val orgId = payload.optString("orgId").trim()
        return if (orgId.isNotBlank()) {
            "https://opencode.ai/console/${URLEncoder.encode(orgId, Charsets.UTF_8.name())}/api/keys"
        } else {
            "https://opencode.ai/console/api/keys"
        }
    }

    private fun resolveHeaders(session: StoredSession): Map<String, String> {
        val payload = JSONObject(session.payloadJson)
        val cookie = payload.optString("cookie").trim()
        if (cookie.isBlank()) throw SessionExpiredException("OpenCode 登录会话为空")
        val savedSession = runCatching { JSONObject(payload.optString("sessionJson")) }.getOrNull()
        val fresh = fetchSession(cookie, savedSession)
        val orgId = payload.optString("orgId").ifBlank { fresh.optString("org_id") }.trim()
        if (orgId.isBlank()) throw SessionExpiredException("未找到 OpenCode 工作区标识，请重新授权")
        return mapOf(
            "Cookie" to cookie,
            "x-org-id" to orgId,
            "User-Agent" to userAgent,
            "Referer" to "https://opencode.ai/console/",
            "Origin" to "https://opencode.ai",
            "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
        )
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

    private fun openCodeRequest(
        path: String,
        headers: Map<String, String>,
        method: String,
        payload: JSONObject?,
    ): JSONObject {
        val raw = openCodeRaw(path, headers, method, payload)
        return runCatching { JSONObject(raw) }.getOrElse {
            throw IllegalStateException("OpenCode 返回了非 JSON 数据")
        }
    }

    private fun openCodeRaw(
        path: String,
        headers: Map<String, String>,
        method: String,
        payload: JSONObject?,
    ): String {
        val url = "https://opencode.ai/console$path"
        val response = when (method) {
            "GET" -> NativeHttp.get(url, headers)
            "PUT" -> NativeHttp.putJson(url, headers, payload?.toString().orEmpty())
            "POST" -> NativeHttp.postJson(url, headers, payload?.toString().orEmpty())
            "DELETE" -> NativeHttp.delete(url, headers)
            else -> throw IllegalArgumentException("不支持的请求方式：$method")
        }
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            throw SessionExpiredException("OpenCode 登录已失效或没有权限（${response.code}）")
        }
        if (response.code !in 200..299) {
            val message = parseErrorMessage(response.body)
            throw ApiActionException(message ?: "OpenCode 操作失败（HTTP ${response.code}）")
        }
        return response.body.trim()
    }

    private fun parsePaymentMethod(item: JSONObject): OpenCodePaymentMethod? {
        val id = item.stringOrEmpty("id")
        if (id.isBlank()) return null
        return OpenCodePaymentMethod(
            id = id,
            kind = item.stringOrEmpty("kind").ifBlank { "card" },
            gateway = item.stringOrEmpty("gateway").ifBlank { "stripe" },
            brand = item.stringOrEmpty("brand").takeIf { it.isNotBlank() },
            last4 = item.stringOrEmpty("last4").takeIf { it.isNotBlank() },
            cardExpMonth = item.intValue("cardExpMonth") ?: item.intValue("card_exp_month"),
            cardExpYear = item.intValue("cardExpYear") ?: item.intValue("card_exp_year"),
            isDefault = item.optBoolean("isDefault", item.optBoolean("is_default", false)),
            supportsOffSession = item.optBoolean("supportsOffSession", item.optBoolean("supports_off_session", false)),
            mandateStatus = item.stringOrEmpty("mandateStatus")
                .ifBlank { item.stringOrEmpty("mandate_status") }
                .takeIf { it.isNotBlank() },
        )
    }

    private fun openCodeRefundModeMessage(mode: String): String = when (mode.lowercase()) {
        "none" -> "当前没有可直接退款的充值记录"
        "pending" -> "已有退款正在处理中"
        "unconfirmed" -> "上一笔退款结果尚未确认"
        "support_request" -> "当前额度不能直接退款，请前往账单页提交人工退款申请"
        else -> "当前额度暂不支持直接退款"
    }

    private fun parseAutoRecharge(response: JSONObject): OpenCodeAutoRecharge {
        val root = response.unwrapData()
        val config = root.optJSONObject("autoRecharge")
            ?: root.optJSONObject("auto_recharge")
            ?: root
        val enabled = config.optBoolean("enabled", false)
        val threshold = config.firstDecimal("thresholdDollars", "threshold_dollars")?.toInt()
        val amount = config.firstDecimal("rechargeAmountDollars", "recharge_amount_dollars")?.toInt()
        val failure = config.optString("failureReason")
            .ifBlank { config.optString("failure_reason") }
            .takeIf { it.isNotBlank() && it != "null" }
        return OpenCodeAutoRecharge(
            enabled = enabled,
            thresholdDollars = threshold,
            rechargeAmountDollars = amount,
            failureReason = failure,
        )
    }

    private fun parseErrorMessage(body: String): String? {
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val direct = json.optString("message").ifBlank { json.optString("error") }
        if (direct.isNotBlank()) return direct.take(160)
        val data = json.optJSONObject("data")
        val nested = data?.optString("biz_msg").orEmpty().ifBlank { data?.optString("message").orEmpty() }
        return nested.takeIf { it.isNotBlank() }?.take(160)
    }

    private fun validateAutoRecharge(update: AutoRechargeUpdate) {
        if (update.thresholdDollars !in 1..10_000) {
            throw IllegalArgumentException("触发余额需为 1–10000 的整数")
        }
        if (update.rechargeAmountDollars !in 5..10_000) {
            throw IllegalArgumentException("单次充值金额需为 5–10000 的整数")
        }
        if (update.rechargeAmountDollars < update.thresholdDollars) {
            throw IllegalArgumentException("单次充值金额不能低于触发余额")
        }
    }
}

class DeepSeekApiKeyClient(context: Context) {
    private val userAgent = WebSettings.getDefaultUserAgent(context.applicationContext)

    fun list(session: StoredSession): DeepSeekApiKeyList {
        val data = request("/api/v0/users/get_api_keys", session, "GET", null)
        val biz = data.optJSONObject("biz_data") ?: data
        val keys = biz.optJSONArray("api_keys")?.objects().orEmpty().mapNotNull { item ->
            parseKey(item)
        }
        val quota = biz.optJSONObject("key_quota")?.let { quotaObject ->
            val total = quotaObject.optJSONObject("total")
            val used = total?.intValue("used") ?: quotaObject.intValue("used")
            val limit = total?.intValue("limit") ?: quotaObject.intValue("limit")
            if (used == null && limit == null) null else DeepSeekApiKeyQuota(used, limit)
        }
        return DeepSeekApiKeyList(keys = keys, quota = quota)
    }

    fun create(session: StoredSession, name: String): CreatedDeepSeekApiKey {
        val cleanName = validateName(name)
        val payload = JSONObject()
            .put("action", "create")
            .put("name", cleanName)
            .put("redacted_key", JSONObject.NULL)
            .put("created_at", JSONObject.NULL)
            .put("tracking_id", JSONObject.NULL)
            .put("is_exp", false)
        val data = request("/api/v0/users/edit_api_keys", session, "POST", payload)
        val biz = data.optJSONObject("biz_data") ?: data
        val keyObject = biz.optJSONObject("api_key")
            ?: throw ApiActionException("创建成功但服务端未返回 API Key")
        val secret = keyObject.optString("sensitive_id").trim()
        if (secret.isBlank()) throw ApiActionException("创建成功但服务端未返回一次性密钥")
        val parsed = parseKey(keyObject, fallbackName = cleanName)
            ?: throw ApiActionException("创建成功但无法解析 API Key")
        return CreatedDeepSeekApiKey(
            key = parsed.copy(id = "", maskedKey = maskKey(secret)),
            secret = secret,
        )
    }

    fun rename(session: StoredSession, key: DeepSeekApiKey, newName: String) {
        if (key.isBuiltInHarness) throw ApiActionException("Harness 内置 Key 不支持重命名")
        val cleanName = validateName(newName)
        val payload = JSONObject()
            .put("action", "update")
            .put("name", cleanName)
            .put("redacted_key", key.id)
            .put("created_at", key.createdAtSeconds ?: JSONObject.NULL)
            .put("tracking_id", key.trackingId ?: JSONObject.NULL)
        request("/api/v0/users/edit_api_keys", session, "POST", payload)
    }

    fun delete(session: StoredSession, key: DeepSeekApiKey) {
        if (key.isBuiltInHarness) throw ApiActionException("Harness 内置 Key 不支持删除")
        if (key.id.isBlank()) throw ApiActionException("缺少 API Key 标识，请刷新后重试")
        val payload = JSONObject()
            .put("action", "delete")
            .put("name", JSONObject.NULL)
            .put("redacted_key", key.id)
            .put("created_at", key.createdAtSeconds ?: JSONObject.NULL)
            .put("tracking_id", key.trackingId ?: JSONObject.NULL)
        request("/api/v0/users/edit_api_keys", session, "POST", payload)
    }

    fun fetchBalanceAlerts(session: StoredSession): DeepSeekBalanceAlerts {
        val data = request("/api/v0/users/get_user_summary", session, "GET", null)
        val biz = data.optJSONObject("biz_data") ?: data
        val alert = biz.optJSONObject("balance_alert") ?: JSONObject()
        fun parseRule(code: String, defaultMin: Int): DeepSeekBalanceAlertRule {
            val obj = alert.optJSONObject(code) ?: return DeepSeekBalanceAlertRule(false, defaultMin.toString())
            val raw = obj.optString("alert_bound").trim()
            return DeepSeekBalanceAlertRule(
                enabled = obj.optBoolean("enabled", false),
                bound = raw.takeIf { it.isNotBlank() && it != "null" } ?: defaultMin.toString(),
            )
        }
        return DeepSeekBalanceAlerts(
            cny = parseRule("CNY", 1),
            usd = parseRule("USD", 2),
        )
    }

    fun updateBalanceAlerts(session: StoredSession, alerts: DeepSeekBalanceAlerts) {
        val cny = validateAlertRule("人民币", alerts.cny, 1, 100_000)
        val usd = validateAlertRule("美元", alerts.usd, 2, 20_000)
        val payload = JSONObject()
            .put("CNY", JSONObject().put("enabled", alerts.cny.enabled).put("alert_bound", cny))
            .put("USD", JSONObject().put("enabled", alerts.usd.enabled).put("alert_bound", usd))
        request("/api/v0/users/set_alert_bound", session, "POST", payload, ::deepSeekAlertError)
    }

    fun fetchFapiaoQuota(session: StoredSession, incomeType: String): DeepSeekFapiaoQuota {
        val cleanType = validateIncomeType(incomeType)
        val data = request(
            "/api/v0/fapiao/available_amount?income_type=${URLEncoder.encode(cleanType, Charsets.UTF_8.name())}",
            session,
            "GET",
            null,
            ::deepSeekFapiaoError,
        )
        val biz = data.optJSONObject("biz_data") ?: data
        return DeepSeekFapiaoQuota(
            totalAmount = biz.decimal("total_amount") ?: BigDecimal.ZERO,
            issuedAmount = biz.decimal("issued_amount") ?: BigDecimal.ZERO,
            availableAmount = biz.decimal("available_amount") ?: BigDecimal.ZERO,
            consumedSum = biz.decimal("consumed_sum") ?: BigDecimal.ZERO,
            paidSum = biz.decimal("paid_sum") ?: BigDecimal.ZERO,
            minAmount = biz.decimal("min_amount") ?: BigDecimal("0.01"),
        )
    }

    fun listFapiaoHistory(session: StoredSession): List<DeepSeekFapiaoRecord> {
        val data = request("/api/v0/fapiao/history", session, "GET", null, ::deepSeekFapiaoError)
        val biz = data.optJSONObject("biz_data") ?: data
        return biz.optJSONArray("history")?.objects().orEmpty().mapNotNull { item ->
            val id = item.stringOrEmpty("id")
            val amount = item.decimal("amount") ?: return@mapNotNull null
            if (id.isBlank()) return@mapNotNull null
            DeepSeekFapiaoRecord(
                id = id,
                amount = amount,
                currency = Currency.CNY,
                title = item.stringOrEmpty("title").ifBlank { "个人" },
                incomeType = item.stringOrEmpty("income_type").ifBlank { "TOPUP" },
                fapiaoType = item.stringOrEmpty("fapiao_type").ifBlank { "ORDINARY" },
                status = item.stringOrEmpty("status").uppercase(),
                specialStatus = item.stringOrEmpty("special_status").takeIf { it.isNotBlank() },
                issuedAtSeconds = item.epochMillis("issued_at")?.div(1000L)?.takeIf { it > 0L },
                insertedAtSeconds = item.epochMillis("inserted_at")?.div(1000L)?.takeIf { it > 0L },
                serialNo = item.stringOrEmpty("serial_no").takeIf { it.isNotBlank() },
                downloadUrl = item.stringOrEmpty("download_url").takeIf { it.isNotBlank() },
            )
        }
    }

    fun applyFapiao(session: StoredSession, requestData: DeepSeekFapiaoApplyRequest) {
        validateFapiaoRequest(requestData)
        val payload = JSONObject()
            .put("income_type", requestData.incomeType)
            .put("amount", requestData.amount.trim())
            .put("email", requestData.email.trim())
            .put("fapiao_type", requestData.fapiaoType)
            .put("title_type", requestData.titleType)
            .put(
                "title",
                requestData.title?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL,
            )
            .put(
                "credit_no",
                requestData.creditNo?.trim()?.takeIf { it.isNotBlank() } ?: JSONObject.NULL,
            )
            .put("remarks", requestData.remarks.trim())
        request("/api/v0/fapiao/apply", session, "POST", payload, ::deepSeekFapiaoError)
    }

    fun voidFapiao(session: StoredSession, serialNo: String) {
        val cleanSerial = serialNo.trim()
        if (cleanSerial.isBlank()) throw IllegalArgumentException("缺少发票编号，无法作废")
        val payload = JSONObject().put("serial_no", cleanSerial)
        request("/api/v0/fapiao/void", session, "POST", payload, ::deepSeekFapiaoError)
    }

    fun fetchRefundQuota(session: StoredSession, currency: Currency): DeepSeekRefundQuota {
        val data = request(
            "/api/v0/refund/available_amount?currency=${currency.code}",
            session,
            "GET",
            null,
            ::deepSeekRefundError,
        )
        val biz = data.optJSONObject("biz_data") ?: data
        return DeepSeekRefundQuota(
            currency = parseCurrency(biz.optString("currency"), currency),
            refundableAmount = biz.decimal("refundable_amount") ?: BigDecimal.ZERO,
            refundable = biz.optBoolean("refundable", false),
            topupBalance = biz.decimal("topup_balance") ?: BigDecimal.ZERO,
            fapiaoOccupiedAmount = biz.decimal("fapiao_occupied_amount") ?: BigDecimal.ZERO,
        )
    }

    fun listRefundHistory(session: StoredSession): List<DeepSeekRefundRecord> {
        val data = request("/api/v0/refund/history", session, "GET", null, ::deepSeekRefundError)
        val biz = data.optJSONObject("biz_data") ?: data
        return biz.optJSONArray("history")?.objects().orEmpty().mapNotNull { item ->
            val id = item.stringOrEmpty("id")
            val expect = item.decimal("expect_amount") ?: return@mapNotNull null
            if (id.isBlank()) return@mapNotNull null
            DeepSeekRefundRecord(
                id = id,
                expectAmount = expect,
                actualAmount = item.decimal("actual_amount")?.takeIf { it > BigDecimal.ZERO },
                currency = parseCurrency(item.optString("currency"), Currency.CNY),
                status = item.stringOrEmpty("status").uppercase(),
                insertedAtSeconds = item.epochMillis("inserted_at")?.div(1000L)?.takeIf { it > 0L },
                updatedAtSeconds = item.epochMillis("updated_at")?.div(1000L)?.takeIf { it > 0L },
            )
        }
    }

    fun applyRefund(session: StoredSession, currency: Currency, description: String) {
        if (description.length > 2000) throw IllegalArgumentException("退款说明不能超过 2000 个字符")
        val payload = JSONObject()
            .put("currency", currency.code)
            .put("description", description.trim())
        request("/api/v0/refund/apply", session, "POST", payload, ::deepSeekRefundError)
    }

    fun listProjects(session: StoredSession): DeepSeekProjectList {
        val data = request("/api/v0/project/list", session, "GET", null, ::deepSeekProjectError)
        val biz = data.optJSONObject("biz_data") ?: data
        val projects = biz.optJSONArray("projects")?.objects().orEmpty().mapNotNull { item ->
            val id = item.stringOrEmpty("project_id")
            if (id.isBlank()) return@mapNotNull null
            val budgets = linkedMapOf<String, Pair<BigDecimal, BigDecimal>>()
            item.optJSONArray("quotas")?.objects().orEmpty().forEach { quota ->
                val code = quota.stringOrEmpty("currency").uppercase()
                val limit = quota.decimal("quota") ?: return@forEach
                val spent = quota.decimal("used_amount") ?: BigDecimal.ZERO
                if (code.isNotBlank()) budgets[code] = limit to spent
            }
            DeepSeekProject(
                id = id,
                type = item.stringOrEmpty("project_type").ifBlank { "CUSTOM" },
                status = item.stringOrEmpty("status").ifBlank { "ACTIVE" },
                name = item.stringOrEmpty("name"),
                description = item.stringOrEmpty("description"),
                createdAtSeconds = item.epochMillis("created_at")?.div(1000L)?.takeIf { it > 0L },
                apiKeyCount = item.intValue("api_key_count") ?: 0,
                hasMonthlyLimit = item.stringOrEmpty("quota_status").equals("ENABLE", true),
                budgets = budgets,
            )
        }
        return DeepSeekProjectList(
            projects = projects,
            projectCount = biz.intValue("project_count") ?: projects.size,
            projectLimit = biz.intValue("project_limit") ?: 0,
        )
    }

    fun createProject(session: StoredSession, name: String, description: String) {
        val clean = validateProjectFields(name, description)
        val payload = JSONObject()
            .put("name", clean.first)
            .put("description", clean.second)
        request("/api/v0/project/create", session, "POST", payload, ::deepSeekProjectError)
    }

    fun updateProject(session: StoredSession, projectId: String, name: String, description: String) {
        val clean = validateProjectFields(name, description)
        val payload = JSONObject()
            .put("project_id", projectId)
            .put("name", clean.first)
            .put("description", clean.second)
        request("/api/v0/project/update", session, "POST", payload, ::deepSeekProjectError)
    }

    fun archiveProject(session: StoredSession, projectId: String) {
        if (projectId.isBlank()) throw IllegalArgumentException("缺少项目 ID")
        request(
            "/api/v0/project/archive",
            session,
            "POST",
            JSONObject().put("project_id", projectId),
            ::deepSeekProjectError,
        )
    }

    fun topUpPageUrl(): String = "https://platform.deepseek.com/top_up"

    fun verificationPageUrl(): String = "https://platform.deepseek.com/usage/model-application"

    private fun request(
        path: String,
        session: StoredSession,
        method: String,
        payload: JSONObject?,
        errorMapper: (Int, String) -> String = ::deepSeekBusinessError,
    ): JSONObject {
        val tokenAndCookie = readCredentials(session)
        val headers = authHeaders(tokenAndCookie.first, tokenAndCookie.second)
        val url = "https://platform.deepseek.com$path"
        val response = when (method) {
            "GET" -> NativeHttp.get(url, headers)
            "POST" -> NativeHttp.postJson(url, headers, payload?.toString().orEmpty())
            else -> throw IllegalArgumentException("不支持的请求方式：$method")
        }
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            throw SessionExpiredException("DeepSeek 登录已失效，请重新登录")
        }
        if (response.code !in 200..299) {
            throw IllegalStateException("DeepSeek 请求失败（HTTP ${response.code}）")
        }
        val envelope = runCatching { JSONObject(response.body) }.getOrElse {
            throw IllegalStateException("DeepSeek 返回了非 JSON 数据")
        }
        val outerCode = envelope.optInt("code", 0)
        if (outerCode != 0) {
            throw ApiActionException(envelope.optString("msg").ifBlank { "DeepSeek 接口错误（$outerCode）" })
        }
        val data = envelope.optJSONObject("data") ?: envelope
        val bizCode = data.optInt("biz_code", data.optInt("bizCode", 0))
        val bizMsg = data.optString("biz_msg").ifBlank { data.optString("bizMsg") }
        if (bizCode != 0) throw ApiActionException(errorMapper(bizCode, bizMsg))
        return data
    }

    private fun readCredentials(session: StoredSession): Pair<String, String> {
        val payload = JSONObject(session.payloadJson)
        val token = payload.optString("token").trim()
        if (token.isBlank()) throw SessionExpiredException("DeepSeek 登录令牌为空")
        return token to payload.optString("cookie")
    }

    private fun authHeaders(token: String, cookie: String): Map<String, String> = mapOf(
        "Authorization" to "Bearer $token",
        "Cookie" to cookie,
        "User-Agent" to userAgent,
        "Referer" to "https://platform.deepseek.com/usage",
        "Origin" to "https://platform.deepseek.com",
        "Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.8",
    )

    private fun parseKey(item: JSONObject, fallbackName: String = ""): DeepSeekApiKey? {
        val keyType = item.stringOrEmpty("key_type").ifBlank { item.stringOrEmpty("keyType") }
        val rawId = item.stringOrEmpty("sensitive_id").ifBlank { item.stringOrEmpty("sensitiveId") }
        val trackingId = item.stringOrEmpty("tracking_id")
            .ifBlank { item.stringOrEmpty("trackingId") }
            .takeIf { it.isNotBlank() }
        val created = item.longValue("created_at")
            ?: item.longValue("createdAt")
            ?: item.epochMillis("created_at", "createdAt")?.div(1000L)
        val lastUsed = item.longValue("last_use")
            ?: item.longValue("lastUsed")
            ?: item.epochMillis("last_use", "lastUsed")?.div(1000L)
        val rawName = item.stringOrEmpty("name").ifBlank { fallbackName }
        val name = when {
            rawName.isNotBlank() -> rawName
            keyType.equals("DSH", true) -> "Harness"
            else -> "未命名"
        }
        if (rawId.isBlank() && trackingId == null && rawName.isBlank() && keyType.isBlank()) return null
        val projectName = item.stringOrEmpty("project_name")
            .ifBlank { item.stringOrEmpty("projectName") }
            .takeIf { it.isNotBlank() }
        return DeepSeekApiKey(
            id = rawId,
            maskedKey = if (keyType.equals("DSH", true)) "Harness 内置" else maskKey(rawId),
            name = name,
            trackingId = trackingId,
            keyType = keyType,
            isExp = item.optBoolean("is_exp", item.optBoolean("isExp", false)),
            createdAtSeconds = created?.takeIf { it > 0L },
            lastUsedSeconds = lastUsed?.takeIf { it > 0L },
            projectName = projectName,
        )
    }

    private fun validateName(name: String): String {
        val clean = name.trim()
        if (clean.isEmpty()) throw IllegalArgumentException("请输入 API Key 名称")
        if (clean.length > 120) throw IllegalArgumentException("API Key 名称不能超过 120 个字符")
        return clean
    }

    private fun maskKey(value: String): String {
        val raw = value.trim()
        if (raw.isEmpty()) return "未返回标识"
        if ('*' in raw) return raw.replace(Regex("\\*+"), "••••")
        return if (raw.length <= 6) "••••" else "${raw.take(3)}••••${raw.takeLast(4)}"
    }

    private fun deepSeekBusinessError(code: Int, bizMsg: String): String = when (code) {
        1 -> "API Key 数量已达上限"
        2 -> "API Key 名称过长"
        8 -> "需要先完成实名认证"
        9 -> "需要完成增强授权"
        10 -> "增强授权 Key 数量已达上限"
        else -> bizMsg.takeIf { it.isNotBlank() } ?: "DeepSeek 操作失败（错误码 $code）"
    }
}

private fun validateAlertRule(
    label: String,
    rule: DeepSeekBalanceAlertRule,
    min: Int,
    max: Int,
): String {
    val raw = rule.bound.trim().ifBlank { if (rule.enabled) "" else "0" }
    if (!rule.enabled && raw == "0") return raw
    if (!Regex("^[1-9]\\d*$").matches(raw)) {
        throw IllegalArgumentException("$label 提醒金额需为正整数")
    }
    val value = raw.toLongOrNull() ?: throw IllegalArgumentException("$label 提醒金额无效")
    if (rule.enabled && value !in min.toLong()..max.toLong()) {
        throw IllegalArgumentException("$label 提醒金额需在 $min–$max 之间")
    }
    return raw
}

private fun validateIncomeType(value: String): String {
    val clean = value.trim().uppercase()
    if (clean != "TOPUP" && clean != "CONSUME") {
        throw IllegalArgumentException("不支持的发票收入类型")
    }
    return clean
}

private fun validateFapiaoRequest(request: DeepSeekFapiaoApplyRequest) {
    validateIncomeType(request.incomeType)
    val amount = request.amount.trim().toBigDecimalOrNull()
        ?: throw IllegalArgumentException("请输入正确的开票金额")
    if (amount <= BigDecimal.ZERO) throw IllegalArgumentException("开票金额必须大于 0")
    val email = request.email.trim()
    if (email.length > 254 || !Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$").matches(email) || '+' in email) {
        throw IllegalArgumentException("请输入不含 + 号的有效邮箱地址")
    }
    val titleType = request.titleType.trim().uppercase()
    if (titleType != "BUSSINESS" && titleType != "INDIVIDUAL") {
        throw IllegalArgumentException("不支持的发票抬头类型")
    }
    val fapiaoType = request.fapiaoType.trim().uppercase()
    if (fapiaoType != "ORDINARY" && fapiaoType != "SPECIAL") {
        throw IllegalArgumentException("不支持的发票类型")
    }
    if (titleType == "INDIVIDUAL" && fapiaoType == "SPECIAL") {
        throw IllegalArgumentException("个人抬头不能开具专用发票")
    }
    if (titleType == "BUSSINESS") {
        if (request.title.isNullOrBlank()) throw IllegalArgumentException("请填写企业抬头")
        if (request.creditNo.isNullOrBlank()) throw IllegalArgumentException("请填写纳税人识别号")
    }
    if (request.remarks.length > 500) throw IllegalArgumentException("发票备注不能超过 500 个字符")
}

private fun validateProjectFields(name: String, description: String): Pair<String, String> {
    val cleanName = name.trim()
    if (cleanName.isBlank()) throw IllegalArgumentException("项目名称不能为空")
    if (cleanName.length > 64) throw IllegalArgumentException("项目名称不能超过 64 个字符")
    val cleanDescription = description.trim()
    if (cleanDescription.length > 256) throw IllegalArgumentException("项目描述不能超过 256 个字符")
    return cleanName to cleanDescription
}

private fun deepSeekAlertError(code: Int, message: String): String = when (code) {
    1 -> "余额提醒金额不在允许范围内"
    else -> message.takeIf { it.isNotBlank() } ?: "设置余额提醒失败（错误码 $code）"
}

private fun deepSeekFapiaoError(code: Int, message: String): String = when (code) {
    1 -> "开票金额不在可开票范围内"
    2 -> "开票参数不正确"
    3 -> "企业抬头与纳税人识别号不匹配"
    4 -> "邮箱地址无效"
    5 -> "已有退款正在处理，暂时不能开票"
    6 -> "发票备注内容过长"
    8 -> "请先完成实名认证"
    9 -> "个人抬头内容过长"
    11 -> "发票抬头不符合要求"
    21 -> "后付费账号不支持申请发票"
    else -> message.takeIf { it.isNotBlank() } ?: "发票操作失败（错误码 $code）"
}

private fun deepSeekRefundError(code: Int, message: String): String = when (code) {
    1 -> "已经提交过退款申请"
    2 -> "存在已开具或开票中的发票，暂时不能退款"
    10 -> "退款申请正在处理中"
    11 -> "当前账号的 API 服务已被禁用"
    21 -> "后付费账号不支持在线退款"
    else -> message.takeIf { it.isNotBlank() } ?: "退款操作失败（错误码 $code）"
}

private fun deepSeekProjectError(code: Int, message: String): String =
    message.takeIf { it.isNotBlank() } ?: "项目操作失败（错误码 $code）"

private fun JSONObject.intValue(name: String): Int? = decimal(name)?.toInt()

private fun JSONObject.stringOrEmpty(name: String): String {
    val value = optString(name).trim()
    return if (value == "null") "" else value
}
