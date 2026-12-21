package com.fungast.app

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.fungast.app.ads.AndroidAds
import com.fungast.app.exchange.AndroidFileExchange
import com.fungast.app.exchange.AndroidQrScanner
import com.fungast.app.location.AndroidHeadingProvider
import com.fungast.app.location.AndroidLinkResolver
import com.fungast.app.location.AndroidLocationProvider
import com.fungast.app.map.AndroidOfflineMaps
import com.fungast.app.photos.AndroidPhotoPicker
import com.fungast.app.routes.AndroidRouteRecorder
import com.fungast.app.settings.AndroidAppLanguage
import com.fungast.app.settings.AndroidAppSettings
import com.fungast.app.settings.AppLocale

class MainActivity : ComponentActivity() {
    // Must be created before the activity is started, as they register activity-result launchers
    private val locationProvider = AndroidLocationProvider(this)
    private val fileExchange = AndroidFileExchange(this)
    private val qrScanner = AndroidQrScanner(this)
    private val routeRecorder = AndroidRouteRecorder(this)
    private val photoPicker by lazy(LazyThreadSafetyMode.NONE) {
        AndroidPhotoPicker(this, (application as FungastApplication).photoStore)
    }
    private val ads by lazy(LazyThreadSafetyMode.NONE) { AndroidAds(this) }

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val database = (application as FungastApplication).database
        // Its launchers must be registered before the activity is started; application is only set from here on
        photoPicker
        ads.gatherConsent()
        // Only on first creation: after a rotation the screen state already holds the shared link
        val sharedText = if (savedInstanceState == null) intent.sharedText() else null
        setContent {
            App(
                spotDao = database.spotDao(),
                routeDao = database.routeDao(),
                locationProvider = locationProvider,
                headingProvider = AndroidHeadingProvider(this),
                linkResolver = AndroidLinkResolver(),
                offlineMaps = AndroidOfflineMaps(applicationContext),
                fileExchange = fileExchange,
                qrScanner = qrScanner,
                photoStore = (application as FungastApplication).photoStore,
                photoPicker = photoPicker,
                routeRecorder = routeRecorder,
                settings = AndroidAppSettings(applicationContext),
                language = AndroidAppLanguage(this),
                ads = ads,
                onDarkThemeChange = ::matchSystemBars,
                sharedText = sharedText,
            )
        }
    }
}

/** The bar icons follow the app's theme, which may differ from the phone's; scrims as in enableEdgeToEdge's defaults. */
private fun ComponentActivity.matchSystemBars(darkTheme: Boolean) {
    val darkScrim = Color.argb(0x80, 0x1b, 0x1b, 0x1b)
    enableEdgeToEdge(
        statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        },
        navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(darkScrim)
        } else {
            SystemBarStyle.light(Color.argb(0xe6, 0xFF, 0xFF, 0xFF), darkScrim)
        },
    )
}

private fun Intent.sharedText(): String? =
    if (action == Intent.ACTION_SEND && type == "text/plain") getStringExtra(Intent.EXTRA_TEXT) else null
