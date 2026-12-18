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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.StakesMode
import com.echoesofchoice.app.domain.StoryLength
import com.echoesofchoice.app.ui.theme.DropdownChoice
import com.echoesofchoice.app.ui.theme.EchoesDropdownField
import com.echoesofchoice.app.ui.theme.EchoesSegmentedBar
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTaleScreen(
  initialName: String = "",
  initialPronouns: String = "He/Him",
  onBack: () -> Unit,
  onStart: (
    playerName: String,
    pronouns: String,
    pitch: String,
    genres: List<String>,
    storyLength: StoryLength,
    stakesMode: StakesMode,
  ) -> Unit,
) {
  var step by remember { mutableIntStateOf(0) }
  var playerName by remember { mutableStateOf(initialName) }
  var pronouns by remember { mutableStateOf(if (initialPronouns.startsWith("She", ignoreCase = true)) "She/Her" else "He/Him") }
  var storySpark by remember { mutableStateOf("") }
  var storyLength by remember { mutableStateOf(StoryLength.FULL) }
  var stakesMode by remember { mutableStateOf(StakesMode.STANDARD) }
  var primaryGenre by remember { mutableStateOf<String?>(null) }
  var secondaryGenre by remember { mutableStateOf<String?>(null) }
  var tertiaryGenre by remember { mutableStateOf<String?>(null) }
  var showSubgenre1 by remember { mutableStateOf(false) }
  var showSubgenre2 by remember { mutableStateOf(false) }
  var customPrimaryGenre by remember { mutableStateOf("") }
  var customSecondaryGenre by remember { mutableStateOf("") }
  var customTertiaryGenre by remember { mutableStateOf("") }
  var pickingGenreSlot by remember { mutableStateOf<Int?>(null) }
  var selectedSetting by remember { mutableStateOf<String?>(null) }
  var customSetting by remember { mutableStateOf("") }
  var pickingSetting by remember { mutableStateOf(false) }

  val settingPresets = listOf(
    "West Africa / Nigeria",
    "East Asia",
    "Europe",
    "Middle East",
    "Americas",
    "Original World",
  )

  fun goBack() {
    if (step > 0) step -= 1 else onBack()
  }

  BackHandler(onBack = ::goBack)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val availableGenres = listOf(
    "History", "Medieval", "Mystery", "Crime", "Drama",
    "Sci-Fi", "Fantasy", "Romance", "Thriller", "Horror",
    "Survival", "Competition", "Adventure", "Slice-of-Life",
  )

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
        text = if (step == 0) "Library" else "Back",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = ::goBack)
          .padding(vertical = 4.dp),
      )
      Text(
        text = "Custom Story",
        style = EchoesType.titleSerif.copy(fontSize = 18.sp),
        color = palette.ink,
      )
      Text(
        text = "${step + 1} / 3",
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.accent,
      )
    }

    HorizontalDivider(color = hairline)

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      when (step) {
        0 -> {
          Text(
            text = "Pitch your story",
            style = EchoesType.titleSerif.copy(fontSize = 23.sp, lineHeight = 29.sp),
            color = palette.ink,
          )

          HairlineField(
            label = null,
            value = storySpark,
            onValueChange = { storySpark = it.take(600) },
            placeholder = "A Lagos doctor in Harmattan, a locked-room mystery, or your own 'what if...' twist...",
            singleLine = false,
            minLines = 3,
            trailingHint = "${storySpark.length}/600",
          )

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            HairlineSelectorRow(
              label = "Genre",
              value = primaryGenre ?: "Surprise me",
              highlighted = primaryGenre != null,
              onClick = { pickingGenreSlot = 1 },
            )
            if (primaryGenre == "Custom") {
              HairlineField(
                label = "Custom Genre",
                value = customPrimaryGenre,
                onValueChange = { customPrimaryGenre = it },
                placeholder = "e.g., Medical Drama, African Mythology, Cold War...",
                singleLine = true,
              )
            }

            if (showSubgenre1) {
              HairlineSelectorRow(
                label = "Subgenre",
                value = secondaryGenre ?: "None",
                highlighted = secondaryGenre != null,
                onClick = { pickingGenreSlot = 2 },
                onRemove = {
                  secondaryGenre = tertiaryGenre
                  customSecondaryGenre = customTertiaryGenre
                  tertiaryGenre = null
                  customTertiaryGenre = ""
                  if (showSubgenre2) {
                    showSubgenre2 = false
                  } else {
                    showSubgenre1 = false
                  }
                },
              )
              if (secondaryGenre == "Custom") {
                HairlineField(
                  label = "Custom Subgenre",
                  value = customSecondaryGenre,
                  onValueChange = { customSecondaryGenre = it },
                  placeholder = "e.g., Political Intrigue, Cozy Comedy...",
                  singleLine = true,
                )
              }
            }

            if (showSubgenre2) {
              HairlineSelectorRow(
                label = "Subgenre 2",
                value = tertiaryGenre ?: "None",
                highlighted = tertiaryGenre != null,
                onClick = { pickingGenreSlot = 3 },
                onRemove = {
                  tertiaryGenre = null
                  customTertiaryGenre = ""
                  showSubgenre2 = false
                },
              )
              if (tertiaryGenre == "Custom") {
                HairlineField(
                  label = "Custom Subgenre 2",
                  value = customTertiaryGenre,
                  onValueChange = { customTertiaryGenre = it },
                  placeholder = "e.g., Mystery, Survival...",
                  singleLine = true,
                )
              }
            }

            if (!showSubgenre1 || !showSubgenre2) {
              Text(
                text = "+ Add subgenre",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.inkMuted,
                modifier = Modifier
                  .clickable {
                    if (!showSubgenre1) {
                      showSubgenre1 = true
                      pickingGenreSlot = 2
                    } else if (!showSubgenre2) {
                      showSubgenre2 = true
                      pickingGenreSlot = 3
                    }
                  }
                  .padding(vertical = 6.dp),
              )
            }

            HairlineSelectorRow(
              label = "Setting",
              value = selectedSetting ?: "Anywhere",
              highlighted = selectedSetting != null,
              onClick = { pickingSetting = true },
            )
            if (selectedSetting == "Custom") {
              HairlineField(
                label = "Place & Season",
                value = customSetting,
                onValueChange = { customSetting = it.take(80) },
                placeholder = "e.g., Lagos in Harmattan, 1920s Cairo...",
                singleLine = true,
              )
            }
          }
        }

        1 -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "Who are you in this world?",
              style = EchoesType.titleSerif.copy(fontSize = 23.sp, lineHeight = 29.sp),
              color = palette.ink,
            )
            Text(
              text = "Choose how characters address you.",
              fontSize = 14.sp,
              lineHeight = 20.sp,
              color = palette.inkMuted,
            )
          }

          Text(
            text = "Your Name",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkMuted,
          )
          HairlineField(
            label = "",
            value = playerName,
            onValueChange = { playerName = it },
            placeholder = "Leave blank for a fitting name",
            singleLine = true,
          )

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Pronouns",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
            )
            EchoesSegmentedBar(
              options = listOf("He/Him" to "He / Him", "She/Her" to "She / Her"),
              selected = pronouns,
              onSelect = { pronouns = it },
            )
          }
        }

        else -> {
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "How should this journey feel?",
              style = EchoesType.titleSerif.copy(fontSize = 23.sp, lineHeight = 29.sp),
              color = palette.ink,
            )
            Text(
              text = "Set the length and how forgiving the odds are.",
              fontSize = 14.sp,
              lineHeight = 20.sp,
              color = palette.inkMuted,
            )
          }

          val lengthOptions = listOf(
            DropdownChoice(StoryLength.SHORT, "Short Tale (3 Chapters)", "A tighter, faster-moving arc you can finish in one sitting."),
            DropdownChoice(StoryLength.FULL, "Full Story (5 Chapters)", "A complete multi-chapter journey with room to grow."),
            DropdownChoice(StoryLength.EPIC, "Epic Saga (8 Chapters)", "A sweeping, long-form chronicle for deep rivalries and slow-burn arcs."),
          )
          val selectedLength = lengthOptions.first { it.value == storyLength }
          EchoesDropdownField(
            label = "Story Length",
            selectedLabel = selectedLength.label,
            helperText = selectedLength.subtitle,
            options = lengthOptions,
            onSelect = { storyLength = it },
          )

          val stakesOptions = listOf(
            DropdownChoice(StakesMode.CASUAL, "Forgiving", "Gentle odds—focus on story, dialogue, and exploration."),
            DropdownChoice(StakesMode.STANDARD, "Balanced", "Fair risks where your choices and skills shape the outcome."),
            DropdownChoice(StakesMode.UNFORGIVING, "High Stakes", "Tougher odds—mistakes stick and can turn fatal."),
          )
          val selectedStakes = stakesOptions.first { it.value == stakesMode }
          EchoesDropdownField(
            label = "Difficulty",
            selectedLabel = selectedStakes.label,
            helperText = selectedStakes.subtitle,
            options = stakesOptions,
            onSelect = { stakesMode = it },
          )
        }
      }

      Spacer(Modifier.height(8.dp))
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 16.dp),
    ) {
      Button(
        onClick = {
          if (step < 2) {
            step += 1
          } else {
            val resolvedPrimary = when (primaryGenre) {
              "Custom" -> customPrimaryGenre.trim().takeIf { it.isNotBlank() }
              else -> primaryGenre
            }
            val resolvedSecondary = when (secondaryGenre) {
              "Custom" -> customSecondaryGenre.trim().takeIf { it.isNotBlank() }
              "Surprise me" -> availableGenres.filterNot { it == resolvedPrimary }.random()
              else -> secondaryGenre
            }
            val resolvedTertiary = when (tertiaryGenre) {
              "Custom" -> customTertiaryGenre.trim().takeIf { it.isNotBlank() }
              "Surprise me" -> availableGenres.filterNot { it == resolvedPrimary || it == resolvedSecondary }.random()
              else -> tertiaryGenre
            }
            val chosen = listOfNotNull(resolvedPrimary, resolvedSecondary, resolvedTertiary).distinct()
            val resolvedSetting = when (selectedSetting) {
              "Custom" -> customSetting.trim().takeIf { it.isNotBlank() }
              else -> selectedSetting
            }
            val finalSpark = buildString {
              if (!resolvedSetting.isNullOrBlank()) {
                append("Setting: ")
                append(resolvedSetting)
                append(". ")
              }
              append(storySpark.trim())
            }.trim()
            onStart(playerName, pronouns, finalSpark, chosen, storyLength, stakesMode)
          }
        },
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = palette.accent,
          contentColor = palette.onAccent,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp),
      ) {
        Text(
          text = if (step < 2) "Next" else "Shape World",
          fontSize = 15.5.sp,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }

  if (pickingGenreSlot != null) {
    val slot = pickingGenreSlot!!
    ModalBottomSheet(
      onDismissRequest = { pickingGenreSlot = null },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 12.dp)
          .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = when (slot) {
            1 -> "Choose Genre"
            2 -> "Choose Subgenre"
            else -> "Choose Subgenre 2"
          },
          style = EchoesType.titleSerif.copy(fontSize = 20.sp),
          color = palette.ink,
        )
        val currentSlotValue = when (slot) {
          1 -> primaryGenre
          2 -> secondaryGenre
          else -> tertiaryGenre
        }
        ChoiceOptionRow(
          title = if (slot == 1) "Surprise me" else "None",
          subtitle = null,
          selected = currentSlotValue == null,
          onClick = {
            when (slot) {
              1 -> primaryGenre = null
              2 -> secondaryGenre = null
              else -> tertiaryGenre = null
            }
            pickingGenreSlot = null
          },
        )
        if (slot > 1) {
          ChoiceOptionRow(
            title = "Surprise me",
            subtitle = "Pair with a random subgenre",
            selected = currentSlotValue == "Surprise me",
            onClick = {
              if (slot == 2) secondaryGenre = "Surprise me" else tertiaryGenre = "Surprise me"
              pickingGenreSlot = null
            },
          )
        }
        ChoiceOptionRow(
          title = "Custom",
          subtitle = "Type any genre you want",
          selected = currentSlotValue == "Custom",
          onClick = {
            when (slot) {
              1 -> primaryGenre = "Custom"
              2 -> secondaryGenre = "Custom"
              else -> tertiaryGenre = "Custom"
            }
            pickingGenreSlot = null
          },
        )
        availableGenres.forEach { g ->
          ChoiceOptionRow(
            title = g,
            subtitle = null,
            selected = currentSlotValue == g,
            onClick = {
              when (slot) {
                1 -> {
                  primaryGenre = g
                  if (secondaryGenre == g) secondaryGenre = null
                  if (tertiaryGenre == g) tertiaryGenre = null
                }
                2 -> {
                  secondaryGenre = g
                  if (tertiaryGenre == g) tertiaryGenre = null
                }
                else -> tertiaryGenre = g
              }
              pickingGenreSlot = null
            },
          )
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }

  if (pickingSetting) {
    ModalBottomSheet(
      onDismissRequest = { pickingSetting = false },
      containerColor = palette.card,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 12.dp)
          .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Choose Setting",
          style = EchoesType.titleSerif.copy(fontSize = 20.sp),
          color = palette.ink,
        )
        ChoiceOptionRow(
          title = "Anywhere",
          subtitle = "Let the story pitch decide",
          selected = selectedSetting == null,
          onClick = {
            selectedSetting = null
            pickingSetting = false
          },
        )
        ChoiceOptionRow(
          title = "Custom",
          subtitle = "Type a city, country, or season (e.g., Lagos in Harmattan)",
          selected = selectedSetting == "Custom",
          onClick = {
            selectedSetting = "Custom"
            pickingSetting = false
          },
        )
        settingPresets.forEach { s ->
          ChoiceOptionRow(
            title = s,
            subtitle = null,
            selected = selectedSetting == s,
            onClick = {
              selectedSetting = s
              pickingSetting = false
            },
          )
        }
        Spacer(Modifier.height(12.dp))
      }
    }
  }
}

