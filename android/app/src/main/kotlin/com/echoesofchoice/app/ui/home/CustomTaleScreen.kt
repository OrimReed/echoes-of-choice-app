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
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTaleScreen(
  initialName: String = "",
  initialPronouns: String = "They/Them",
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
  var pronouns by remember { mutableStateOf(initialPronouns.ifBlank { "They/Them" }) }
  var storySpark by remember { mutableStateOf("") }
  var storyLength by remember { mutableStateOf(StoryLength.FULL) }
  var stakesMode by remember { mutableStateOf(StakesMode.STANDARD) }
  var primaryGenre by remember { mutableStateOf<String?>(null) }
  var secondaryGenre by remember { mutableStateOf<String?>(null) }
  var customPrimaryGenre by remember { mutableStateOf("") }
  var customSecondaryGenre by remember { mutableStateOf("") }
  var pickingGenreSlot by remember { mutableStateOf<Int?>(null) }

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
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = "What kind of story are we telling?",
              style = EchoesType.titleSerif.copy(fontSize = 23.sp, lineHeight = 29.sp),
              color = palette.ink,
            )
            Text(
              text = "Pick a genre (and optional blend), or leave on Surprise me.",
              fontSize = 14.sp,
              lineHeight = 20.sp,
              color = palette.inkMuted,
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Genre",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
            )
            ChoiceOptionRow(
              title = primaryGenre ?: "Surprise me",
              subtitle = if (primaryGenre == null) "Tap to choose a genre" else "Tap to change",
              selected = primaryGenre != null,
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
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Blend With (Optional)",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
            )
            ChoiceOptionRow(
              title = secondaryGenre ?: "None",
              subtitle = "Mix in a second tone, or pick Surprise me",
              selected = secondaryGenre != null,
              onClick = { pickingGenreSlot = 2 },
            )
            if (secondaryGenre == "Custom") {
              HairlineField(
                label = "Custom Blend",
                value = customSecondaryGenre,
                onValueChange = { customSecondaryGenre = it },
                placeholder = "e.g., Political Intrigue, Cozy Comedy...",
                singleLine = true,
              )
            }
          }

          HairlineField(
            label = "What do you have in mind? (Optional · ${storySpark.length}/300)",
            value = storySpark,
            onValueChange = { storySpark = it.take(300) },
            placeholder = "Pitch a character, a 'what if...', a real-life era, or your own twist on a favorite movie or book...",
            singleLine = false,
            minLines = 3,
          )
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
            listOf("He/Him", "She/Her", "They/Them").forEach { option ->
              ChoiceOptionRow(
                title = option,
                subtitle = null,
                selected = pronouns == option,
                onClick = { pronouns = option },
              )
            }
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

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Story Length",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
            )
            ChoiceOptionRow(
              title = "Short Tale (3 Chapters)",
              subtitle = "A tighter, faster-moving arc you can finish in one sitting.",
              selected = storyLength == StoryLength.SHORT,
              onClick = { storyLength = StoryLength.SHORT },
            )
            ChoiceOptionRow(
              title = "Full Story (5 Chapters)",
              subtitle = "A complete multi-chapter journey with room to grow.",
              selected = storyLength == StoryLength.FULL,
              onClick = { storyLength = StoryLength.FULL },
            )
            ChoiceOptionRow(
              title = "Epic Saga (8 Chapters)",
              subtitle = "A sweeping, long-form chronicle for deep rivalries and slow-burn arcs.",
              selected = storyLength == StoryLength.EPIC,
              onClick = { storyLength = StoryLength.EPIC },
            )
          }

          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Difficulty",
              fontSize = 13.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.inkMuted,
            )
            ChoiceOptionRow(
              title = "Forgiving",
              subtitle = "Gentle odds—focus on story, dialogue, and exploration.",
              selected = stakesMode == StakesMode.CASUAL,
              onClick = { stakesMode = StakesMode.CASUAL },
            )
            ChoiceOptionRow(
              title = "Balanced",
              subtitle = "Fair risks where your choices and skills shape the outcome.",
              selected = stakesMode == StakesMode.STANDARD,
              onClick = { stakesMode = StakesMode.STANDARD },
            )
            ChoiceOptionRow(
              title = "High Stakes",
              subtitle = "Tougher odds—mistakes stick and can turn fatal.",
              selected = stakesMode == StakesMode.UNFORGIVING,
              onClick = { stakesMode = StakesMode.UNFORGIVING },
            )
          }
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
            val chosen = listOfNotNull(resolvedPrimary, resolvedSecondary).distinct()
            onStart(playerName, pronouns, storySpark.trim(), chosen, storyLength, stakesMode)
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
          text = if (slot == 1) "Choose Genre" else "Blend With",
          style = EchoesType.titleSerif.copy(fontSize = 20.sp),
          color = palette.ink,
        )
        ChoiceOptionRow(
          title = if (slot == 1) "Surprise me" else "None",
          subtitle = null,
          selected = if (slot == 1) primaryGenre == null else secondaryGenre == null,
          onClick = {
            if (slot == 1) primaryGenre = null else secondaryGenre = null
            pickingGenreSlot = null
          },
        )
        if (slot == 2) {
          ChoiceOptionRow(
            title = "Surprise me",
            subtitle = "Pair with a random second tone",
            selected = secondaryGenre == "Surprise me",
            onClick = {
              secondaryGenre = "Surprise me"
              pickingGenreSlot = null
            },
          )
        }
        ChoiceOptionRow(
          title = "Custom",
          subtitle = "Type any genre or setting you want",
          selected = if (slot == 1) primaryGenre == "Custom" else secondaryGenre == "Custom",
          onClick = {
            if (slot == 1) primaryGenre = "Custom" else secondaryGenre = "Custom"
            pickingGenreSlot = null
          },
        )
        availableGenres.forEach { g ->
          ChoiceOptionRow(
            title = g,
            subtitle = null,
            selected = if (slot == 1) primaryGenre == g else secondaryGenre == g,
            onClick = {
              if (slot == 1) {
                primaryGenre = g
                if (secondaryGenre == g) secondaryGenre = null
              } else {
                secondaryGenre = g
              }
              pickingGenreSlot = null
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
private fun HairlineField(
  label: String,
  value: String,
  onValueChange: (String) -> Unit,
  placeholder: String,
  singleLine: Boolean,
  minLines: Int = 1,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.14f)

  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(
      text = label,
      fontSize = 13.sp,
      fontWeight = FontWeight.SemiBold,
      color = palette.inkMuted,
    )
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
  }
}
