package com.dafeiyu.bills.integration

import android.content.Context
import android.webkit.WebSettings
import com.dafeiyu.bills.session.StoredSession
import org.json.JSONObject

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
        val url = "https://opencode.ai/console$path"
        val response = when (method) {
            "GET" -> NativeHttp.get(url, headers)
            "PUT" -> NativeHttp.putJson(url, headers, payload?.toString().orEmpty())
            "POST" -> NativeHttp.postJson(url, headers, payload?.toString().orEmpty())
            else -> throw IllegalArgumentException("不支持的请求方式：$method")
        }
        if (response.code == 401 || response.code == 403 || response.code in 300..399) {
            throw SessionExpiredException("OpenCode 登录已失效或没有权限（${response.code}）")
        }
        if (response.code !in 200..299) {
            val message = parseErrorMessage(response.body)
            throw ApiActionException(message ?: "OpenCode 操作失败（HTTP ${response.code}）")
        }
        return runCatching { JSONObject(response.body) }.getOrElse {
            throw IllegalStateException("OpenCode 返回了非 JSON 数据")
        }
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

    private fun request(
        path: String,
        session: StoredSession,
        method: String,
        payload: JSONObject?,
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
        if (bizCode != 0) throw ApiActionException(deepSeekBusinessError(bizCode, bizMsg))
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

private fun JSONObject.intValue(name: String): Int? = decimal(name)?.toInt()

private fun JSONObject.stringOrEmpty(name: String): String {
    val value = optString(name).trim()
    return if (value == "null") "" else value
}
