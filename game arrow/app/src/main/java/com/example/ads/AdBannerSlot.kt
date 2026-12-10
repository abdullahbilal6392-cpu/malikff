package com.example.ads

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

/**
 * Policy-compliant anchored Banner Ad composable.
 * Collapses cleanly when offline, uninitialized, or if an ad fails to load,
 * and destroys its AdView cleanly on disposal.
 */
@Composable
fun AdBannerSlot(
  adManager: AdManager,
  hidden: Boolean,
  modifier: Modifier = Modifier,
) {
  val adStatus by adManager.status.collectAsStateWithLifecycle()
  if (hidden || !adStatus.initialized || !adStatus.isOnline) return

  var adLoaded by remember { mutableStateOf(false) }
  var adFailed by remember { mutableStateOf(false) }
  if (adFailed) return

  Box(
    modifier = modifier
      .fillMaxWidth()
      .height(if (adLoaded) 56.dp else 0.dp),
    contentAlignment = Alignment.Center,
  ) {
    AndroidView(
      factory = { ctx ->
        AdView(ctx).apply {
          val widthDp = (ctx.resources.displayMetrics.widthPixels / ctx.resources.displayMetrics.density)
            .toInt()
            .coerceIn(300, 420)
          setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
          adUnitId = AdConfig.bannerUnitId
          adListener = object : AdListener() {
            override fun onAdLoaded() {
              adLoaded = true
              adFailed = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
              adLoaded = false
              adFailed = true
            }
          }
          loadAd(adManager.buildAdRequest())
        }
      },
      onRelease = { adView ->
        runCatching { adView.destroy() }
      },
    )
  }
}
