package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import kotlinx.coroutines.delay

internal val ONBOARDING_GENRES = listOf(
  "Romance",
  "Medieval",
  "Mystery",
  "Fantasy",
  "Historical",
  "Sci-Fi",
  "Slice-of-Life",
  "Thriller",
  "Action",
)

internal val AGE_TIERS = listOf(
  Triple("UNDER_13", "Under 13", "Simple everyday words & PG-rated adventures"),
  Triple("TEEN_13_17", "13 – 17", "Teen / Young Adult stakes, no explicit content"),
  Triple("ADULT_18_PLUS", "18+", "Full library including mature themes"),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstLaunchIntroScreen(
  initialAgeTier: String = "",
  initialGenres: List<String> = emptyList(),
  initialName: String = "",
  initialPronouns: String = "",
  onComplete: (
    ageTier: String,
    preferredGenres: List<String>,
    defaultName: String,
    defaultPronouns: String,
    launchGuide: Boolean,
  ) -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)
  var step by remember { mutableIntStateOf(0) } // 0 = Splash, 1 = Age Tier, 2 = Taste & Identity

  var selectedAgeTier by remember { mutableStateOf(initialAgeTier.ifBlank { "ADULT_18_PLUS" }) }
  val selectedGenres = remember { mutableStateListOf<String>().apply { addAll(initialGenres) } }
  var playerName by remember { mutableStateOf(initialName) }
  var pronouns by remember { mutableStateOf(initialPronouns.ifBlank { "They/Them" }) }

  val alphaAnim = remember { Animatable(0f) }
  val scaleAnim = remember { Animatable(0.96f) }

  LaunchedEffect(Unit) {
    alphaAnim.animateTo(1f, animationSpec = tween(durationMillis = 750, easing = FastOutSlowInEasing))
    scaleAnim.animateTo(1f, animationSpec = tween(durationMillis = 800, easing = LinearOutSlowInEasing))
    delay(700)
    if (step == 0) step = 1
  }

  BackHandler(enabled = step == 2) {
    step = 1
  }

  AnimatedContent(targetState = step, label = "onboarding_step") { currentStep ->
    when (currentStep) {
      0 -> {
        Box(
          modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .clickable { step = 1 },
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Continue",
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted.copy(alpha = 0.7f),
            modifier = Modifier
              .align(Alignment.TopEnd)
              .padding(24.dp)
              .clickable { step = 1 },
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
              text = "Every choice echoes forward.",
              fontSize = 14.5.sp,
              fontStyle = FontStyle.Italic,
              color = palette.inkMuted,
            )
          }
        }
      }

      1 -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "STEP 1 OF 2",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = palette.accent,
              )
              Text(
                text = "Skip",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = palette.inkMuted,
                modifier = Modifier
                  .clickable {
                    onComplete("", emptyList(), "", "They/Them", false)
                  }
                  .padding(vertical = 4.dp),
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "How should we tailor your library?",
                style = EchoesType.titleSerif.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = palette.ink,
              )
              Text(
                text = "Choose your reading bracket so stories match your comfort and vocabulary.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = palette.inkMuted,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              AGE_TIERS.forEach { (id, title, subtitle) ->
                val selected = selectedAgeTier == id
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) palette.accent.copy(alpha = 0.12f) else palette.card)
                    .border(
                      width = if (selected) 1.5.dp else 1.dp,
                      color = if (selected) palette.accent else hairline,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .clickable { selectedAgeTier = id }
                    .padding(horizontal = 16.dp, vertical = 15.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) palette.accent else palette.ink,
                  )
                  Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            }
          }

          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(14.dp))
              .background(palette.accent)
              .clickable { step = 2 }
              .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Continue",
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              color = palette.onAccent,
            )
          }
        }
      }

      else -> {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .background(palette.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        ) {
          Column(
            modifier = Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(18.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "‹ Back",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.inkMuted,
                modifier = Modifier
                  .clickable { step = 1 }
                  .padding(vertical = 4.dp),
              )
              Text(
                text = "STEP 2 OF 2",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = palette.accent,
              )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text(
                text = "What kind of stories pull you in?",
                style = EchoesType.titleSerif.copy(fontSize = 24.sp, lineHeight = 30.sp),
                color = palette.ink,
              )
              Text(
                text = "Pick 2 or 3 favorites to bring matching books to the front.",
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = palette.inkMuted,
              )
            }

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              ONBOARDING_GENRES.forEach { genre ->
                val isSelected = selectedGenres.contains(genre)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) palette.accent else palette.card)
                    .border(
                      width = 1.dp,
                      color = if (isSelected) palette.accent else hairline,
                      shape = RoundedCornerShape(10.dp),
                    )
                    .clickable {
                      if (isSelected) {
                        selectedGenres.remove(genre)
                      } else if (selectedGenres.size < 4) {
                        selectedGenres.add(genre)
                      }
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  Text(
                    text = genre,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) palette.onAccent else palette.ink,
                  )
                }
              }
            }

            HorizontalDivider(color = hairline)

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "DEFAULT PROTAGONIST (OPTIONAL)",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.9.sp,
                color = palette.inkMuted,
              )
              Column {
                BasicTextField(
                  value = playerName,
                  onValueChange = { if (it.length <= 40) playerName = it },
                  singleLine = true,
                  textStyle = TextStyle(fontSize = 15.5.sp, color = palette.ink),
                  cursorBrush = SolidColor(palette.accent),
                  decorationBox = { inner ->
                    if (playerName.isEmpty()) {
                      Text(
                        text = "Your preferred name (or leave blank)",
                        fontSize = 15.sp,
                        color = palette.inkMuted.copy(alpha = 0.6f),
                      )
                    }
                    inner()
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                )
                HorizontalDivider(color = hairline)
              }

              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("He/Him", "She/Her", "They/Them").forEach { option ->
                  val sel = pronouns == option
                  Box(
                    modifier = Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .background(if (sel) palette.accent else palette.cardMuted)
                      .clickable { pronouns = option }
                      .padding(horizontal = 12.dp, vertical = 8.dp),
                  ) {
                    Text(
                      text = option,
                      fontSize = 12.5.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = if (sel) palette.onAccent else palette.ink,
                    )
                  }
                }
              }
            }
          }

          Spacer(Modifier.height(14.dp))

          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.accent)
                .clickable {
                  onComplete(
                    selectedAgeTier,
                    selectedGenres.toList(),
                    playerName,
                    pronouns,
                    true,
                  )
                }
                .padding(vertical = 15.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Read the 2-Min Guide",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = palette.onAccent,
              )
            }

            Text(
              text = "Skip to Library",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
              modifier = Modifier
                .clickable {
                  onComplete(
                    selectedAgeTier,
                    selectedGenres.toList(),
                    playerName,
                    pronouns,
                    false,
                  )
                }
                .padding(vertical = 6.dp, horizontal = 12.dp),
            )
          }
        }
      }
    }
  }
}
