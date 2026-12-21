package com.fungast.app.settings

/** Small preferences kept on the device. */
interface AppSettings {
    /** Whether the guide was already shown on first launch. */
    var guideSeen: Boolean

    var themeMode: ThemeMode
}

/** Stored by name: add new values at the end and never rename them. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }
