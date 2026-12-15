package com.echoesofchoice.app.ui.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.domain.StoryIntensity
import com.echoesofchoice.app.ui.AppSettings
import com.echoesofchoice.app.ui.NumberVisibility
import com.echoesofchoice.app.ui.UpdateCheckState
import com.echoesofchoice.app.ui.home.AGE_TIERS
import com.echoesofchoice.app.ui.home.ONBOARDING_GENRES
import com.echoesofchoice.app.ui.theme.DropdownChoice
import com.echoesofchoice.app.ui.theme.EchoesDropdownField
import com.echoesofchoice.app.ui.theme.EchoesSegmentedBar
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import com.echoesofchoice.app.ui.theme.ReadingTheme

private val textSizes = listOf(15f to "Small", 16.5f to "Medium", 18.5f to "Large")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  settings: AppSettings,
  appVersionLabel: String,
  updateCheckState: UpdateCheckState,
  maxAllowedIntensity: StoryIntensity = StoryIntensity.MATURE,
  ageTier: String = "ADULT_18_PLUS",
  preferredGenres: List<String> = emptyList(),
  defaultPlayerName: String = "",
  defaultPronouns: String = "They / Them",
  onSavePreferences: (String, List<String>, String, String) -> Unit = { _, _, _, _ -> },
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
  onReplayGuide: () -> Unit,
  onSendFeedback: (String, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
  onCheckForUpdates: () -> Unit,
  onOpenReleaseUrl: (String) -> Unit,
  onBack: () -> Unit,
) {
  BackHandler(onBack = onBack)
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.10f)
  var showFeedbackDialog by remember { mutableStateOf(false) }
  var feedbackDraft by remember { mutableStateOf("") }
  var feedbackStatus by remember { mutableStateOf<String?>(null) }
  var showPrefsSheet by remember { mutableStateOf(false) }
  val context = LocalContext.current
  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestPermission(),
  ) { granted ->
    onUpdateSettings { it.copy(readingRemindersEnabled = granted) }
  }

  val currentSizeLabel = textSizes.minByOrNull { kotlin.math.abs(it.first - settings.proseSizeSp) }?.second ?: "Medium"
  val intensityLabel = when (settings.intensity) {
    StoryIntensity.MILD -> "Mild"
    StoryIntensity.STANDARD -> "Standard"
    StoryIntensity.MATURE -> "Mature"
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    // Minimal Header
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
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
          .padding(vertical = 4.dp),
      )
      Text(
        text = "Settings",
        style = EchoesType.titleSerif.copy(fontSize = 18.sp),
        color = palette.ink,
      )
    }

    HorizontalDivider(color = hairline)

    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 22.dp),
      verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
      // Keep settings focused and clean (no hardcoded sample story prose)

      // 1. Reading
      Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SectionHeading("READING")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Theme", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.ink)
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            listOf(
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
        HorizontalDivider(color = hairline)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Text Size", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.ink)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            textSizes.forEach { (sizeSp, label) ->
              val selected = currentSizeLabel == label
              val shortLabel = when (label) {
                "Small" -> "S"
                "Medium" -> "M"
                "Large" -> "L"
                else -> "XL"
              }
              Box(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .background(if (selected) palette.accent else palette.cardMuted)
                  .clickable { onUpdateSettings { it.copy(proseSizeSp = sizeSp) } }
                  .padding(horizontal = 10.dp, vertical = 7.dp),
              ) {
                Text(
                  text = shortLabel,
                  fontSize = 13.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) palette.onAccent else palette.ink,
                )
              }
            }
          }
        }
        HorizontalDivider(color = hairline)
        ToggleSettingRow(
          title = "Tactile Haptics",
          subtitle = "Subtle tap on page turn",
          checked = settings.hapticsEnabled,
          onCheckedChange = { checked -> onUpdateSettings { it.copy(hapticsEnabled = checked) } },
        )
        HorizontalDivider(color = hairline)
        ToggleSettingRow(
          title = "Live Streaming",
          subtitle = "Show words as they arrive",
          checked = settings.streamLive,
          onCheckedChange = { checked -> onUpdateSettings { it.copy(streamLive = checked) } },
        )
        HorizontalDivider(color = hairline)
        ToggleSettingRow(
          title = "Reading Reminders",
          subtitle = "Gentle ping if you step away for a few days",
          checked = settings.readingRemindersEnabled,
          onCheckedChange = { checked ->
            if (!checked) {
              onUpdateSettings { it.copy(readingRemindersEnabled = false) }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
              ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
              notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
              onUpdateSettings { it.copy(readingRemindersEnabled = true) }
            }
          },
        )
        HorizontalDivider(color = hairline)
      }

      // 2. Preferences & Guide
      Column {
        SectionHeading("PREFERENCES & GUIDE")
        val ageSummary = AGE_TIERS.firstOrNull { it.first == ageTier }?.second ?: "18+"
        ValueRow(
          title = "Reading Preferences",
          value = if (preferredGenres.isEmpty()) "$ageSummary · $intensityLabel" else "$ageSummary · ${preferredGenres.size} genres",
          onClick = { showPrefsSheet = true },
        )
        HorizontalDivider(color = hairline)
        ValueRow(
          title = "Skill Numbers",
          value = settings.numberVisibility.label,
          onClick = {
            val options = NumberVisibility.entries
            val next = options[(options.indexOf(settings.numberVisibility) + 1) % options.size]
            onUpdateSettings { it.copy(numberVisibility = next) }
          },
        )
        HorizontalDivider(color = hairline)
        ValueRow(
          title = "2-Min Guide",
          value = "Replay",
          onClick = onReplayGuide,
        )
      }

      HorizontalDivider(color = hairline)

      // 3. App
      Column {
        SectionHeading("APP")
        val updateLabel = when (updateCheckState) {
          UpdateCheckState.Idle -> "Check"
          UpdateCheckState.Checking -> "Checking..."
          is UpdateCheckState.UpToDate -> "Up to date"
          is UpdateCheckState.UpdateAvailable -> "Get ${updateCheckState.latestVersion}"
          is UpdateCheckState.Error -> updateCheckState.message
        }
        ValueRow(
          title = "Updates",
          value = "$appVersionLabel · $updateLabel",
          onClick = {
            if (updateCheckState is UpdateCheckState.UpdateAvailable) {
              onOpenReleaseUrl(updateCheckState.releaseUrl)
            } else {
              onCheckForUpdates()
            }
          },
        )
        HorizontalDivider(color = hairline)
        ValueRow(
          title = "Send Feedback",
          value = "Write ›",
          onClick = {
            feedbackStatus = null
            showFeedbackDialog = true
          },
        )
      }

      Spacer(Modifier.height(12.dp))
    }
  }

  if (showFeedbackDialog) {
    AlertDialog(
      onDismissRequest = { showFeedbackDialog = false },
      containerColor = palette.card,
      title = {
        Text(
          text = "Send Feedback",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Share a bug, suggestion, or story note with the creator.",
            fontSize = 13.5.sp,
            color = palette.inkMuted,
          )
          BasicTextField(
            value = feedbackDraft,
            onValueChange = { feedbackDraft = it.take(800) },
            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            decorationBox = { inner ->
              if (feedbackDraft.isEmpty()) {
                Text(
                  text = "Write your note here...",
                  fontSize = 14.sp,
                  color = palette.inkMuted.copy(alpha = 0.6f),
                )
              }
              inner()
            },
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp),
          )
          HorizontalDivider(color = hairline)
          feedbackStatus?.let {
            Text(text = it, fontSize = 12.5.sp, color = palette.accent)
          }
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            onSendFeedback(feedbackDraft) { ok, err ->
              if (ok) {
                feedbackDraft = ""
                showFeedbackDialog = false
              } else {
                feedbackStatus = err ?: "Could not send feedback."
              }
            }
          },
        ) {
          Text("Send", color = palette.accent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        TextButton(onClick = { showFeedbackDialog = false }) {
          Text("Cancel", color = palette.inkMuted)
        }
      },
    )
  }

  if (showPrefsSheet) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var draftTier by remember(ageTier) { mutableStateOf(ageTier) }
    var draftIntensity by remember(settings.intensity) { mutableStateOf(settings.intensity) }
    var draftGenres by remember(preferredGenres) { mutableStateOf(preferredGenres.take(3)) }
    var showGenresPicker by remember { mutableStateOf(false) }
    var draftName by remember(defaultPlayerName) { mutableStateOf(defaultPlayerName) }
    var draftPronouns by remember(defaultPronouns) {
      mutableStateOf(
        when (defaultPronouns.replace(" ", "")) {
          "He/Him" -> "He / Him"
          "She/Her" -> "She / Her"
          else -> "They / Them"
        },
      )
    }

    val tierMaxIntensity = when (draftTier) {
      "UNDER_13" -> StoryIntensity.MILD
      "TEEN_13_17" -> StoryIntensity.STANDARD
      else -> StoryIntensity.MATURE
    }
    val effectiveIntensity = if (draftIntensity.ordinal > tierMaxIntensity.ordinal) tierMaxIntensity else draftIntensity

    ModalBottomSheet(
      onDismissRequest = { showPrefsSheet = false },
      sheetState = sheetState,
      containerColor = palette.canvas,
      contentColor = palette.ink,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Text(
          text = "Reading Preferences",
          style = EchoesType.titleSerif.copy(fontSize = 20.sp),
          color = palette.ink,
        )

        val ageOptions = AGE_TIERS.map { (id, label, desc) -> DropdownChoice(id, label, desc) }
        val selectedAge = ageOptions.firstOrNull { it.value == draftTier } ?: ageOptions.last()
        EchoesDropdownField(
          label = "Age Rating",
          selectedLabel = selectedAge.label,
          helperText = selectedAge.subtitle,
          options = ageOptions,
          onSelect = { newTier ->
            draftTier = newTier
            val cap = when (newTier) {
              "UNDER_13" -> StoryIntensity.MILD
              "TEEN_13_17" -> StoryIntensity.STANDARD
              else -> StoryIntensity.MATURE
            }
            if (draftIntensity.ordinal > cap.ordinal) draftIntensity = cap
          },
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "Story Intensity",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkMuted,
          )
          val allowedIntensities = StoryIntensity.entries.filter { it.ordinal <= tierMaxIntensity.ordinal }
            .ifEmpty { listOf(StoryIntensity.MILD) }
          EchoesSegmentedBar(
            options = allowedIntensities.map { mode ->
              mode to when (mode) {
                StoryIntensity.MILD -> "Mild"
                StoryIntensity.STANDARD -> "Standard"
                StoryIntensity.MATURE -> "Mature"
              }
            },
            selected = effectiveIntensity,
            onSelect = { draftIntensity = it },
          )
        }

        Column {
          HorizontalDivider(color = hairline)
          ValueRow(
            title = "Preferred Genres",
            value = if (draftGenres.isEmpty()) "Any ›" else "${draftGenres.joinToString(", ")} (${draftGenres.size}/3)",
            onClick = { showGenresPicker = !showGenresPicker },
          )
          if (showGenresPicker) {
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.padding(bottom = 12.dp),
            ) {
              ONBOARDING_GENRES.forEach { genre ->
                val selected = draftGenres.contains(genre)
                Box(
                  modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) palette.accent else palette.card)
                    .border(
                      width = 1.dp,
                      color = if (selected) palette.accent else hairline,
                      shape = RoundedCornerShape(10.dp),
                    )
                    .clickable {
                      draftGenres = if (selected) {
                        draftGenres - genre
                      } else if (draftGenres.size < 3) {
                        draftGenres + genre
                      } else {
                        draftGenres.drop(1) + genre
                      }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                  Text(
                    text = genre,
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) palette.onAccent else palette.ink,
                  )
                }
              }
            }
          }
          HorizontalDivider(color = hairline)
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Default Hero",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.inkMuted,
          )
          BasicTextField(
            value = draftName,
            onValueChange = { draftName = it.take(32) },
            singleLine = true,
            textStyle = TextStyle(fontSize = 14.5.sp, color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            decorationBox = { inner ->
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .background(palette.card)
                  .border(1.dp, hairline, RoundedCornerShape(10.dp))
                  .padding(horizontal = 14.dp, vertical = 11.dp),
              ) {
                if (draftName.isEmpty()) {
                  Text(
                    text = "Default protagonist name (optional)",
                    fontSize = 14.sp,
                    color = palette.inkMuted.copy(alpha = 0.6f),
                  )
                }
                inner()
              }
            },
          )
          EchoesSegmentedBar(
            options = listOf("He / Him" to "He / Him", "She / Her" to "She / Her", "They / Them" to "They / Them"),
            selected = draftPronouns,
            onSelect = { draftPronouns = it },
          )
        }

        Button(
          onClick = {
            onUpdateSettings { it.copy(intensity = effectiveIntensity) }
            onSavePreferences(draftTier, draftGenres, draftName.trim(), draftPronouns)
            showPrefsSheet = false
          },
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = palette.accent,
            contentColor = palette.onAccent,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        ) {
          Text(
            text = "Save Preferences",
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
          )
        }
      }
    }
  }
}

@Composable
private fun SectionHeading(text: String) {
  val palette = LocalEchoesPalette.current
  Text(
    text = text,
    fontSize = 11.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = 0.9.sp,
    color = palette.inkMuted,
    modifier = Modifier.padding(bottom = 6.dp),
  )
}

@Composable
private fun ValueRow(
  title: String,
  value: String,
  onClick: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onClick)
      .padding(vertical = 15.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      fontSize = 15.sp,
      fontWeight = FontWeight.Medium,
      color = palette.ink,
    )
    Text(
      text = value,
      fontSize = 14.sp,
      fontWeight = FontWeight.SemiBold,
      color = palette.accent,
    )
  }
}

@Composable
private fun ToggleSettingRow(
  title: String,
  subtitle: String?,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  val palette = LocalEchoesPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 10.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = palette.ink,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          fontSize = 12.5.sp,
          color = palette.inkMuted,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(
        checkedThumbColor = palette.onAccent,
        checkedTrackColor = palette.accent,
        uncheckedThumbColor = palette.inkMuted,
        uncheckedTrackColor = palette.cardMuted,
        uncheckedBorderColor = palette.ink.copy(alpha = 0.2f),
      ),
    )
  }
}
