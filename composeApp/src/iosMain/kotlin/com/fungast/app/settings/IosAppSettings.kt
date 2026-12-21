package com.fungast.app.settings

import platform.Foundation.NSUserDefaults

class IosAppSettings : AppSettings {
    private val defaults = NSUserDefaults.standardUserDefaults

    override var guideSeen: Boolean
        get() = defaults.boolForKey(KEY_GUIDE_SEEN)
        set(value) = defaults.setBool(value, KEY_GUIDE_SEEN)

    override var themeMode: ThemeMode
        get() = ThemeMode.entries.find { it.name == defaults.stringForKey(KEY_THEME_MODE) } ?: ThemeMode.SYSTEM
        set(value) = defaults.setObject(value.name, KEY_THEME_MODE)

    private companion object {
        const val KEY_GUIDE_SEEN = "guide_seen"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
