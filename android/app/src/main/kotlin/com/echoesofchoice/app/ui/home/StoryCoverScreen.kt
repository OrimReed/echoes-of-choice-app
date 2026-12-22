package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.ui.components.BookCoverCard
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun StoryCoverScreen(
  template: FeaturedBookSummary,
  onContinueToIdentity: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current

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
    }

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      // Framed Portrait Jacket + Title/Hook (prevents landscape cropping of portrait art)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        BookCoverCard(
          title = "",
          bookId = template.id,
          coverImageUrl = template.coverImageUrl,
          fontMood = template.fontMood,
          coverPalette = template.coverPalette,
          coverEmblem = template.coverEmblem,
          fallbackColorKey = template.id,
          cornerRadius = 12.dp,
          isArtworkOnly = true,
          modifier = Modifier
            .width(106.dp)
            .height(156.dp),
        )
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = template.genreLabel.uppercase(),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.sp,
            color = palette.accent,
          )
          Text(
            text = template.title,
            style = EchoesType.displayTitle(template.fontMood).copy(fontSize = 24.sp, lineHeight = 29.sp),
            color = palette.ink,
          )
          Text(
            text = template.hook,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontStyle = FontStyle.Italic,
            color = palette.inkMuted,
          )
        }
      }

      Text(
        text = template.worldOverview,
        fontSize = 15.5.sp,
        lineHeight = 24.sp,
        color = palette.ink,
      )

      val possibilities = template.possiblePaths.filter { it.isNotBlank() }
      if (possibilities.isNotEmpty()) {
        StoryPossibilitiesSection(
          possibilities = possibilities,
          hairline = palette.ink.copy(alpha = 0.08f),
        )
      }

      val scaleLine = when (template.defaultStoryLength) {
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

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
      Button(
        onClick = onContinueToIdentity,
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
      ) {
        Text(
          text = template.ctaLabel.ifBlank { "Begin" },
          fontSize = 15.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.card,
        )
      }
    }
  }
}

@Composable
internal fun StoryPossibilitiesSection(
  possibilities: List<String>,
  hairline: Color,
) {
  val palette = LocalEchoesPalette.current
  HorizontalDivider(color = hairline)
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text(
      text = "IN THIS STORY",
      fontSize = 11.sp,
      fontWeight = FontWeight.Bold,
      letterSpacing = 0.9.sp,
      color = palette.inkMuted,
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      possibilities.forEach { item ->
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
