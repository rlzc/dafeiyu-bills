package com.dafeiyu.bills.background

import android.content.Context
import org.json.JSONObject

data class NotificationSettings(
    val backgroundEnabled: Boolean = false,
    val intervalMinutes: Int = 60,
    val notifyLowBalance: Boolean = true,
    val openCodeLowBalanceUsd: Int = 5,
    val deepSeekLowBalanceCny: Int = 10,
    val notifyLowQuota: Boolean = true,
    val lowQuotaPercent: Int = 20,
    val notifyLoginFailure: Boolean = true,
    val notifyQuotaReset: Boolean = true,
    val fluidCloudEnabled: Boolean = true,
    val notifyUsageSpike: Boolean = false,
    val usageSpikePercent: Int = 100,
) {
    fun normalized(): NotificationSettings = copy(
        intervalMinutes = intervalMinutes.coerceIn(60, 1440),
        openCodeLowBalanceUsd = openCodeLowBalanceUsd.coerceIn(1, 100),
        deepSeekLowBalanceCny = deepSeekLowBalanceCny.coerceIn(5, 500),
        lowQuotaPercent = lowQuotaPercent.coerceIn(5, 50),
        usageSpikePercent = usageSpikePercent.coerceIn(25, 500),
    )
}

class NotificationSettingsStore(context: Context) {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): NotificationSettings {
        val raw = preferences.getString(KEY_SETTINGS, null) ?: return NotificationSettings()
        return runCatching {
            val json = JSONObject(raw)
            NotificationSettings(
                backgroundEnabled = json.optBoolean("backgroundEnabled", false),
                intervalMinutes = json.optInt("intervalMinutes", 60),
                notifyLowBalance = json.optBoolean("notifyLowBalance", true),
                openCodeLowBalanceUsd = json.optInt("openCodeLowBalanceUsd", 5),
                deepSeekLowBalanceCny = json.optInt("deepSeekLowBalanceCny", 10),
                notifyLowQuota = json.optBoolean("notifyLowQuota", true),
                lowQuotaPercent = json.optInt("lowQuotaPercent", 20),
                notifyLoginFailure = json.optBoolean("notifyLoginFailure", true),
                notifyQuotaReset = json.optBoolean("notifyQuotaReset", true),
                fluidCloudEnabled = json.optBoolean("fluidCloudEnabled", true),
                notifyUsageSpike = json.optBoolean("notifyUsageSpike", false),
                usageSpikePercent = json.optInt("usageSpikePercent", 100),
            ).normalized()
        }.getOrElse { NotificationSettings() }
    }

    fun save(settings: NotificationSettings) {
        preferences.edit().putString(KEY_SETTINGS, toJson(settings).toString()).apply()
    }

    fun toJson(settings: NotificationSettings = load()): JSONObject = JSONObject()
        .put("backgroundEnabled", settings.backgroundEnabled)
        .put("intervalMinutes", settings.intervalMinutes)
        .put("notifyLowBalance", settings.notifyLowBalance)
        .put("openCodeLowBalanceUsd", settings.openCodeLowBalanceUsd)
        .put("deepSeekLowBalanceCny", settings.deepSeekLowBalanceCny)
        .put("notifyLowQuota", settings.notifyLowQuota)
        .put("lowQuotaPercent", settings.lowQuotaPercent)
        .put("notifyLoginFailure", settings.notifyLoginFailure)
        .put("notifyQuotaReset", settings.notifyQuotaReset)
        .put("fluidCloudEnabled", settings.fluidCloudEnabled)
        .put("notifyUsageSpike", settings.notifyUsageSpike)
        .put("usageSpikePercent", settings.usageSpikePercent)

    fun fromJson(json: JSONObject): NotificationSettings = NotificationSettings(
        backgroundEnabled = json.optBoolean("backgroundEnabled", false),
        intervalMinutes = json.optInt("intervalMinutes", 60),
        notifyLowBalance = json.optBoolean("notifyLowBalance", true),
        openCodeLowBalanceUsd = json.optInt("openCodeLowBalanceUsd", 5),
        deepSeekLowBalanceCny = json.optInt("deepSeekLowBalanceCny", 10),
        notifyLowQuota = json.optBoolean("notifyLowQuota", true),
        lowQuotaPercent = json.optInt("lowQuotaPercent", 20),
        notifyLoginFailure = json.optBoolean("notifyLoginFailure", true),
        notifyQuotaReset = json.optBoolean("notifyQuotaReset", true),
        fluidCloudEnabled = json.optBoolean("fluidCloudEnabled", true),
        notifyUsageSpike = json.optBoolean("notifyUsageSpike", false),
        usageSpikePercent = json.optInt("usageSpikePercent", 100),
    ).normalized()

    fun importJson(json: JSONObject): NotificationSettings {
        val imported = fromJson(json)
        save(imported)
        return imported
    }

    private companion object {
        const val PREFS_NAME = "dafeiyu_notification_settings"
        const val KEY_SETTINGS = "settings_v1"
    }
}
