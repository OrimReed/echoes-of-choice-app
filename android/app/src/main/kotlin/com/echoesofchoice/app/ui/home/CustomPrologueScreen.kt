package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import kotlinx.coroutines.delay

@Composable
fun CustomPrologueScreen(
  snapshot: FullSaveSnapshot,
  genreLabel: String,
  ctaLabel: String,
  isGenerating: Boolean,
  setupError: String? = null,
  isSignedIn: Boolean = true,
  onSignIn: () -> Unit = {},
  onRetrySetup: () -> Unit = {},
  onEnterStory: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Library",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "PROLOGUE",
        fontSize = 11.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = palette.accent,
      )
    }

    HorizontalDivider(color = hairline)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      // Book Cover Banner
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
          .heightIn(min = 168.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(coverGradientForGenre(genreLabel))
          .border(
            width = 1.dp,
            brush = Brush.verticalGradient(listOf(palette.glassBorderTop, palette.glassBorderBottom)),
            shape = RoundedCornerShape(16.dp),
          ),
      ) {
        Box(
          modifier = Modifier
            .fillMaxHeight()
            .width(5.dp)
            .background(Color.White.copy(alpha = 0.14f)),
        )
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(start = 22.dp, end = 20.dp, top = 20.dp, bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          Box(
            modifier = Modifier
              .clip(RoundedCornerShape(6.dp))
              .background(Color.White.copy(alpha = 0.14f))
              .padding(horizontal = 8.dp, vertical = 4.dp),
          ) {
            Text(
              text = genreLabel.uppercase(),
              fontSize = 10.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.9.sp,
              color = Color(0xFFE8B46D),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = snapshot.run.title,
              style = EchoesType.titleSerif.copy(fontSize = 24.sp, lineHeight = 29.sp),
              color = Color(0xFFFBF8F3),
            )
            if (snapshot.run.hook.isNotBlank()) {
              Text(
                text = snapshot.run.hook,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                fontStyle = FontStyle.Italic,
                color = Color(0xFFE9DFD3).copy(alpha = 0.88f),
              )
            }
          }
        }
      }

      if (isGenerating) {
        val statusSteps = remember {
          listOf(
            "Shaping your world...",
            "Bringing the cast to life...",
            "Setting the opening scene...",
          )
        }
        var stepIndex by remember { mutableIntStateOf(0) }
        LaunchedEffect(Unit) {
          while (true) {
            delay(2800L)
            stepIndex = (stepIndex + 1) % statusSteps.size
          }
        }
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            CircularProgressIndicator(
              modifier = Modifier.size(18.dp),
              color = palette.accent,
              strokeWidth = 2.dp,
            )
            Text(
              text = statusSteps[stepIndex],
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
              color = palette.ink,
            )
          }
          Text(
            text = "This usually takes a few seconds.",
            fontSize = 13.sp,
            color = palette.inkMuted,
          )
        }
      } else if (!setupError.isNullOrBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = setupError,
            fontSize = 14.5.sp,
            lineHeight = 21.sp,
            color = palette.accent,
          )
          Text(
            text = snapshot.run.premise,
            style = EchoesType.prose(15.5f),
            color = palette.inkMuted,
          )
        }
      } else {
        Text(
          text = snapshot.run.premise,
          style = EchoesType.prose(16f),
          color = palette.ink,
        )

        val possibilities = snapshot.run.whatsAhead.filter { it.isNotBlank() }
        if (possibilities.isNotEmpty()) {
          HorizontalDivider(color = hairline)
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "WHAT WILL YOU MAKE OF IT?",
              fontSize = 11.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.0.sp,
              color = palette.accent,
            )
            possibilities.forEach { item ->
              val splitIdx = item.indexOf("— or ").takeIf { it >= 0 }
                ?: item.indexOf(" — or ").takeIf { it >= 0 }
                ?: item.indexOf(" or ").takeIf { it >= 0 }
              Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Text(
                  text = "•",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.accent,
                )
                if (splitIdx != null) {
                  val left = item.substring(0, splitIdx).trimEnd(' ', '—', '-')
                  val right = item.substring(splitIdx).trimStart(' ', '—', '-')
                  Text(
                    text = androidx.compose.ui.text.buildAnnotatedString {
                      pushStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.SemiBold))
                      append(left)
                      pop()
                      append(" — ")
                      pushStyle(androidx.compose.ui.text.SpanStyle(fontStyle = FontStyle.Italic, color = palette.inkMuted))
                      append(right)
                      pop()
                    },
                    fontSize = 14.5.sp,
                    lineHeight = 20.5.sp,
                    color = palette.ink,
                  )
                } else {
                  Text(
                    text = item,
                    fontSize = 14.5.sp,
                    lineHeight = 20.5.sp,
                    color = palette.ink,
                  )
                }
              }
            }
          }
        }

        if (snapshot.run.id != "orim_guide") {
          val scaleLine = when (snapshot.run.storyLength) {
            com.echoesofchoice.app.domain.StoryLength.SHORT -> "Short Tale · 3 Chapters"
            com.echoesofchoice.app.domain.StoryLength.FULL -> "Full Story · 5 Chapters"
            com.echoesofchoice.app.domain.StoryLength.EPIC -> "Epic Saga · 8 Chapters"
          }
          Text(
            text = scaleLine,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted,
          )
        }
      }

      Spacer(Modifier.height(12.dp))
    }

    if (!isGenerating) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (!setupError.isNullOrBlank()) {
          Button(
            onClick = if (isSignedIn) onRetrySetup else onSignIn,
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.accent,
              contentColor = palette.onAccent,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp),
          ) {
            Text(
              text = if (isSignedIn) "Retry Setup" else "Sign In",
              fontSize = 15.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
        } else {
          Button(
            onClick = onEnterStory,
            colors = ButtonDefaults.buttonColors(
              containerColor = palette.accent,
              contentColor = palette.onAccent,
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp),
          ) {
            Text(
              text = ctaLabel.ifBlank { "Begin the Story" },
              fontSize = 15.5.sp,
              fontWeight = FontWeight.SemiBold,
            )
          }
          if (snapshot.run.id != "orim_guide") {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onRetrySetup)
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Roll Again",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = palette.inkMuted,
              )
            }
          }
        }
      }
    }
  }
}
