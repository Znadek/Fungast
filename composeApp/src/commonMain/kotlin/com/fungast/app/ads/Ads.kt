package com.fungast.app.ads

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Advertising, which keeps the app free. Never give it the user's position: the privacy policy
 * (znadek.github.io/fungast/privacy.html) promises that.
 */
interface Ads {
    /** True where the law asks for a way to change the ad consent (EEA, UK, Switzerland). */
    val privacyOptionsRequired: StateFlow<Boolean>

    /** Shows the consent form again, so the user can change their choice. */
    fun showPrivacyOptions()

    /**
     * A banner at the bottom of a screen, above the navigation bar. Takes no space until an ad is
     * loaded, so nothing is left empty offline in the woods.
     */
    @Composable
    fun Banner(modifier: Modifier)
}

/** For platforms without ads yet, and for previews. */
object NoAds : Ads {
    override val privacyOptionsRequired: StateFlow<Boolean> = MutableStateFlow(false).asStateFlow()

    override fun showPrivacyOptions() = Unit

    @Composable
    override fun Banner(modifier: Modifier) = Unit
}
