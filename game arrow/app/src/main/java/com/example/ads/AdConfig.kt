package com.example.ads

import com.example.BuildConfig

/**
 * Centralized Google AdMob configuration.
 * All official Google test ad unit IDs are separated from production placeholders.
 * Never hardcode production ad unit IDs inside UI screens.
 */
object AdConfig {

  // Official Google Mobile Ads Test Ad Unit IDs (safe for development & QA)
  private const val TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
  private const val TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
  private const val TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
  private const val TEST_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
  private const val TEST_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
  private const val TEST_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

  // Production Ad Unit IDs — replace with your AdMob Console IDs before Play Store production release
  private const val PROD_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
  private const val PROD_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
  private const val PROD_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
  private const val PROD_REWARDED_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/5354046379"
  private const val PROD_NATIVE_ID = "ca-app-pub-3940256099942544/2247696110"
  private const val PROD_APP_OPEN_ID = "ca-app-pub-3940256099942544/9257395921"

  val isTestMode: Boolean
    get() = BuildConfig.DEBUG || PROD_BANNER_ID == TEST_BANNER_ID

  val bannerUnitId: String
    get() = if (isTestMode) TEST_BANNER_ID else PROD_BANNER_ID

  val interstitialUnitId: String
    get() = if (isTestMode) TEST_INTERSTITIAL_ID else PROD_INTERSTITIAL_ID

  val rewardedUnitId: String
    get() = if (isTestMode) TEST_REWARDED_ID else PROD_REWARDED_ID

  val rewardedInterstitialUnitId: String
    get() = if (isTestMode) TEST_REWARDED_INTERSTITIAL_ID else PROD_REWARDED_INTERSTITIAL_ID

  val nativeUnitId: String
    get() = if (isTestMode) TEST_NATIVE_ID else PROD_NATIVE_ID

  val appOpenUnitId: String
    get() = if (isTestMode) TEST_APP_OPEN_ID else PROD_APP_OPEN_ID

  // Frequency caps to keep gameplay stress-free and policy-compliant
  const val MIN_INTERSTITIAL_INTERVAL_MS = 120_000L
  const val LEVELS_BETWEEN_INTERSTITIALS = 3
  const val APP_OPEN_COOLDOWN_MS = 4 * 60 * 60 * 1000L
}
