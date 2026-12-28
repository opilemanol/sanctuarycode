package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import java.util.ArrayDeque

object SanctuaryAds {
    private const val TAG = "SanctuaryAds"
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var isShowingInterstitial = false
    private val pendingInterstitialShows = ArrayDeque<Pair<Activity, () -> Unit>>()

    fun loadInterstitial(context: Context) {
        if (interstitialAd != null || isLoadingInterstitial) return
        isLoadingInterstitial = true
        InterstitialAd.load(
            context.applicationContext,
            BuildConfig.ADMOB_INTERSTITIAL_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    isLoadingInterstitial = false
                    interstitialAd = ad
                    showPendingInterstitial()
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoadingInterstitial = false
                    interstitialAd = null
                    Log.w(TAG, "Interstitial ad failed to load: ${error.message}")
                    finishPendingInterstitials()
                }
            }
        )
    }

    fun showInterstitial(activity: Activity, onFinished: () -> Unit) {
        pendingInterstitialShows.addLast(activity to onFinished)
        showPendingInterstitial()
    }

    private fun showPendingInterstitial() {
        if (isShowingInterstitial || pendingInterstitialShows.isEmpty()) return
        val (activity, onFinished) = pendingInterstitialShows.firstOrNull() ?: return
        if (activity.isFinishing || activity.isDestroyed) {
            pendingInterstitialShows.removeFirst()
            onFinished()
            showPendingInterstitial()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitial(activity)
            return
        }

        pendingInterstitialShows.removeFirst()
        interstitialAd = null
        isShowingInterstitial = true
        var continued = false
        fun continueAfterAd() {
            if (continued) return
            continued = true
            isShowingInterstitial = false
            onFinished()
            loadInterstitial(activity)
            showPendingInterstitial()
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = continueAfterAd()

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Interstitial ad failed to show: ${error.message}")
                continueAfterAd()
            }
        }
        ad.show(activity)
    }

    private fun finishPendingInterstitials() {
        while (pendingInterstitialShows.isNotEmpty()) {
            pendingInterstitialShows.removeFirst().second()
        }
    }
}
