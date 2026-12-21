package com.echoesofchoice.app.ui.story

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.TurnRecord
import com.echoesofchoice.app.ui.AppSettings
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import com.echoesofchoice.app.ui.theme.ReadingTheme
import kotlinx.coroutines.launch

private sealed interface BookReaderItem {
  data class ChapterHeader(val chapterNumber: Int, val title: String) : BookReaderItem
  data class ProseTurn(val turn: TurnRecord) : BookReaderItem
  data class EpilogueBlock(val prose: String) : BookReaderItem
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookReaderScreen(
  snapshot: FullSaveSnapshot,
  turns: List<TurnRecord>,
  isLoading: Boolean,
  settings: AppSettings,
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
  onExportStory: () -> Unit,
  onContinueSaga: () -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val listState = rememberLazyListState()
  val scope = rememberCoroutineScope()

  var showReaderSheet by remember { mutableStateOf(false) }
  var showChaptersSheet by remember { mutableStateOf(false) }

  val chapterGroups = remember(turns) {
    turns.groupBy { it.actNumber.coerceAtLeast(1) }.toSortedMap()
  }

  val epilogueText = remember(snapshot.run.epilogueProse, turns) {
    snapshot.run.epilogueProse.trim().ifBlank { "" }
  }

  // Build flat LazyColumn items and track exact index of each Chapter / Epilogue for Chapter Jump
  val (readerItems, chapterTargets) = remember(chapterGroups, snapshot.run.chapterSpine, epilogueText) {
    val itemsList = mutableListOf<BookReaderItem>()
    val targets = mutableListOf<Pair<String, Int>>()
    // Index 0 in LazyColumn is the Book Cover/Title header
    var cursorIndex = 1
    for ((chapterNum, chapterTurns) in chapterGroups) {
      val spineLabel = snapshot.run.chapterSpine
        .firstOrNull { it.chapter == chapterNum }
        ?.label
        ?.takeIf { it.isNotBlank() && !it.startsWith("Chapter ", ignoreCase = true) }
      val headerTitle = spineLabel ?: "Chapter $chapterNum"
      val jumpLabel = if (spineLabel != null) "Chapter $chapterNum · $spineLabel" else "Chapter $chapterNum"
      targets.add(jumpLabel to cursorIndex)
      itemsList.add(BookReaderItem.ChapterHeader(chapterNum, headerTitle))
      cursorIndex += 1
      for (t in chapterTurns) {
        itemsList.add(BookReaderItem.ProseTurn(t))
        cursorIndex += 1
      }
    }
    if (epilogueText.isNotBlank()) {
      targets.add("Epilogue" to cursorIndex)
      itemsList.add(BookReaderItem.EpilogueBlock(epilogueText))
    }
    itemsList to targets
  }
  // Paged mode maps 1-to-1 with [TitlePage] + readerItems + [FooterPage]
  val totalPages = (1 + readerItems.size + 1).coerceAtLeast(2)
  val pagerState = rememberPagerState(pageCount = { totalPages })

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Top Book Reader Bar
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp, vertical = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Back",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp, horizontal = 4.dp),
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (chapterTargets.isNotEmpty()) {
          Text(
            text = "Chapters",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = palette.ink,
            modifier = Modifier
              .clickable { showChaptersSheet = true }
              .padding(vertical = 4.dp),
          )
        }
        Text(
          text = "Aa",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
          modifier = Modifier
            .clickable { showReaderSheet = true }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        )
        Text(
          text = "Export",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
          modifier = Modifier
            .clickable(onClick = onExportStory)
            .padding(vertical = 4.dp),
        )
      }
    }

    HorizontalDivider(color = hairline)

    if (settings.bookReaderPagedMode && !isLoading && readerItems.isNotEmpty()) {
      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f),
      ) { pageIdx ->
        Column(
          modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 26.dp, vertical = 28.dp),
          verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
          when {
            pageIdx == 0 -> {
              Spacer(Modifier.height(24.dp))
              val bookBadge = if (snapshot.run.sagaBookNumber > 1) {
                "CHRONICLE · BOOK ${snapshot.run.sagaBookNumber}"
              } else {
                "CHRONICLE"
              }
              Text(
                text = bookBadge,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = palette.accent,
              )
              Text(
                text = snapshot.run.title,
                style = EchoesType.titleSerif.copy(fontSize = 28.sp, lineHeight = 34.sp),
                color = palette.ink,
              )
              Text(
                text = "Lived as ${snapshot.character.name} (${snapshot.character.pronouns})",
                fontSize = 14.sp,
                color = palette.inkMuted,
              )
              if (snapshot.run.premise.isNotBlank()) {
                HorizontalDivider(color = hairline)
                Text(
                  text = snapshot.run.premise,
                  style = EchoesType.prose(settings.proseSizeSp),
                  color = palette.inkMuted,
                )
              }
              Spacer(Modifier.height(16.dp))
              Text(
                text = "Swipe left to turn the page →",
                fontSize = 12.5.sp,
                fontStyle = FontStyle.Italic,
                color = palette.inkMuted,
              )
            }
            pageIdx in 1..readerItems.size -> {
              when (val item = readerItems[pageIdx - 1]) {
                is BookReaderItem.ChapterHeader -> {
                  Spacer(Modifier.height(36.dp))
                  Text(
                    text = "CHAPTER ${item.chapterNumber}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = palette.accent,
                  )
                  Text(
                    text = item.title,
                    style = EchoesType.titleSerif.copy(fontSize = 24.sp, lineHeight = 30.sp),
                    color = palette.ink,
                  )
                  HorizontalDivider(color = hairline)
                }
                is BookReaderItem.ProseTurn -> {
                  val input = item.turn.playerInput?.trim().orEmpty()
                  if (input.isNotBlank() && !input.startsWith("Begin Chapter ", ignoreCase = true)) {
                    Text(
                      text = "▸ $input",
                      fontSize = 13.sp,
                      fontStyle = FontStyle.Italic,
                      color = palette.inkMuted,
                    )
                  }
                  Text(
                    text = formatInlineItalics(item.turn.proseText),
                    style = EchoesType.prose(settings.proseSizeSp),
                    color = palette.ink,
                  )
                }
                is BookReaderItem.EpilogueBlock -> {
                  Text(
                    text = "EPILOGUE",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                    color = palette.accent,
                  )
                  Text(
                    text = formatInlineItalics(item.prose),
                    style = EchoesType.prose(settings.proseSizeSp),
                    color = palette.ink,
                  )
                }
              }
            }
            else -> {
              Spacer(Modifier.height(16.dp))
              Text(
                text = "THE END",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp,
                color = palette.accent,
              )
              Text(
                text = snapshot.run.endingTitle.ifBlank { snapshot.run.title },
                style = EchoesType.titleSerif.copy(fontSize = 23.sp, lineHeight = 29.sp),
                color = palette.ink,
              )
              HorizontalDivider(color = hairline)
              if (snapshot.run.id != "orim_guide" &&
                snapshot.run.protagonistFate != "FALLEN" &&
                snapshot.run.endingOutcome != "EARLY_DEATH"
              ) {
                Button(
                  onClick = onContinueSaga,
                  colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent,
                  ),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                ) {
                  Text(
                    text = "Continue Saga · Book ${snapshot.run.sagaBookNumber + 1}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                  )
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Export PDF",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.accent,
                  modifier = Modifier
                    .clickable(onClick = onExportStory)
                    .padding(vertical = 8.dp),
                )
                Text(
                  text = "Back to Library",
                  fontSize = 14.sp,
                  fontWeight = FontWeight.Medium,
                  color = palette.inkMuted,
                  modifier = Modifier
                    .clickable(onClick = onBack)
                    .padding(vertical = 8.dp),
                )
              }
            }
          }
        }
      }
      HorizontalDivider(color = hairline)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "‹ Prev",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (pagerState.currentPage > 0) palette.accent else palette.inkMuted.copy(alpha = 0.4f),
          modifier = Modifier
            .clickable(enabled = pagerState.currentPage > 0) {
              scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
            }
            .padding(vertical = 4.dp, horizontal = 6.dp),
        )
        Text(
          text = "Page ${pagerState.currentPage + 1} of $totalPages",
          fontSize = 12.sp,
          color = palette.inkMuted,
        )
        Text(
          text = "Next ›",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = if (pagerState.currentPage < totalPages - 1) palette.accent else palette.inkMuted.copy(alpha = 0.4f),
          modifier = Modifier
            .clickable(enabled = pagerState.currentPage < totalPages - 1) {
              scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            }
            .padding(vertical = 4.dp, horizontal = 6.dp),
        )
      }
    } else {
    LazyColumn(
      state = listState,
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(horizontal = 26.dp, vertical = 26.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      // Book Title Page Header (index 0)
      item(key = "book_title_header") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val bookBadge = if (snapshot.run.sagaBookNumber > 1) {
            "CHRONICLE · BOOK ${snapshot.run.sagaBookNumber}"
          } else {
            "CHRONICLE"
          }
          Text(
            text = bookBadge,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = palette.accent,
          )
          Text(
            text = snapshot.run.title,
            style = EchoesType.titleSerif.copy(fontSize = 27.sp, lineHeight = 33.sp),
            color = palette.ink,
          )
          Text(
            text = "Lived as ${snapshot.character.name} (${snapshot.character.pronouns})",
            fontSize = 13.5.sp,
            color = palette.inkMuted,
          )
          Spacer(Modifier.height(6.dp))
          HorizontalDivider(color = hairline)
        }
      }

      if (isLoading && readerItems.isEmpty()) {
        item(key = "loading_book") {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = "Opening your saved pages...",
              fontSize = 14.sp,
              fontStyle = FontStyle.Italic,
              color = palette.inkMuted,
            )
          }
        }
      } else if (readerItems.isEmpty()) {
        item(key = "empty_book") {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "No pages cached locally yet.",
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
              color = palette.ink,
            )
            Text(
              text = "Reconnect to download your archived chapters from the cloud.",
              fontSize = 13.5.sp,
              color = palette.inkMuted,
            )
          }
        }
      } else {
        items(
          items = readerItems,
          key = { item ->
            when (item) {
              is BookReaderItem.ChapterHeader -> "ch_${item.chapterNumber}"
              is BookReaderItem.ProseTurn -> "turn_${item.turn.id}"
              is BookReaderItem.EpilogueBlock -> "epilogue"
            }
          },
        ) { item ->
          when (item) {
            is BookReaderItem.ChapterHeader -> {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 12.dp, bottom = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "CHAPTER ${item.chapterNumber}",
                  fontSize = 11.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.2.sp,
                  color = palette.accent,
                )
                if (!item.title.equals("Chapter ${item.chapterNumber}", ignoreCase = true)) {
                  Text(
                    text = item.title,
                    style = EchoesType.titleSerif.copy(fontSize = 21.sp, lineHeight = 27.sp),
                    color = palette.ink,
                  )
                }
              }
            }

            is BookReaderItem.ProseTurn -> {
              val t = item.turn
              Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (!t.artifactBody.isNullOrBlank()) {
                  Column(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(10.dp))
                      .background(palette.cardMuted)
                      .padding(horizontal = 18.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                  ) {
                    if (!t.artifactTitle.isNullOrBlank()) {
                      Text(
                        text = t.artifactTitle,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                      )
                    }
                    Text(
                      text = formatInlineItalics(t.artifactBody),
                      style = EchoesType.prose(settings.proseSizeSp - 1f).copy(
                        lineHeight = (settings.proseSizeSp * 1.48f).sp,
                        fontStyle = FontStyle.Italic,
                      ),
                      color = palette.ink,
                    )
                  }
                }
                if (t.proseText.isNotBlank()) {
                  Text(
                    text = formatInlineItalics(t.proseText),
                    style = EchoesType.prose(settings.proseSizeSp),
                    color = palette.ink,
                  )
                }
              }
            }

            is BookReaderItem.EpilogueBlock -> {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                HorizontalDivider(color = hairline)
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "EPILOGUE",
                  fontSize = 11.5.sp,
                  fontWeight = FontWeight.Bold,
                  letterSpacing = 1.2.sp,
                  color = palette.accent,
                )
                Text(
                  text = formatInlineItalics(item.prose),
                  style = EchoesType.prose(settings.proseSizeSp),
                  color = palette.ink,
                )
              }
            }
          }
        }
      }

      // End of Book Footer Actions
      item(key = "reader_footer") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          HorizontalDivider(color = hairline)
          Spacer(Modifier.height(4.dp))
          if (snapshot.run.id != "orim_guide" &&
                snapshot.run.protagonistFate != "FALLEN" &&
                snapshot.run.endingOutcome != "EARLY_DEATH"
              ) {
            Button(
              onClick = onContinueSaga,
              colors = ButtonDefaults.buttonColors(
                containerColor = palette.accent,
                contentColor = palette.onAccent,
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            ) {
              Text(
                text = "Continue Saga · Book ${snapshot.run.sagaBookNumber + 1}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "Export PDF",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accent,
              modifier = Modifier
                .clickable(onClick = onExportStory)
                .padding(vertical = 8.dp),
            )
            Text(
              text = "Back to Library",
              fontSize = 14.sp,
              fontWeight = FontWeight.Medium,
              color = palette.inkMuted,
              modifier = Modifier
                .clickable(onClick = onBack)
                .padding(vertical = 8.dp),
            )
          }
        }
      }
    }
    }
  }

  // Chapter Jump Bottom Sheet
  if (showChaptersSheet) {
    ModalBottomSheet(
      onDismissRequest = { showChaptersSheet = false },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 12.dp)
          .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Jump to Chapter",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
        Spacer(Modifier.height(6.dp))
        chapterTargets.forEach { (label, targetIdx) ->
          HorizontalDivider(color = hairline)
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                showChaptersSheet = false
                scope.launch {
                  if (settings.bookReaderPagedMode) {
                    pagerState.animateScrollToPage(targetIdx.coerceIn(0, totalPages - 1))
                  } else {
                    listState.animateScrollToItem(targetIdx)
                  }
                }
              }
              .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = label,
              fontSize = 15.sp,
              fontWeight = FontWeight.Medium,
              color = palette.ink,
            )
            Text(
              text = "Read ›",
              fontSize = 13.sp,
              color = palette.accent,
            )
          }
        }
        Spacer(Modifier.height(10.dp))
      }
    }
  }

  // Aa Reading Comfort Sheet
  if (showReaderSheet) {
    val sizePresets = listOf(15f to "Small", 17f to "Medium", 19f to "Large", 22f to "Extra")
    ModalBottomSheet(
      onDismissRequest = { showReaderSheet = false },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 12.dp)
          .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        Text(
          text = "Reading Comfort",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Theme", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = palette.ink)
          Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(
              ReadingTheme.AUTO,
              ReadingTheme.PAPER,
              ReadingTheme.STONE,
              ReadingTheme.MIDNIGHT,
            ).forEach { theme ->
              val swatch = com.echoesofchoice.app.ui.theme.themeSwatchColor(theme)
              val selected = settings.theme == theme
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.clickable { onUpdateSettings { it.copy(theme = theme) } },
              ) {
                Box(
                  modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(swatch)
                    .border(
                      width = if (selected) 2.5.dp else 1.dp,
                      color = if (selected) palette.accent else hairline,
                      shape = CircleShape,
                    ),
                )
                Text(
                  text = theme.label,
                  fontSize = 11.sp,
                  fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                  color = if (selected) palette.accent else palette.inkMuted,
                )
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Text Size", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = palette.ink)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            sizePresets.forEach { (spVal, label) ->
              val selected = kotlin.math.abs(settings.proseSizeSp - spVal) < 0.8f
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (selected) palette.accent else palette.cardMuted)
                  .clickable { onUpdateSettings { it.copy(proseSizeSp = spVal) } }
                  .padding(horizontal = 12.dp, vertical = 7.dp),
              ) {
                Text(
                  text = label,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) palette.onAccent else palette.ink,
                )
              }
            }
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Reading Mode", fontSize = 14.5.sp, fontWeight = FontWeight.Medium, color = palette.ink)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(false to "Scroll", true to "Page-Turn").forEach { (paged, label) ->
              val selected = settings.bookReaderPagedMode == paged
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (selected) palette.accent else palette.cardMuted)
                  .clickable { onUpdateSettings { it.copy(bookReaderPagedMode = paged) } }
                  .padding(horizontal = 12.dp, vertical = 7.dp),
              ) {
                Text(
                  text = label,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) palette.onAccent else palette.ink,
                )
              }
            }
          }
        }
        Spacer(Modifier.height(8.dp))
      }
    }
  }
}
