package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.ui.theme.DropdownChoice
import com.echoesofchoice.app.ui.theme.EchoesDropdownField
import com.echoesofchoice.app.ui.theme.EchoesSegmentedBar
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@Composable
fun IdentitySetupScreen(
  template: FeaturedBookSummary,
  initialName: String,
  initialPronouns: String,
  initialStakes: StakesMode,
  initialLength: StoryLength,
  initialLoveInterest: String = "WOMAN",
  onContinueToSkills: (name: String, pronouns: String, stakes: StakesMode, length: StoryLength, loveInterest: String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  var name by remember(template.id) { mutableStateOf(initialName) }
  var pronouns by remember(template.id) { mutableStateOf(initialPronouns.ifBlank { "They/Them" }) }
  var stakes by remember(template.id) { mutableStateOf(initialStakes) }
  var length by remember(template.id) { mutableStateOf(initialLength) }
  var loveInterest by remember(template.id) { mutableStateOf(initialLoveInterest.ifBlank { "WOMAN" }) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = "Cover",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "STEP 2 OF 3",
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        color = palette.accent,
      )
    }

    HorizontalDivider(color = hairline)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      Text(
        text = template.identityPrompt,
        style = EchoesType.prose(16.5f),
        fontStyle = FontStyle.Italic,
        color = palette.ink,
      )

      HorizontalDivider(color = hairline)

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Your Name", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.inkMuted)
        BasicTextField(
          value = name,
          onValueChange = { name = it },
          singleLine = true,
          textStyle = TextStyle(fontSize = 16.sp, color = palette.ink),
          cursorBrush = SolidColor(palette.accent),
          decorationBox = { inner ->
            Box(Modifier.padding(vertical = 8.dp)) {
              if (name.isEmpty()) {
                Text("Leave blank for a fitting name", fontSize = 16.sp, color = palette.inkMuted.copy(alpha = 0.6f))
              }
              inner()
            }
          },
        )
        HorizontalDivider(color = hairline)
      }

      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Pronouns", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.inkMuted)
        EchoesSegmentedBar(
          options = listOf("He/Him" to "He / Him", "She/Her" to "She / Her", "They/Them" to "They / Them"),
          selected = pronouns,
          onSelect = { pronouns = it },
        )
      }

      if (template.id == "the_second_invitation") {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Your Ex", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = palette.inkMuted)
          IdentitySelectRow(
            title = "Claire Brooks (Woman)",
            subtitle = "Your ex—packing up the Linden Street apartment you used to share.",
            selected = loveInterest == "WOMAN",
            onClick = { loveInterest = "WOMAN" },
          )
          IdentitySelectRow(
            title = "Lucas Brooks (Man)",
            subtitle = "Your ex—packing up the Linden Street apartment you used to share.",
            selected = loveInterest == "MAN",
            onClick = { loveInterest = "MAN" },
          )
        }
      }

      val lengthOptions = listOf(
        DropdownChoice(StoryLength.SHORT, "Short Tale (3 Chapters)", "A tighter, faster-moving arc you can finish in one sitting."),
        DropdownChoice(StoryLength.FULL, "Full Story (5 Chapters)", "A complete multi-chapter journey with room for deeper bonds."),
        DropdownChoice(StoryLength.EPIC, "Epic Saga (8 Chapters)", "A sweeping, long-form chronicle with room for slow-burn intrigue."),
      )
      val selectedLength = lengthOptions.first { it.value == length }
      EchoesDropdownField(
        label = "Story Length",
        selectedLabel = selectedLength.label,
        helperText = selectedLength.subtitle,
        options = lengthOptions,
        onSelect = { length = it },
      )

      val stakesOptions = listOf(
        DropdownChoice(StakesMode.CASUAL, "Casual", "Forgiving odds—focus on story and roleplay."),
        DropdownChoice(StakesMode.STANDARD, "Standard", "Balanced risks where your skills and choices really matter."),
        DropdownChoice(StakesMode.UNFORGIVING, "Hardcore", "Tougher odds and sharper consequences for mistakes."),
      )
      val selectedStakes = stakesOptions.first { it.value == stakes }
      EchoesDropdownField(
        label = "Difficulty",
        selectedLabel = selectedStakes.label,
        helperText = selectedStakes.subtitle,
        options = stakesOptions,
        onSelect = { stakes = it },
      )
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
      Button(
        onClick = { onContinueToSkills(name.trim(), pronouns, stakes, length, loveInterest) },
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
      ) {
        Text(
          text = "Continue",
          fontSize = 15.5.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.card,
        )
      }
    }
  }
}

@Composable
private fun IdentitySelectRow(
  title: String,
  subtitle: String?,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(if (selected) palette.accent.copy(alpha = 0.12f) else palette.glassSurface)
      .border(
        width = 1.dp,
        color = if (selected) palette.accent else hairline,
        shape = RoundedCornerShape(12.dp),
      )
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Text(
      text = title,
      fontSize = 14.5.sp,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
      color = if (selected) palette.accent else palette.ink,
    )
    if (!subtitle.isNullOrBlank()) {
      Text(
        text = subtitle,
        fontSize = 12.5.sp,
        lineHeight = 17.sp,
        color = palette.inkMuted,
      )
    }
  }
}
