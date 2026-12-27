package com.dafeiyu.bills.background

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.app.NotificationManagerCompat
import com.dafeiyu.bills.MainActivity
import com.dafeiyu.bills.R
import com.dafeiyu.bills.integration.RealRefreshResult
import com.dafeiyu.bills.model.Currency
import com.dafeiyu.bills.model.Platform
import com.dafeiyu.bills.model.formatMoney
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Locale

private const val STATE_PREFS_NAME = "dafeiyu_background_state"
private const val KEY_LAST_OUTCOME = "last_outcome"

data class CheckOutcome(
    val completedAt: Long,
    val successCount: Int,
    val errorCount: Int,
    val alertsSent: Int,
    val message: String,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("completedAt", completedAt)
        .put("successCount", successCount)
        .put("errorCount", errorCount)
        .put("alertsSent", alertsSent)
        .put("message", message)

    companion object {
        fun fromJson(json: JSONObject?): CheckOutcome? {
            if (json == null || !json.has("completedAt")) return null
            return CheckOutcome(
                completedAt = json.optLong("completedAt", 0L),
                successCount = json.optInt("successCount", 0),
                errorCount = json.optInt("errorCount", 0),
                alertsSent = json.optInt("alertsSent", 0),
                message = json.optString("message").ifBlank { "已完成检查" },
            )
        }
    }
}

class BackgroundCheckStateStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(STATE_PREFS_NAME, Context.MODE_PRIVATE)

    fun loadLastOutcome(): CheckOutcome? = runCatching {
        val raw = preferences.getString(KEY_LAST_OUTCOME, null) ?: return null
        CheckOutcome.fromJson(JSONObject(raw))
    }.getOrNull()

    fun saveOutcome(outcome: CheckOutcome) {
        preferences.edit().putString(KEY_LAST_OUTCOME, outcome.toJson().toString()).apply()
    }

    internal fun preferences() = preferences
}