@Composable
private fun ChoiceOptionRow(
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
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalArrangement = Arrangement.spacedBy(3.dp),
  ) {
    Text(
      text = title,
      fontSize = 15.sp,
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

@Composable
private fun HairlineSelectorRow(
  label: String,
  value: String,
  highlighted: Boolean,
  onClick: () -> Unit,
  onRemove: (() -> Unit)? = null,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.14f)
  Column(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = label,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
      )
      Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = value,
          fontSize = 15.sp,
          fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
          color = if (highlighted) palette.accent else palette.ink,
        )
        if (onRemove != null) {
          Text(
            text = "×",
            fontSize = 17.sp,
            color = palette.inkMuted,
            modifier = Modifier
              .clickable(onClick = onRemove)
              .padding(horizontal = 4.dp),
          )
        } else {
          Text(
            text = "›",
            fontSize = 17.sp,
            color = palette.inkMuted,
          )
        }
      }
    }
    HorizontalDivider(color = hairline)
  }
}

@Composable
private fun HairlineField(
  label: String?,
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  singleLine: Boolean,
  minLines: Int = 1,
  trailingHint: String? = null,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.14f)

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    if (!label.isNullOrBlank()) {
      Text(
        text = label,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = palette.inkMuted,
      )
    }
    BasicTextField(
      value = value,
      onValueChange = onValueChange,
      singleLine = singleLine,
      minLines = minLines,
      textStyle = TextStyle(fontSize = 15.5.sp, lineHeight = 22.sp, color = palette.ink),
      cursorBrush = SolidColor(palette.accent),
      decorationBox = { inner ->
        if (value.isEmpty()) {
          Text(
            text = placeholder,
            fontSize = 15.5.sp,
            lineHeight = 22.sp,
            color = palette.inkMuted.copy(alpha = 0.5f),
          )
        }
        inner()
      },
      modifier = Modifier
        .fillMaxWidth()
        .padding(vertical = 8.dp),
    )
    HorizontalDivider(color = hairline)
    if (!trailingHint.isNullOrBlank()) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Text(
          text = trailingHint,
          fontSize = 11.5.sp,
          color = palette.inkMuted.copy(alpha = 0.7f),
        )
      }
    }
  }
}
