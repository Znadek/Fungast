package com.fungast.app.settings

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/** Called from the UI: switching language rebuilds [activity]. */
class AndroidAppLanguage(private val activity: Activity) : AppLanguage {
    override val current: String?
        get() = AppLocale.chosen(activity)

    override fun set(code: String?) = AppLocale.choose(activity, code)
}

/**
 * From Android 13 the system keeps the app's language, applies it and shows it in the app's settings.
 * Before that the app keeps it in its preferences and applies it itself to every activity and service.
 */
object AppLocale {
    private const val PREFS = "settings"
    private const val KEY_LANGUAGE = "app_language"

    fun chosen(context: Context): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) null else locales[0].language
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, null)
        }

    fun choose(activity: Activity, code: String?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Android recreates the activity in the new language
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                code?.let { LocaleList.forLanguageTags(it) } ?: LocaleList.getEmptyLocaleList()
            return
        }
        // commit, not apply: the recreated activity reads it at once
        activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_LANGUAGE, code).commit()
        applyDefault(activity)
        activity.recreate()
    }

    /**
     * Before Android 13: the default locale, which Compose resources read, set to the chosen language.
     * Called when the process starts and on every change.
     */
    fun applyDefault(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return
        Locale.setDefault(chosen(context)?.let(Locale::forLanguageTag) ?: Resources.getSystem().configuration.locales[0])
    }

    /** Before Android 13: [base] with the chosen language, for an activity's or service's attachBaseContext. */
    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return base
        val code = chosen(base) ?: return base
        val configuration = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(code)) }
        return base.createConfigurationContext(configuration)
    }
}
