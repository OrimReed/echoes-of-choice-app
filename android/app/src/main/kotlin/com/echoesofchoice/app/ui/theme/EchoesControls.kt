package com.echoesofchoice.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class DropdownChoice<T>(
  val value: T,
  val label: String,
  val subtitle: String? = null,
)

@Composable
fun <T> EchoesDropdownField(
  label: String? = null,
  selectedLabel: String,
  helperText: String? = null,
  options: List<DropdownChoice<T>>,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  var expanded by remember { mutableStateOf(false) }

  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.inkMuted,
      )
    }
    Box {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .clip(RoundedCornerShape(10.dp))
          .background(palette.card)
          .border(1.dp, hairline, RoundedCornerShape(10.dp))
          .clickable { expanded = true }
          .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = selectedLabel,
          fontSize = 14.5.sp,
          fontWeight = FontWeight.Medium,
          color = palette.ink,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Text(
          text = "▾",
          fontSize = 13.sp,
          fontWeight = FontWeight.Bold,
          color = palette.inkMuted,
        )
      }

      DropdownMenu(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        modifier = Modifier.background(palette.card),
      ) {
        options.forEach { opt ->
          DropdownMenuItem(
            text = {
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = opt.label,
                  fontSize = 14.sp,
                  fontWeight = if (opt.label == selectedLabel) FontWeight.Bold else FontWeight.Medium,
                  color = if (opt.label == selectedLabel) palette.accent else palette.ink,
                )
                if (!opt.subtitle.isNullOrBlank()) {
                  Text(
                    text = opt.subtitle,
                    fontSize = 11.5.sp,
                    color = palette.inkMuted,
                  )
                }
              }
            },
            onClick = {
              expanded = false
              onSelect(opt.value)
            },
          )
        }
      }
    }
    if (!helperText.isNullOrBlank()) {
      Text(
        text = helperText,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = palette.inkMuted,
      )
    }
  }
}

@Composable
fun <T> EchoesSegmentedBar(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  val palette = LocalEchoesPalette.current
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(10.dp))
      .background(palette.cardMuted)
      .padding(3.dp),
    horizontalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    options.forEach { (value, label) ->
      val isSel = value == selected
      Box(
        modifier = Modifier
          .weight(1f)
          .clip(RoundedCornerShape(8.dp))
          .background(if (isSel) palette.card else palette.cardMuted)
          .clickable { onSelect(value) }
          .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = label,
          fontSize = 12.5.sp,
          fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
          color = if (isSel) palette.accent else palette.inkMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
