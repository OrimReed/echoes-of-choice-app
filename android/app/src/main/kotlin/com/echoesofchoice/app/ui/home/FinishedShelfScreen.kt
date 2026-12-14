package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun FinishedShelfScreen(
  finishedRuns: List<FullSaveSnapshot>,
  onOpenBookReader: (FullSaveSnapshot) -> Unit,
  onExportStory: (FullSaveSnapshot) -> Unit,
  onDeleteRun: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)
  var pendingDelete by remember { mutableStateOf<FullSaveSnapshot?>(null) }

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
        text = "Finished Shelf",
        style = EchoesType.titleSerif.copy(fontSize = 19.sp),
        color = palette.ink,
      )
      Text(
        text = "${finishedRuns.size}",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
      )
    }

    HorizontalDivider(color = hairline)

    if (finishedRuns.isEmpty()) {
      Box(
        modifier = Modifier
          .weight(1f)
          .fillMaxWidth()
          .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "No finished books yet. Complete a story to keep it here.",
          fontSize = 14.5.sp,
          fontStyle = FontStyle.Italic,
          color = palette.inkMuted,
        )
      }
    } else {
      LazyColumn(
        modifier = Modifier.weight(1f),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
      ) {
        items(items = finishedRuns, key = { it.run.id }) { finished ->
          var menuOpen by remember(finished.run.id) { mutableStateOf(false) }
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onOpenBookReader(finished) }
              .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(
              modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
              verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              val sagaSuffix = if (finished.run.sagaBookNumber > 1) {
                " (Book ${finished.run.sagaBookNumber})"
              } else {
                ""
              }
              Text(
                text = "${finished.run.title}$sagaSuffix",
                style = EchoesType.titleSerif.copy(fontSize = 16.5.sp),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = "Played as ${finished.character.name}",
                fontSize = 12.5.sp,
                color = palette.inkMuted,
              )
            }
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(10.dp))
                  .background(palette.accent)
                  .clickable { onOpenBookReader(finished) }
                  .padding(horizontal = 14.dp, vertical = 7.dp),
              ) {
                Text(
                  text = "Read",
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.onAccent,
                )
              }
              Box {
                Text(
                  text = "⋮",
                  fontSize = 18.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.inkMuted,
                  modifier = Modifier
                    .clickable { menuOpen = true }
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                )
                DropdownMenu(
                  expanded = menuOpen,
                  onDismissRequest = { menuOpen = false },
                  containerColor = palette.card,
                ) {
                  DropdownMenuItem(
                    text = { Text("Export PDF", color = palette.ink) },
                    onClick = {
                      menuOpen = false
                      onExportStory(finished)
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Delete", color = palette.accent) },
                    onClick = {
                      menuOpen = false
                      pendingDelete = finished
                    },
                  )
                }
              }
            }
          }
          HorizontalDivider(color = hairline)
        }
      }
    }
  }

  pendingDelete?.let { target ->
    AlertDialog(
      onDismissRequest = { pendingDelete = null },
      containerColor = palette.card,
      title = {
        Text(
          text = "Remove from Shelf?",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
      },
      text = {
        Text(
          text = "\"${target.run.title}\" will be deleted from your library.",
          fontSize = 14.sp,
          color = palette.inkMuted,
        )
      },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteRun(target.run.id)
            pendingDelete = null
          },
        ) {
          Text("Delete", color = palette.accent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDelete = null }) {
          Text("Cancel", color = palette.inkMuted)
        }
      },
    )
  }
}
