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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.ExportFormat
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfExportBottomSheet(
  storyTitle: String,
  isBusy: Boolean = false,
  onDismiss: () -> Unit,
  onSaveToPhone: (ExportFormat) -> Unit,
  onSharePdf: (ExportFormat) -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  var selectedFormat by remember { mutableStateOf(ExportFormat.FINISHED_BOOK) }

  ModalBottomSheet(
    onDismissRequest = { if (!isBusy) onDismiss() },
    containerColor = palette.card,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 12.dp)
        .navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "Export \"$storyTitle\"",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
        Text(
          text = "Choose how you would like your book formatted.",
          fontSize = 13.sp,
          color = palette.inkMuted,
        )
      }

      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExportFormat.entries.forEach { format ->
          val selected = selectedFormat == format
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(if (selected) palette.accent.copy(alpha = 0.10f) else palette.cardMuted)
              .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.accent else hairline,
                shape = RoundedCornerShape(12.dp),
              )
              .clickable(enabled = !isBusy) { selectedFormat = format }
              .padding(horizontal = 16.dp, vertical = 14.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
              Text(
                text = format.label,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) palette.accent else palette.ink,
              )
              Text(
                text = format.subtitle,
                fontSize = 12.5.sp,
                lineHeight = 17.sp,
                color = palette.inkMuted,
              )
            }
          }
        }
      }

      HorizontalDivider(color = hairline)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedButton(
          onClick = { onSharePdf(selectedFormat) },
          enabled = !isBusy,
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Text(
            text = "Share PDF",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.ink,
          )
        }

        Button(
          onClick = { onSaveToPhone(selectedFormat) },
          enabled = !isBusy,
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
          ),
          modifier = Modifier
            .weight(1.25f)
            .height(48.dp),
        ) {
          Text(
            text = if (isBusy) "Saving..." else "Save to Phone",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }

      Text(
        text = "Saved files go to Downloads/Echoes of Choice/",
        fontSize = 11.5.sp,
        color = palette.inkMuted,
      )

      Spacer(Modifier.height(6.dp))
    }
  }
}
