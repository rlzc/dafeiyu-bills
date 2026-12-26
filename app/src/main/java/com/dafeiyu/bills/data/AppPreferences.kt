package com.dafeiyu.bills.data

import android.content.Context
import com.dafeiyu.bills.design.AppearanceMode
import com.dafeiyu.bills.design.AppearanceSettings
import com.dafeiyu.bills.design.ThemePack

class AppPreferences(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    fun loadAppearance(): AppearanceSettings? {
        val pack = ThemePack.fromKey(preferences.getString(KEY_THEME_PACK, null)) ?: return null
        val mode = AppearanceMode.fromKey(preferences.getString(KEY_APPEARANCE_MODE, null))
        return AppearanceSettings(themePack = pack, mode = mode)
    }

    fun saveAppearance(settings: AppearanceSettings) {
        preferences.edit()
            .putString(KEY_THEME_PACK, settings.themePack.storageKey)
            .putString(KEY_APPEARANCE_MODE, settings.mode.storageKey)
            .apply()
    }

    fun loadQuotaProgressShowsRemaining(): Boolean =
        preferences.getBoolean(KEY_QUOTA_PROGRESS_SHOWS_REMAINING, true)

    fun saveQuotaProgressShowsRemaining(showsRemaining: Boolean) {
        preferences.edit().putBoolean(KEY_QUOTA_PROGRESS_SHOWS_REMAINING, showsRemaining).apply()
    }

    fun loadAppLockEnabled(): Boolean =
        preferences.getBoolean(KEY_APP_LOCK_ENABLED, false)

    fun saveAppLockEnabled(enabled: Boolean) {
        preferences.edit().putBoolean(KEY_APP_LOCK_ENABLED, enabled).apply()
    }

    private companion object {
        const val NAME = "dafeiyu_appearance"
        const val KEY_THEME_PACK = "theme_pack"
        const val KEY_APPEARANCE_MODE = "appearance_mode"
        const val KEY_QUOTA_PROGRESS_SHOWS_REMAINING = "quota_progress_shows_remaining"
        const val KEY_APP_LOCK_ENABLED = "app_lock_enabled"
    }
}