internal object NotificationEvaluator {
    const val CHANNEL_ID = "dafeiyu_alerts"
    private const val CHANNEL_NAME = "额度与账号提醒"
    private const val CHANNEL_DESCRIPTION = "低余额、低额度、登录失效、额度重置和用量突增提醒"
    private const val KEY_SNAPSHOT = "previous_snapshot"
    private const val KEY_LOW_BALANCE_ACTIVE = "low_balance_active"
    private const val KEY_LOW_QUOTA_ACTIVE = "low_quota_active"
    private const val KEY_LOGIN_ERRORS_ACTIVE = "login_errors_active"
    private const val KEY_LAST_SPIKE_AT = "last_spike_at"
    private const val SPIKE_COOLDOWN_MS = 6 * 60 * 60 * 1000L

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = CHANNEL_DESCRIPTION
        }
        manager.createNotificationChannel(channel)
    }

    fun evaluate(
        context: Context,
        result: RealRefreshResult,
        settings: NotificationSettings,
    ): Int {
        ensureChannel(context)
        val stateStore = BackgroundCheckStateStore(context)
        val preferences = stateStore.preferences()
        val previousSnapshot = runCatching {
            JSONObject(preferences.getString(KEY_SNAPSHOT, "{}").orEmpty())
        }.getOrDefault(JSONObject())
        val currentSnapshot = buildSnapshot(result)
        val canNotify = NotificationManagerCompat.from(context).areNotificationsEnabled()
        var alertsSent = 0

        // 低余额：跌破阈值触发一次，余额恢复到阈值以上后自动解除。
        val oldLowBalance = readObject(preferences, KEY_LOW_BALANCE_ACTIVE)
        val newLowBalance = JSONObject()
        result.data.platformSummaries.forEach { summary ->
            if (summary.accountCount <= 0) return@forEach
            val threshold = when (summary.platform) {
                Platform.OPENCODE -> BigDecimal.valueOf(settings.openCodeLowBalanceUsd.toLong())
                Platform.DEEPSEEK -> BigDecimal.valueOf(settings.deepSeekLowBalanceCny.toLong())
            }
            val below = summary.balanceTotal <= threshold
            val key = summary.platform.name
            val wasActive = oldLowBalance.optBoolean(key, false)
            val shouldAlert = settings.notifyLowBalance && canNotify
            if (below && shouldAlert && !wasActive) {
                val title = "${summary.title} 余额偏低"
                val body = "当前可用余额 ${formatMoney(summary.balanceTotal, summary.currency)}，已低于设置的 " +
                    formatMoney(threshold, summary.currency) + " 提醒阈值。"
                val shortText = "剩 " + formatMoney(summary.balanceTotal, summary.currency)
                if (postAlert(context, "low_balance_$key", title, body, shortText, settings.fluidCloudEnabled)) {
                    alertsSent++
                }
            }
            if (below && (shouldAlert || wasActive)) newLowBalance.put(key, true)
        }
        preferences.edit().putString(KEY_LOW_BALANCE_ACTIVE, newLowBalance.toString()).apply()

        // 低额度：按账号与额度周期去重；额度恢复或重置后自动解除。
        val oldLowQuota = readArray(preferences, KEY_LOW_QUOTA_ACTIVE).toStringSet()
        data class LowQuotaHit(
            val key: String,
            val platform: Platform,
            val message: String,
            val remainingPercent: Int,
        )
        val lowQuotaHits = mutableListOf<LowQuotaHit>()
        result.data.platformSummaries.forEach { summary ->
            summary.accounts.forEach { account ->
                account.quotaTiers.forEach { tier ->
                    if (tier.remainingPercent <= settings.lowQuotaPercent) {
                        lowQuotaHits += LowQuotaHit(
                            key = "${summary.platform.name}:${account.id}:${tier.period.name}",
                            platform = summary.platform,
                            message = "${account.name} · ${tier.period.label}剩余 ${tier.remainingPercent}%（${tier.resetCaption}）",
                            remainingPercent = tier.remainingPercent,
                        )
                    }
                }
            }
        }
        val currentLowKeys = lowQuotaHits.mapTo(linkedSetOf()) { it.key }
        val shouldAlertLowQuota = settings.notifyLowQuota && canNotify
        if (shouldAlertLowQuota) {
            lowQuotaHits.filter { it.key !in oldLowQuota }
                .groupBy { it.platform }
                .forEach { (platform, hits) ->
                    val title = if (platform == Platform.OPENCODE) "OpenCode 额度偏低" else "DeepSeek 额度偏低"
                    val shown = hits.take(3).joinToString("\n") { it.message }
                    val suffix = if (hits.size > 3) "\n另有 ${hits.size - 3} 项额度低于 ${settings.lowQuotaPercent}%" else ""
                    val lowest = hits.minOf { it.remainingPercent }
                    if (postAlert(
                            context,
                            "low_quota_${platform.name}",
                            title,
                            shown + suffix,
                            "剩 $lowest%",
                            settings.fluidCloudEnabled,
                        )
                    ) {
                        alertsSent++
                    }
                }
        }
        val newLowQuotaActive = if (shouldAlertLowQuota) currentLowKeys else oldLowQuota.intersect(currentLowKeys)
        preferences.edit()
            .putString(KEY_LOW_QUOTA_ACTIVE, JSONArray(newLowQuotaActive.toList()).toString())
            .apply()

        // 登录失效：只对高置信度授权/会话错误提醒，网络超时不当作登录失效。
        val previousLogin = readArray(preferences, KEY_LOGIN_ERRORS_ACTIVE).toStringSet()
        val authErrors = result.errors.filter(::looksLikeAuthFailure)
        val authFingerprints = authErrors.associateBy(::errorFingerprint)
        val currentLogin = authFingerprints.keys
        val newLoginErrors = authErrors.filter { errorFingerprint(it) !in previousLogin }
        val shouldAlertLogin = settings.notifyLoginFailure && canNotify
        if (shouldAlertLogin && newLoginErrors.isNotEmpty()) {
            val body = buildString {
                append(newLoginErrors.take(2).joinToString("\n"))
                if (newLoginErrors.size > 2) append("\n另有 ${newLoginErrors.size - 2} 个账号需要重新登录")
            }
            if (postAlert(context, "login_failure", "账号登录可能失效", body, "需重登", settings.fluidCloudEnabled)) {
                alertsSent++
            }
        }
        val newLoginActive = if (shouldAlertLogin) currentLogin else previousLogin.intersect(currentLogin)
        preferences.edit()
            .putString(KEY_LOGIN_ERRORS_ACTIVE, JSONArray(newLoginActive.toList()).toString())
            .apply()

        // 额度重置：同一账号/周期已用比例下降至少 25 个百分点。
        if (settings.notifyQuotaReset && canNotify) {
            val previousPlatforms = previousSnapshot.optJSONObject("platforms") ?: JSONObject()
            val currentPlatforms = currentSnapshot.optJSONObject("platforms") ?: JSONObject()
            result.data.platformSummaries.forEach { summary ->
                val previousQuotas = previousPlatforms.optJSONObject(summary.platform.name)
                    ?.optJSONObject("quotas") ?: return@forEach
                val currentQuotas = currentPlatforms.optJSONObject(summary.platform.name)
                    ?.optJSONObject("quotas") ?: return@forEach
                currentQuotas.keys().forEach { quotaKey ->
                    val current = currentQuotas.optJSONObject(quotaKey) ?: return@forEach
                    val previous = previousQuotas.optJSONObject(quotaKey) ?: return@forEach
                    val previousUsed = previous.optInt("used", -1)
                    val currentUsed = current.optInt("used", 100)
                    if (previousUsed >= 0 && previousUsed - currentUsed >= 25) {
                        val label = current.optString("label").ifBlank { "额度" }
                        val title = "${summary.title} 额度已重置"
                        val body = "${current.optString("accountName")} · ${label}已重置，当前已用 $currentUsed%。"
                        if (postAlert(
                                context,
                                "quota_reset_${summary.platform.name}_$quotaKey",
                                title,
                                body,
                                "已重置",
                                settings.fluidCloudEnabled,
                            )
                        ) {
                            alertsSent++
                        }
                    }
                }
            }
        }

        // 用量突增：同一账期累计费用相对上次增加达到阈值，且达到最小金额；同一平台 6 小时内不重复提醒。
        if (settings.notifyUsageSpike && canNotify) {
            val previousPlatforms = previousSnapshot.optJSONObject("platforms") ?: JSONObject()
            val currentPlatforms = currentSnapshot.optJSONObject("platforms") ?: JSONObject()
            val lastSpikeAt = readObject(preferences, KEY_LAST_SPIKE_AT)
            val now = System.currentTimeMillis()
            result.data.platformSummaries.forEach { summary ->
                val platformName = summary.platform.name
                val previousCost = previousPlatforms.optJSONObject(platformName)
                    ?.optString("cost")?.toBigDecimalOrNull() ?: return@forEach
                val currentCost = currentPlatforms.optJSONObject(platformName)
                    ?.optString("cost")?.toBigDecimalOrNull() ?: return@forEach
                val delta = currentCost - previousCost
                val minimum = if (summary.currency == Currency.USD) BigDecimal.ONE else BigDecimal.valueOf(5)
                if (delta <= BigDecimal.ZERO || delta < minimum) return@forEach
                val base = if (previousCost > BigDecimal.ZERO) previousCost else BigDecimal("0.01")
                val percent = delta.divide(base, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal(100))
                    .toInt()
                val last = lastSpikeAt.optLong(platformName, 0L)
                if (percent < settings.usageSpikePercent || now - last < SPIKE_COOLDOWN_MS) return@forEach
                val title = "${summary.title} 用量增长较快"
                val body = "本次检查周期累计费用增加 ${formatMoney(delta, summary.currency)}（约 +$percent%），" +
                    "当前账期累计 ${formatMoney(currentCost, summary.currency)}。"
                if (postAlert(context, "usage_spike_$platformName", title, body, "用量 +$percent%", settings.fluidCloudEnabled)) {
                    alertsSent++
                    lastSpikeAt.put(platformName, now)
                }
            }
            preferences.edit().putString(KEY_LAST_SPIKE_AT, lastSpikeAt.toString()).apply()
        }

        preferences.edit().putString(KEY_SNAPSHOT, currentSnapshot.toString()).apply()
        return alertsSent
    }

    private fun buildSnapshot(result: RealRefreshResult): JSONObject {
        val root = JSONObject()
        val platforms = JSONObject()
        result.data.platformSummaries.forEach { summary ->
            val platformJson = JSONObject()
                .put("balance", summary.balanceTotal.toPlainString())
                .put("currency", summary.currency.code)
                .put("accountCount", summary.accountCount)
            val usage = result.data.platformUsage.firstOrNull { it.platform == summary.platform }
            platformJson.put("cost", (usage?.totalCost ?: BigDecimal.ZERO).toPlainString())
            val quotas = JSONObject()
            summary.accounts.forEach { account ->
                account.quotaTiers.forEach { tier ->
                    val quotaKey = "${account.id}:${tier.period.name}"
                    quotas.put(
                        quotaKey,
                        JSONObject()
                            .put("used", tier.usedPercent)
                            .put("remaining", tier.remainingPercent)
                            .put("label", tier.period.label)
                            .put("accountName", account.name),
                    )
                }
            }
            platformJson.put("quotas", quotas)
            platforms.put(summary.platform.name, platformJson)
        }
        root.put("platforms", platforms)
        return root
    }

    /**
     * 发布提醒：开启流体云提醒时优先以 ColorOS 流体云即时通知弹出（短暂显示后自动取消）；
     * 若流体云被关闭、系统未授权或版本不支持，则退回普通系统通知。
     */
    private fun postAlert(
        context: Context,
        tag: String,
        title: String,
        body: String,
        fluidShortText: String,
        useFluidCloud: Boolean,
    ): Boolean {
        if (useFluidCloud && FluidCloudNotifications.postAlert(context, tag, title, body, fluidShortText)) {
            return true
        }
        return postNotification(context, tag, title, body)
    }

    @SuppressLint("MissingPermission")
    private fun postNotification(
        context: Context,
        tag: String,
        title: String,
        body: String,
    ): Boolean {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return false
        }
        val notificationId = (tag.hashCode() and 0x7FFFFFFF).let { if (it == 0) 1000 else it }
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_notify)
            .setColor(0xFF0A84FF.toInt())
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        return runCatching {
            manager.notify(notificationId, notification)
        }.isSuccess
    }

    private fun looksLikeAuthFailure(error: String): Boolean {
        val text = error.lowercase(Locale.ROOT)
        return listOf("登录", "会话", "授权", "cookie", "token", "401", "403", "unauthorized", "expired", "invalid")
            .any { text.contains(it) }
    }

    private fun errorFingerprint(error: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(error.toByteArray(Charsets.UTF_8))
        return digest.take(10).joinToString("") { "%02x".format(it) }
    }

    private fun readObject(preferences: android.content.SharedPreferences, key: String): JSONObject {
        return runCatching { JSONObject(preferences.getString(key, "{}").orEmpty()) }.getOrDefault(JSONObject())
    }

    private fun readArray(preferences: android.content.SharedPreferences, key: String): JSONArray {
        return runCatching { JSONArray(preferences.getString(key, "[]").orEmpty()) }.getOrDefault(JSONArray())
    }

    private fun JSONArray.toStringSet(): Set<String> = buildSet {
        for (index in 0 until length()) {
            optString(index).takeIf { it.isNotBlank() }?.let(::add)
        }
    }

    private fun String.toBigDecimalOrNull(): BigDecimal? = runCatching { BigDecimal(this) }.getOrNull()
}
