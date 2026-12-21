package com.fungast.app.settings

import platform.Foundation.NSUserDefaults

/**
 * iOS reads the app's language from "AppleLanguages" when the app starts.
 * TODO: on macOS, check whether the change needs an app restart and tell the user if so.
 */
class IosAppLanguage : AppLanguage {
    private val defaults = NSUserDefaults.standardUserDefaults

    override val current: String?
        get() = defaults.stringForKey(KEY_CHOSEN)

    override fun set(code: String?) {
        if (code == null) {
            defaults.removeObjectForKey(KEY_CHOSEN)
            defaults.removeObjectForKey(KEY_APPLE_LANGUAGES)
        } else {
            defaults.setObject(code, KEY_CHOSEN)
            defaults.setObject(listOf(code), KEY_APPLE_LANGUAGES)
        }
    }

    private companion object {
        // AppleLanguages also holds the phone's languages, so the user's own choice is kept apart
        const val KEY_CHOSEN = "app_language"
        const val KEY_APPLE_LANGUAGES = "AppleLanguages"
    }
}
