package com.fungast.app.ads

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fungast.app.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation.PrivacyOptionsRequirementStatus
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** AdMob banners, requested only once Google's consent form (UMP) allows it. */
class AndroidAds(private val activity: ComponentActivity) : Ads {
    private val consentInformation = UserMessagingPlatform.getConsentInformation(activity)

    override val privacyOptionsRequired: StateFlow<Boolean> = privacyOptionsRequiredState.asStateFlow()

    /** Call from onCreate: asks for consent where the law requires it, then starts the ads SDK. */
    fun gatherConsent() {
        consentInformation.requestConsentInfoUpdate(
            activity,
            ConsentRequestParameters.Builder().build(),
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { refresh() }
            },
            { refresh() },
        )
        // A choice made in an earlier session lets ads load while the update is still running
        refresh()
    }

    override fun showPrivacyOptions() {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { refresh() }
    }

    private fun refresh() {
        privacyOptionsRequiredState.value =
            consentInformation.privacyOptionsRequirementStatus == PrivacyOptionsRequirementStatus.REQUIRED
        if (consentInformation.canRequestAds() && !sdkStarting) {
            sdkStarting = true
            val context = activity.applicationContext
            // Initialization is slow and must not block the main thread
            CoroutineScope(Dispatchers.IO).launch {
                MobileAds.initialize(context) { canRequestAdsState.value = true }
            }
        }
    }

    @Composable
    override fun Banner(modifier: Modifier) {
        val canRequestAds by canRequestAdsState.collectAsStateWithLifecycle()
        if (!canRequestAds) return
        var loaded by remember { mutableStateOf(false) }
        val lifecycleOwner = LocalLifecycleOwner.current
        // The surface goes behind the navigation bar only once there is an ad to show
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = modifier.fillMaxWidth().then(
                if (loaded) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier
            ),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val widthDp = maxWidth.value.toInt()
                var adView by remember { mutableStateOf<AdView?>(null) }
                AndroidView(
                    factory = { context ->
                        AdView(context).apply {
                            adUnitId = BuildConfig.ADMOB_BANNER_ID
                            setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp))
                            adListener = object : AdListener() {
                                override fun onAdLoaded() {
                                    loaded = true
                                }
                            }
                            loadAd(AdRequest.Builder().build())
                            adView = this
                        }
                    },
                    onRelease = { it.destroy() },
                )
                // Ads stop refreshing while the app is in the background
                DisposableEffect(lifecycleOwner, adView) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_PAUSE -> adView?.pause()
                            Lifecycle.Event.ON_RESUME -> adView?.resume()
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }
            }
        }
    }

    // Per process, not per activity: a rotation or a language change recreates the activity
    private companion object {
        val canRequestAdsState = MutableStateFlow(false)
        val privacyOptionsRequiredState = MutableStateFlow(false)
        var sdkStarting = false
    }
}
