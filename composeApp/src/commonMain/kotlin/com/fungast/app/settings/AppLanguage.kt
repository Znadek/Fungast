package com.fungast.app.settings

/** The language of the app's texts: the phone's, or one the user chose in the app. */
interface AppLanguage {
    /** Code of the language chosen in the app (e.g. "de"), or null when the app follows the phone. */
    val current: String?

    /** Switches language (null: back to the phone's); the screen is rebuilt in the new language. */
    fun set(code: String?)
}

/**
 * Languages the app is translated into, each named in itself so anyone can find their own.
 * English is also the fallback for any other phone language.
 */
val SUPPORTED_LANGUAGES: List<Pair<String, String>> = listOf(
    "it" to "Italiano",
    "en" to "English",
    "de" to "Deutsch",
    "fr" to "Français",
    "es" to "Español",
    "pt" to "Português",
    "pl" to "Polski",
)
