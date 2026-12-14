package com.echoesofchoice.app.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import kotlinx.coroutines.delay

@Composable
fun FirstLaunchIntroScreen(
  onFinished: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val alphaAnim = remember { Animatable(0f) }
  val scaleAnim = remember { Animatable(0.96f) }

  LaunchedEffect(Unit) {
    alphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing))
    scaleAnim.animateTo(1f, animationSpec = tween(durationMillis = 1000, easing = LinearOutSlowInEasing))
    delay(900)
    onFinished()
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .clickable(onClick = onFinished),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text = "Skip",
      fontSize = 13.sp,
      fontWeight = FontWeight.Medium,
      color = palette.inkMuted.copy(alpha = 0.7f),
      modifier = Modifier
        .align(Alignment.TopEnd)
        .padding(24.dp)
        .clickable(onClick = onFinished),
    )

    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(12.dp),
      modifier = Modifier
        .padding(horizontal = 32.dp)
        .graphicsLayer {
          alpha = alphaAnim.value
          scaleX = scaleAnim.value
          scaleY = scaleAnim.value
        },
    ) {
      Text(
        text = "Echoes of Choice",
        style = EchoesType.titleSerif.copy(fontSize = 28.sp),
        color = palette.ink,
      )
      Box(
        modifier = Modifier
          .width(40.dp)
          .height(1.5.dp)
          .background(palette.accent),
      )
      Spacer(Modifier.height(2.dp))
      Text(
        text = "Every choice leaves a mark.",
        fontSize = 14.5.sp,
        fontStyle = FontStyle.Italic,
        color = palette.inkMuted,
      )
    }
  }
}
