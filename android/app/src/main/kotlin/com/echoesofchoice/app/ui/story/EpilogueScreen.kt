package com.echoesofchoice.app.ui.story

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.TurnRecord
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun EpilogueScreen(
  snapshot: FullSaveSnapshot,
  finalTurn: TurnRecord?,
  proseSizeSp: Float,
  onReadBook: () -> Unit,
  onExportStory: () -> Unit,
  onContinueSaga: () -> Unit,
  onFreshTimeline: (() -> Unit)? = null,
  onBackToLibrary: () -> Unit,
) {
  BackHandler(onBack = onBackToLibrary)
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
          .clickable(onClick = onBackToLibrary)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "The End",
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = palette.accent,
      )
    }

    HorizontalDivider(color = hairline)

    LazyColumn(
      modifier = Modifier.weight(1f),
      contentPadding = PaddingValues(horizontal = 26.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          if (snapshot.run.endingTitle.isNotBlank()) {
            Text(
              text = snapshot.run.endingTitle.uppercase(),
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.sp,
              color = palette.accent,
            )
          }
          Text(
            text = snapshot.run.title,
            style = EchoesType.titleSerif.copy(fontSize = 25.sp, lineHeight = 31.sp),
            color = palette.ink,
          )
          Text(
            text = "Played as ${snapshot.character.name}",
            fontSize = 13.5.sp,
            color = palette.inkMuted,
          )
        }
      }

      val epilogueBody = snapshot.run.epilogueProse.trim()
        .ifBlank { finalTurn?.proseText?.trim().orEmpty() }
      if (epilogueBody.isNotBlank()) {
        item {
          Text(
            text = formatInlineItalics(epilogueBody),
            style = EchoesType.prose(proseSizeSp),
            color = palette.ink,
          )
        }
      }

      val highlights = snapshot.run.echoesHighlights.ifEmpty {
        snapshot.actSummaries.take(3).map { "Act ${it.actNumber}: ${it.summaryText}" }
      }
      if (highlights.isNotEmpty()) {
        item {
          HorizontalDivider(color = hairline)
          Spacer(Modifier.height(16.dp))
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "HOW YOUR CHOICES ECHOED",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              color = palette.inkMuted,
            )
            highlights.forEach { line ->
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("•", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                Text(line, fontSize = 13.5.sp, lineHeight = 19.sp, color = palette.inkMuted)
              }
            }
          }
        }
      }

      val metNpcs = snapshot.npcs.filter { it.hasMet }
      if (metNpcs.isNotEmpty()) {
        item {
          HorizontalDivider(color = hairline)
          Spacer(Modifier.height(16.dp))
          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "CAST",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 0.8.sp,
              color = palette.inkMuted,
            )
            metNpcs.forEach { npc ->
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = "${npc.name} · ${npc.role}",
                  fontSize = 14.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.ink,
                )
                if (npc.relationshipNote.isNotBlank()) {
                  Text(
                    text = npc.relationshipNote,
                    fontSize = 13.5.sp,
                    lineHeight = 19.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            }
          }
        }
      }
    }

    HorizontalDivider(color = hairline)
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (snapshot.run.id != "orim_guide") {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent)
            .clickable(onClick = onContinueSaga)
            .padding(vertical = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Continue Saga · Book ${snapshot.run.sagaBookNumber + 1}",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccent,
          )
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardMuted)
            .clickable(onClick = onReadBook)
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Read Book",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.ink,
          )
        }
        Box(
          modifier = Modifier
            .weight(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardMuted)
            .clickable(onClick = onExportStory)
            .padding(vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Export PDF",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.ink,
          )
        }
        if (onFreshTimeline != null) {
          Box(
            modifier = Modifier
              .weight(1f)
              .clip(RoundedCornerShape(12.dp))
              .background(palette.cardMuted)
              .clickable(onClick = onFreshTimeline)
              .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Replay",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.ink,
            )
          }
        }
      }
    }
  }
}
