package com.example.ads

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.android.gms.ads.MobileAds

private const val TAG = "AdMobManager"

/**
 * Centralized Google AdMob configuration and initialization helper.
 *
 * Uses Google's official sample/test ad unit IDs in debug builds to protect
 * the publisher account from accidental invalid traffic during development,
 * and switches automatically to the configured production unit IDs from
 * `res/values/admob.xml` in release builds.
 */
object AdMobManager {

    // Official Google AdMob test ad unit IDs (used only when BuildConfig.DEBUG == true)
    private const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"
    private const val TEST_REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"
    private const val TEST_NATIVE = "ca-app-pub-3940256099942544/2247696110"
    private const val TEST_APP_OPEN = "ca-app-pub-3940256099942544/9257395921"

    @Volatile
    private var isInitialized = false

    fun initialize(context: Context) {
        if (isInitialized) return
        try {
            MobileAds.initialize(context.applicationContext) { status ->
                isInitialized = true
                if (BuildConfig.DEBUG) {
                    Log.d(TAG, "AdMob initialized: ${status.adapterStatusMap.keys}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "AdMob initialization failed", e)
        }
    }

    fun bannerUnitId(context: Context): String =
        if (BuildConfig.DEBUG) TEST_BANNER else context.getString(R.string.admob_unit_banner)

    fun interstitialUnitId(context: Context): String =
        if (BuildConfig.DEBUG) TEST_INTERSTITIAL else context.getString(R.string.admob_unit_interstitial)

    fun rewardedUnitId(context: Context): String =
        if (BuildConfig.DEBUG) TEST_REWARDED else context.getString(R.string.admob_unit_rewarded)

    fun rewardedInterstitialUnitId(context: Context): String =
        if (BuildConfig.DEBUG) TEST_REWARDED_INTERSTITIAL else context.getString(R.string.admob_unit_rewarded_interstitial)

    fun nativeUnitId(context: Context): String =
        if (BuildConfig.DEBUG) TEST_NATIVE else context.getString(R.string.admob_unit_native)

    fun appOpenUnitId(context: Context): String =
        if (BuildConfig.DEBUG) TEST_APP_OPEN else context.getString(R.string.admob_unit_app_open)
}
