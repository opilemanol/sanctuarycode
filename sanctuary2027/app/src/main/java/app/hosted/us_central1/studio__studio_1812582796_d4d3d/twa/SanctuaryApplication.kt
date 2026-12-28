package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ads.SanctuaryAds
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.AppPreferences
import com.google.android.gms.ads.MobileAds

class SanctuaryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        MobileAds.initialize(this) {
            SanctuaryAds.loadInterstitial(this)
        }
        val prefs = AppPreferences(this)
        AppCompatDelegate.setDefaultNightMode(
            if (prefs.darkTheme) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }
}
