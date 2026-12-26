package com.dafeiyu.bills.design

enum class ThemePack(
    val storageKey: String,
    val title: String,
    val subtitle: String,
) {
    APPLE(
        storageKey = "apple",
        title = "iOS 风格",
        subtitle = "Apple HIG · Liquid Glass",
    ),
    MIUIX(
        storageKey = "miuix",
        title = "Miuix 风格",
        subtitle = "HyperOS · Miuix 组件",
    ),
    ;

    companion object {
        fun fromKey(key: String?): ThemePack? = entries.firstOrNull { it.storageKey == key }
    }
}

enum class AppearanceMode(
    val storageKey: String,
    val label: String,
) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色"),
    ;

    companion object {
        fun fromKey(key: String?): AppearanceMode = entries.firstOrNull { it.storageKey == key } ?: SYSTEM
    }
}

data class AppearanceSettings(
    val themePack: ThemePack,
    val mode: AppearanceMode = AppearanceMode.SYSTEM,
)
