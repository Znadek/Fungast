package com.fungast.app.settings

import android.content.Context

class AndroidAppSettings(context: Context) : AppSettings {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    override var guideSeen: Boolean
        get() = prefs.getBoolean(KEY_GUIDE_SEEN, false)
        set(value) = prefs.edit().putBoolean(KEY_GUIDE_SEEN, value).apply()

    override var themeMode: ThemeMode
        get() = ThemeMode.entries.find { it.name == prefs.getString(KEY_THEME_MODE, null) } ?: ThemeMode.SYSTEM
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    private companion object {
        const val KEY_GUIDE_SEEN = "guide_seen"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
