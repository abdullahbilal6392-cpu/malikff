package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.WarmGold
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
  onContinue: () -> Unit,
) {
  val scaleAnim = remember { Animatable(0.75f) }
  val alphaAnim = remember { Animatable(0f) }
  var navigated by remember { mutableStateOf(false) }

  fun finishSplash() {
    if (!navigated) {
      navigated = true
      onContinue()
    }
  }

  LaunchedEffect(Unit) {
    scaleAnim.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
    alphaAnim.animateTo(1f, tween(150))
    delay(120L)
    finishSplash()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(MidnightNavy, MidnightNavy.copy(alpha = 0.92f), ElectricCyan.copy(alpha = 0.14f))
        )
      )
      .clickable { finishSplash() }
      .testTag("splash_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(32.dp),
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_app_icon),
        contentDescription = "Malix Arrow logo",
        contentScale = ContentScale.Crop,
        modifier = Modifier
          .size(116.dp)
          .scale(scaleAnim.value)
          .clip(RoundedCornerShape(28.dp)),
      )
      Spacer(modifier = Modifier.height(24.dp))
      Text(
        text = "MALIX ARROW",
        style = MaterialTheme.typography.displayMedium.copy(
          letterSpacing = 3.sp,
          fontWeight = FontWeight.Bold,
        ),
        color = WarmGold,
        modifier = Modifier.alpha(alphaAnim.value),
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Think Ahead. Clear the Grid.",
        style = MaterialTheme.typography.bodyLarge,
        color = ElectricCyan.copy(alpha = 0.9f),
        modifier = Modifier.alpha(alphaAnim.value),
      )
    }
  }
}
