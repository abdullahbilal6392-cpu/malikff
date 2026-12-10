package com.example.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import com.example.game.AgeGroup
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdStatus(
  val initialized: Boolean = false,
  val isOnline: Boolean = false,
  val interstitialReady: Boolean = false,
  val rewardedReady: Boolean = false,
  val appOpenReady: Boolean = false,
  val testMode: Boolean = AdConfig.isTestMode,
  val lastError: String? = null,
)

class AdManager(private val appContext: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _status = MutableStateFlow(AdStatus())
  val status: StateFlow<AdStatus> = _status.asStateFlow()

  private var interstitialAd: InterstitialAd? = null
  private var rewardedAd: RewardedAd? = null
  private var rewardedInterstitialAd: RewardedInterstitialAd? = null
  private var appOpenAd: AppOpenAd? = null

  private var lastInterstitialShownMs = 0L
  private var levelsCompletedSinceAd = 0
  private var lastAppOpenShownMs = 0L

  private var retryAttemptInterstitial = 0
  private var retryAttemptRewarded = 0

  private var nonPersonalizedOnly = false
  private var reducedAdsMode = false
  private var currentAgeGroup = AgeGroup.AGE_18_PLUS

  fun initialize(
    ageGroup: AgeGroup,
    nonPersonalized: Boolean,
    reducedAds: Boolean,
    onDemand: Boolean = false,
  ) {
    currentAgeGroup = ageGroup
    nonPersonalizedOnly = nonPersonalized
    reducedAdsMode = reducedAds

    val online = isNetworkAvailable()
    _status.update { it.copy(isOnline = online) }
    if (!online) return

    // In debug/test-ID previews, defer MobileAds WebView initialization until an ad is explicitly requested
    // so emulator cold starts do not spin up Chromium WebView prematurely.
    if (AdConfig.isTestMode && !onDemand) return

    applyPrivacyAndAgeConfig(ageGroup)

    if (_status.value.initialized) {
      preloadAllAds()
      return
    }

    scope.launch(Dispatchers.IO) {
      runCatching {
        MobileAds.initialize(appContext) {
          scope.launch(Dispatchers.Main.immediate) {
            _status.update { it.copy(initialized = true, isOnline = isNetworkAvailable()) }
            if (!reducedAdsMode) {
              preloadAllAds()
            }
          }
        }
      }.onFailure { err ->
        _status.update { it.copy(lastError = err.message) }
      }
    }
  }

  fun updateConsentAndAge(ageGroup: AgeGroup, nonPersonalized: Boolean, reducedAds: Boolean) {
    currentAgeGroup = ageGroup
    nonPersonalizedOnly = nonPersonalized
    reducedAdsMode = reducedAds
    if (_status.value.initialized) {
      applyPrivacyAndAgeConfig(ageGroup)
    }
  }

  private fun applyPrivacyAndAgeConfig(ageGroup: AgeGroup) {
    runCatching {
      val childTag = if (ageGroup.isChildDirected) {
        RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_TRUE
      } else {
        RequestConfiguration.TAG_FOR_CHILD_DIRECTED_TREATMENT_FALSE
      }
      val uacTag = if (ageGroup.isUnderAgeOfConsent) {
        RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE
      } else {
        RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_FALSE
      }
      val maxRating = when (ageGroup) {
        AgeGroup.AGE_6_9, AgeGroup.AGE_10_12 -> RequestConfiguration.MAX_AD_CONTENT_RATING_G
        AgeGroup.AGE_13_17 -> RequestConfiguration.MAX_AD_CONTENT_RATING_T
        AgeGroup.AGE_18_PLUS -> RequestConfiguration.MAX_AD_CONTENT_RATING_PG
      }

      val config = MobileAds.getRequestConfiguration()
        .toBuilder()
        .setTagForChildDirectedTreatment(childTag)
        .setTagForUnderAgeOfConsent(uacTag)
        .setMaxAdContentRating(maxRating)
        .build()
      MobileAds.setRequestConfiguration(config)
    }
  }

  fun isNetworkAvailable(): Boolean {
    return runCatching {
      val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
      val network = cm.activeNetwork ?: return false
      val caps = cm.getNetworkCapabilities(network) ?: return false
      caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
  }

  fun buildAdRequest(): AdRequest {
    val builder = AdRequest.Builder()
    if (nonPersonalizedOnly || currentAgeGroup.isChildDirected || currentAgeGroup.isUnderAgeOfConsent) {
      val extras = Bundle().apply { putString("npa", "1") }
      builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
    }
    return builder.build()
  }

  fun preloadAllAds() {
    val online = isNetworkAvailable()
    _status.update { it.copy(isOnline = online) }
    if (!online) return
    loadInterstitial()
    loadRewarded()
    loadRewardedInterstitial()
    loadAppOpen()
  }

  private fun loadInterstitial() {
    if (interstitialAd != null || !isNetworkAvailable()) return
    runCatching {
      InterstitialAd.load(
        appContext,
        AdConfig.interstitialUnitId,
        buildAdRequest(),
        object : InterstitialAdLoadCallback() {
          override fun onAdLoaded(ad: InterstitialAd) {
            interstitialAd = ad
            retryAttemptInterstitial = 0
            _status.update { it.copy(interstitialReady = true, lastError = null) }
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            interstitialAd = null
            _status.update { it.copy(interstitialReady = false, lastError = error.message) }
            scheduleRetry(++retryAttemptInterstitial) { loadInterstitial() }
          }
        },
      )
    }
  }

  private fun loadRewarded() {
    if (rewardedAd != null || !isNetworkAvailable()) return
    runCatching {
      RewardedAd.load(
        appContext,
        AdConfig.rewardedUnitId,
        buildAdRequest(),
        object : RewardedAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedAd) {
            rewardedAd = ad
            retryAttemptRewarded = 0
            _status.update { it.copy(rewardedReady = true, lastError = null) }
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            rewardedAd = null
            _status.update { it.copy(rewardedReady = false, lastError = error.message) }
            scheduleRetry(++retryAttemptRewarded) { loadRewarded() }
          }
        },
      )
    }
  }

  private fun loadRewardedInterstitial() {
    if (rewardedInterstitialAd != null || !isNetworkAvailable()) return
    runCatching {
      RewardedInterstitialAd.load(
        appContext,
        AdConfig.rewardedInterstitialUnitId,
        buildAdRequest(),
        object : RewardedInterstitialAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedInterstitialAd) {
            rewardedInterstitialAd = ad
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            rewardedInterstitialAd = null
          }
        },
      )
    }
  }

  private fun loadAppOpen() {
    if (appOpenAd != null || !isNetworkAvailable()) return
    runCatching {
      AppOpenAd.load(
        appContext,
        AdConfig.appOpenUnitId,
        buildAdRequest(),
        object : AppOpenAd.AppOpenAdLoadCallback() {
          override fun onAdLoaded(ad: AppOpenAd) {
            appOpenAd = ad
            _status.update { it.copy(appOpenReady = true) }
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            appOpenAd = null
            _status.update { it.copy(appOpenReady = false) }
          }
        },
      )
    }
  }

  private fun scheduleRetry(attempt: Int, action: () -> Unit) {
    if (attempt > 3) return
    val delayMs = (1000L shl attempt.coerceAtMost(4))
    scope.launch {
      delay(delayMs)
      if (isNetworkAvailable()) action()
    }
  }

  /**
   * Shows an interstitial at natural breaks between levels only when frequency caps allow.
   * Skips automatically for 6-9 junior profile or Reduced Ads mode.
   */
  fun maybeShowInterstitialAfterLevel(activity: Activity?, onFinished: () -> Unit) {
    levelsCompletedSinceAd++
    if (activity == null || reducedAdsMode || currentAgeGroup == AgeGroup.AGE_6_9) {
      onFinished()
      return
    }
    val now = System.currentTimeMillis()
    val intervalElapsed = now - lastInterstitialShownMs >= AdConfig.MIN_INTERSTITIAL_INTERVAL_MS
    val enoughLevels = levelsCompletedSinceAd >= AdConfig.LEVELS_BETWEEN_INTERSTITIALS

    val ad = interstitialAd
    if (ad != null && intervalElapsed && enoughLevels) {
      ad.fullScreenContentCallback = object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() {
          interstitialAd = null
          lastInterstitialShownMs = System.currentTimeMillis()
          levelsCompletedSinceAd = 0
          _status.update { it.copy(interstitialReady = false) }
          loadInterstitial()
          onFinished()
        }

        override fun onAdFailedToShowFullScreenContent(error: AdError) {
          interstitialAd = null
          _status.update { it.copy(interstitialReady = false, lastError = error.message) }
          loadInterstitial()
          onFinished()
        }
      }
      ad.show(activity)
    } else {
      if (ad == null) loadInterstitial()
      onFinished()
    }
  }

  /**
   * Optional rewarded ad flow: verifies reward via OnUserEarnedRewardListener before granting hints.
   */
  fun showRewardedForHints(
    activity: Activity?,
    onRewardGranted: (Int) -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    if (activity == null) {
      onUnavailable("Ad screen unavailable right now.")
      return
    }
    if (!isNetworkAvailable()) {
      onUnavailable("You are offline. Connect to the internet to load a rewarded video.")
      return
    }
    if (!_status.value.initialized) {
      initialize(currentAgeGroup, nonPersonalizedOnly, reducedAdsMode, onDemand = true)
      onUnavailable("Preparing rewarded video—please try again in a moment.")
      return
    }

    val ad = rewardedAd
    if (ad != null) {
      var earned = false
      ad.fullScreenContentCallback = object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() {
          rewardedAd = null
          _status.update { it.copy(rewardedReady = false) }
          loadRewarded()
          if (earned) onRewardGranted(2)
        }

        override fun onAdFailedToShowFullScreenContent(error: AdError) {
          rewardedAd = null
          _status.update { it.copy(rewardedReady = false, lastError = error.message) }
          loadRewarded()
          onUnavailable("Could not display ad right now. Try again shortly.")
        }
      }
      ad.show(activity) {
        earned = true
      }
      return
    }

    // Fallback to preloaded Rewarded Interstitial if available
    val riAd = rewardedInterstitialAd
    if (riAd != null) {
      var earned = false
      riAd.fullScreenContentCallback = object : FullScreenContentCallback() {
        override fun onAdDismissedFullScreenContent() {
          rewardedInterstitialAd = null
          loadRewardedInterstitial()
          if (earned) onRewardGranted(2)
        }

        override fun onAdFailedToShowFullScreenContent(error: AdError) {
          rewardedInterstitialAd = null
          loadRewardedInterstitial()
          onUnavailable("Ad could not be shown. Try again in a moment.")
        }
      }
      riAd.show(activity) {
        earned = true
      }
      return
    }

    loadRewarded()
    onUnavailable("Loading a rewarded ad—please try again in a few seconds.")
  }

  fun showAppOpenIfEligible(activity: Activity?) {
    if (activity == null || reducedAdsMode || currentAgeGroup.isChildDirected) return
    val now = System.currentTimeMillis()
    if (now - lastAppOpenShownMs < AdConfig.APP_OPEN_COOLDOWN_MS) return
    val ad = appOpenAd ?: return
    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        appOpenAd = null
        lastAppOpenShownMs = System.currentTimeMillis()
        _status.update { it.copy(appOpenReady = false) }
        loadAppOpen()
      }

      override fun onAdFailedToShowFullScreenContent(error: AdError) {
        appOpenAd = null
        _status.update { it.copy(appOpenReady = false) }
      }
    }
    ad.show(activity)
  }
}
