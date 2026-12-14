package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.ui.theme.CoverPillTint
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun FeaturedCatalogScreen(
  books: List<FeaturedBookSummary>,
  savedRuns: List<FullSaveSnapshot>,
  hasPreferredGenres: Boolean,
  isPreferredMatch: (FeaturedBookSummary) -> Boolean,
  onSelectBook: (FeaturedBookSummary) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)
  val activeRuns = savedRuns.filter { it.run.id != "orim_guide" && it.run.lifecycleState != RunLifecycleState.COMPLETED }

  val genreChips = remember(books, hasPreferredGenres) {
    val base = mutableListOf("All")
    if (hasPreferredGenres) base.add("For You")
    books.flatMap { it.genreLabel.split("·") }
      .map { it.trim() }
      .filter { it.isNotBlank() }
      .distinctBy { it.lowercase() }
      .forEach { g -> if (base.none { it.equals(g, ignoreCase = true) }) base.add(g) }
    base
  }

  var selectedChip by remember { mutableStateOf("All") }
  val visibleBooks = remember(books, selectedChip) {
    when (selectedChip) {
      "All" -> books
      "For You" -> books.filter(isPreferredMatch)
      else -> books.filter { it.genreLabel.contains(selectedChip, ignoreCase = true) }
    }
  }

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
        text = "‹ Back",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "Featured Stories",
        style = EchoesType.titleSerif.copy(fontSize = 19.sp),
        color = palette.ink,
      )
      Text(
        text = "${visibleBooks.size}",
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.inkMuted,
      )
    }

    HorizontalDivider(color = hairline)

    LazyRow(
      contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      items(genreChips) { chip ->
        val sel = selectedChip == chip
        Box(
          modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (sel) palette.accent else palette.card)
            .border(1.dp, if (sel) palette.accent else hairline, RoundedCornerShape(10.dp))
            .clickable { selectedChip = chip }
            .padding(horizontal = 12.dp, vertical = 7.dp),
        ) {
          Text(
            text = chip,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (sel) palette.onAccent else palette.ink,
          )
        }
      }
    }

    if (visibleBooks.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No featured stories match this filter yet.",
          fontSize = 14.sp,
          color = palette.inkMuted,
        )
      }
    } else {
      LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, bottom = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(visibleBooks, key = { it.id }) { story ->
          val isReadingThis = activeRuns.any { it.run.title.equals(story.title, ignoreCase = true) }
          val isMatch = !isReadingThis && isPreferredMatch(story)
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(16.dp))
              .background(coverGradientForGenre(story.id))
              .border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(16.dp))
              .clickable { onSelectBook(story) },
          ) {
            Box(
              modifier = Modifier
                .fillMaxHeight()
                .width(5.dp)
                .background(Color.White.copy(alpha = 0.14f)),
            )
            Column(
              modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = story.genreLabel.substringBefore("·").trim().uppercase(),
                  fontSize = 9.5.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 0.8.sp,
                  color = CoverPillTint,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f, fill = false),
                )
                if (isReadingThis || isMatch) {
                  Spacer(Modifier.width(6.dp))
                  Text(
                    text = if (isReadingThis) "Reading" else "For you",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isReadingThis) Color(0xFFFBF8F3).copy(alpha = 0.85f) else CoverPillTint,
                  )
                }
              }

              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = story.title,
                  style = EchoesType.titleSerif.copy(fontSize = 16.5.sp, lineHeight = 20.sp),
                  color = Color(0xFFFBF8F3),
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
                Box(
                  modifier = Modifier
                    .width(24.dp)
                    .height(1.dp)
                    .background(Color(0xFFFBF8F3).copy(alpha = 0.28f)),
                )
                Text(
                  text = story.hook,
                  fontSize = 11.5.sp,
                  lineHeight = 15.5.sp,
                  color = Color(0xFFEFECE6).copy(alpha = 0.86f),
                  maxLines = 3,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Text(
                text = "Open cover ›",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFFFBF8F3).copy(alpha = 0.78f),
              )
            }
          }
        }
      }
    }
  }
}
