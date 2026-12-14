package com.echoesofchoice.app.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SequelSetupSheet(
  snapshot: FullSaveSnapshot,
  onDismiss: () -> Unit,
  onConfirm: (timeSkip: String, direction: String, length: StoryLength) -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val nextBookNum = snapshot.run.sagaBookNumber + 1

  var timeSkip by remember { mutableStateOf("DAYS_LATER") }
  var direction by remember { mutableStateOf("") }
  var storyLength by remember { mutableStateOf(snapshot.run.storyLength) }

  val recap = remember(snapshot.run.id, snapshot.run.epilogueProse, snapshot.run.premise) {
    snapshot.run.epilogueProse.trim().ifBlank { snapshot.run.premise.trim() }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    containerColor = palette.card,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 10.dp)
        .navigationBarsPadding()
        .imePadding(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "CONTINUE SAGA · BOOK $nextBookNum",
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 1.0.sp,
          color = palette.accent,
        )
        Text(
          text = "Begin the next chapter of ${snapshot.character.name}'s story",
          style = EchoesType.titleSerif.copy(fontSize = 20.sp, lineHeight = 25.sp),
          color = palette.ink,
        )
      }

      if (recap.isNotBlank()) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardMuted)
            .padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "WHERE BOOK ${snapshot.run.sagaBookNumber} ENDED",
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = palette.inkMuted,
          )
          Text(
            text = recap,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontStyle = FontStyle.Italic,
            color = palette.ink,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "When does Book $nextBookNum open?",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.ink,
        )
        listOf(
          "IMMEDIATE" to "Right after Book ${snapshot.run.sagaBookNumber} ends",
          "DAYS_LATER" to "Days or weeks later",
          "YEARS_LATER" to "A few years later",
        ).forEach { (key, label) ->
          val selected = timeSkip == key
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(10.dp))
              .background(if (selected) palette.accent.copy(alpha = 0.14f) else palette.cardMuted)
              .border(
                width = 1.dp,
                color = if (selected) palette.accent else hairline,
                shape = RoundedCornerShape(10.dp),
              )
              .clickable { timeSkip = key }
              .padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = label,
              fontSize = 14.sp,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
              color = palette.ink,
            )
            if (selected) {
              Text("Selected", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Where should Book $nextBookNum go? (Optional · ${direction.length}/300)",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.ink,
        )
        BasicTextField(
          value = direction,
          onValueChange = { direction = it.take(300) },
          textStyle = TextStyle(fontSize = 14.5.sp, lineHeight = 20.sp, color = palette.ink),
          cursorBrush = SolidColor(palette.accent),
          decorationBox = { inner ->
            if (direction.isEmpty()) {
              Text(
                text = "e.g. Rebuild the keep, sail west, or leave blank for a fresh turn...",
                fontSize = 14.sp,
                color = palette.inkMuted.copy(alpha = 0.65f),
              )
            }
            inner()
          },
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        )
        HorizontalDivider(color = hairline)
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "Book Length",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.ink,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(
            StoryLength.SHORT to "Short (3 Ch.)",
            StoryLength.FULL to "Full (5 Ch.)",
            StoryLength.EPIC to "Epic (8 Ch.)",
          ).forEach { (len, label) ->
            val selected = storyLength == len
            Box(
              modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) palette.accent else palette.cardMuted)
                .clickable { storyLength = len }
                .padding(vertical = 10.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) palette.onAccent else palette.ink,
              )
            }
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .weight(0.38f)
            .clip(RoundedCornerShape(12.dp))
            .background(palette.cardMuted)
            .clickable(onClick = onDismiss)
            .padding(vertical = 14.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text("Cancel", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = palette.inkMuted)
        }
        Button(
          onClick = { onConfirm(timeSkip, direction.trim(), storyLength) },
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(0.62f)
            .height(48.dp),
        ) {
          Text(
            text = "Begin Book $nextBookNum",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Spacer(Modifier.height(6.dp))
    }
  }
}
