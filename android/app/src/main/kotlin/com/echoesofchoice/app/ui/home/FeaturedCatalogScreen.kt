package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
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
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.ui.theme.CoverPillTint
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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

  val availableGenres = remember(books) {
    books.flatMap { canonicalGenresFor(it) }
      .distinct()
      .sorted()
  }

  var showFilterSheet by remember { mutableStateOf(false) }
  var onlyForYou by remember { mutableStateOf(false) }
  var selectedGenres by remember { mutableStateOf<Set<String>>(emptySet()) }
  var selectedLength by remember { mutableStateOf<StoryLength?>(null) }
  var readingFilter by remember { mutableStateOf("ALL") } // ALL, UNREAD, READING

  val activeFilterCount = (if (onlyForYou) 1 else 0) +
    selectedGenres.size +
    (if (selectedLength != null) 1 else 0) +
    (if (readingFilter != "ALL") 1 else 0)

  val visibleBooks = remember(books, activeRuns, onlyForYou, selectedGenres, selectedLength, readingFilter) {
    books.filter { book ->
      if (onlyForYou && !isPreferredMatch(book)) return@filter false
      if (selectedGenres.isNotEmpty()) {
        val bookTags = canonicalGenresFor(book)
        val matchesGenre = selectedGenres.any { sel ->
          bookTags.any { it.equals(sel, ignoreCase = true) }
        }
        if (!matchesGenre) return@filter false
      }
      if (selectedLength != null && book.defaultStoryLength != selectedLength) return@filter false
      val isReading = activeRuns.any { it.run.title.equals(book.title, ignoreCase = true) }
      when (readingFilter) {
        "UNREAD" -> !isReading
        "READING" -> isReading
        else -> true
      }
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
      Box(
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .background(if (activeFilterCount > 0) palette.accent.copy(alpha = 0.14f) else palette.card)
          .border(1.dp, if (activeFilterCount > 0) palette.accent else hairline, RoundedCornerShape(8.dp))
          .clickable { showFilterSheet = true }
          .padding(horizontal = 10.dp, vertical = 5.dp),
      ) {
        Text(
          text = if (activeFilterCount > 0) "Filter ($activeFilterCount)" else "Filter",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (activeFilterCount > 0) palette.accent else palette.ink,
        )
      }
    }

    HorizontalDivider(color = hairline)

    if (activeFilterCount > 0) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Showing ${visibleBooks.size} of ${books.size} stories",
          fontSize = 12.5.sp,
          color = palette.inkMuted,
        )
        Text(
          text = "Reset",
          fontSize = 12.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
          modifier = Modifier.clickable {
            onlyForYou = false
            selectedGenres = emptySet()
            selectedLength = null
            readingFilter = "ALL"
          },
        )
      }
    } else {
      Spacer(Modifier.height(14.dp))
    }

    if (visibleBooks.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = "No featured stories match this filter yet.",
            fontSize = 14.sp,
            color = palette.inkMuted,
          )
          Text(
            text = "Reset filters",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier.clickable {
              onlyForYou = false
              selectedGenres = emptySet()
              selectedLength = null
              readingFilter = "ALL"
            },
          )
        }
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

  if (showFilterSheet) {
    ModalBottomSheet(
      onDismissRequest = { showFilterSheet = false },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Filter Stories",
            style = EchoesType.titleSerif.copy(fontSize = 20.sp),
            color = palette.ink,
          )
          if (activeFilterCount > 0) {
            Text(
              text = "Reset",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accent,
              modifier = Modifier.clickable {
                onlyForYou = false
                selectedGenres = emptySet()
                selectedLength = null
                readingFilter = "ALL"
              },
            )
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "GENRE",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = palette.inkMuted,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            if (hasPreferredGenres) {
              FilterChipBox(
                label = "For You",
                selected = onlyForYou,
                onClick = { onlyForYou = !onlyForYou },
              )
            }
            availableGenres.forEach { genre ->
              val isSelected = selectedGenres.any { it.equals(genre, ignoreCase = true) }
              FilterChipBox(
                label = genre,
                selected = isSelected,
                onClick = {
                  selectedGenres = if (isSelected) {
                    selectedGenres.filterNot { it.equals(genre, ignoreCase = true) }.toSet()
                  } else {
                    selectedGenres + genre
                  }
                },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "LENGTH",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = palette.inkMuted,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              null to "Any",
              StoryLength.SHORT to "Short (3 ch)",
              StoryLength.FULL to "Full (5 ch)",
              StoryLength.EPIC to "Epic (8 ch)",
            ).forEach { (len, label) ->
              FilterChipBox(
                label = label,
                selected = selectedLength == len,
                onClick = { selectedLength = len },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "STATUS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = palette.inkMuted,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              "ALL" to "All",
              "UNREAD" to "Unread",
              "READING" to "In Progress",
            ).forEach { (code, label) ->
              FilterChipBox(
                label = label,
                selected = readingFilter == code,
                onClick = { readingFilter = code },
              )
            }
          }
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent)
            .clickable { showFilterSheet = false }
            .padding(vertical = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Show ${visibleBooks.size} ${if (visibleBooks.size == 1) "Story" else "Stories"}",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccent,
          )
        }
      }
    }
  }
}

@Composable
private fun FilterChipBox(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  Box(
    modifier = Modifier
      .clip(RoundedCornerShape(10.dp))
      .background(if (selected) palette.accent else palette.canvas)
      .border(1.dp, if (selected) palette.accent else hairline, RoundedCornerShape(10.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 12.dp, vertical = 7.dp),
  ) {
    Text(
      text = label,
      fontSize = 12.5.sp,
      fontWeight = FontWeight.SemiBold,
      color = if (selected) palette.onAccent else palette.ink,
    )
  }
}

private fun canonicalGenresFor(book: FeaturedBookSummary): List<String> {
  val raw = book.genreLabel.lowercase()
  val out = mutableListOf<String>()
  if (raw.contains("romance")) out.add("Romance")
  if (raw.contains("mystery")) out.add("Mystery")
  if (raw.contains("crime") || raw.contains("heist")) out.add("Crime")
  if (raw.contains("medieval") || raw.contains("history") || raw.contains("1928") || raw.contains("succession")) {
    out.add("Historical")
  }
  if (raw.contains("mercenary") || raw.contains("action")) out.add("Action")
  if (raw.contains("fantasy")) out.add("Fantasy")
  if (raw.contains("sci-fi") || raw.contains("survival")) out.add("Sci-Fi")
  if (raw.contains("christmas") || raw.contains("school") || raw.contains("drama") || out.isEmpty()) {
    out.add("Drama")
  }
  return out
}
