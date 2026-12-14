package com.echoesofchoice.app.ui.story

import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ai.InkwellStatus
import com.echoesofchoice.app.domain.BeatType
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.TurnRecord
import com.echoesofchoice.app.ui.AppSettings
import com.echoesofchoice.app.ui.ChapterTransitionInfo
import com.echoesofchoice.app.ui.NumberVisibility
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette
import com.echoesofchoice.app.ui.theme.ReadingTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryScreen(
  snapshot: FullSaveSnapshot,
  turns: List<TurnRecord>,
  streamingText: String,
  isGenerating: Boolean,
  pendingActionEcho: String? = null,
  customInput: String,
  offlineBanner: String?,
  offlineBannerRetryable: Boolean = true,
  inkwellStatus: InkwellStatus = InkwellStatus(),
  isBetaOrDev: Boolean = false,
  settings: AppSettings,
  chapterTransition: ChapterTransitionInfo? = null,
  onContinueChapter: () -> Unit = {},
  onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit = {},
  onFlagPage: (String, (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(false, null) },
  onCustomInputChange: (String) -> Unit,
  onSelectChoice: (String) -> Unit,
  onSubmitCustom: (String) -> Unit,
  onRetry: () -> Unit,
  onDismissBanner: () -> Unit = {},
  onBackToLibrary: () -> Unit,
  onOpenEpilogue: () -> Unit = onBackToLibrary,
  onOpenProfile: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  BackHandler(onBack = onBackToLibrary)

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val view = LocalView.current
  val scrollState = rememberScrollState()

  val latestTurn = turns.lastOrNull()
  val isOrimGuide = snapshot.run.id == "orim_guide"
  val isContinueOnly = latestTurn?.beatType == BeatType.CONTINUE_BEAT
  val isEnding = snapshot.run.lifecycleState == RunLifecycleState.ENDING ||
    snapshot.run.lifecycleState == RunLifecycleState.COMPLETED
  val allowCustomTyping = !isContinueOnly && !isEnding && !isGenerating && (latestTurn?.allowCustomInput != false)
  var showCustomInput by remember(latestTurn?.id) { mutableStateOf(customInput.isNotBlank()) }
  var showQuickReaderSheet by remember { mutableStateOf(false) }
  var showFlagDialog by remember { mutableStateOf(false) }
  var flagDraft by remember { mutableStateOf("") }
  var flagStatus by remember { mutableStateOf<String?>(null) }
  val inputFocusRequester = remember { FocusRequester() }
  val pageAlpha = remember { Animatable(1f) }
  val openingReveal = remember { Animatable(1f) }
  var lastTurnWasStreamed by remember { mutableStateOf(false) }
  val isActOpening = latestTurn?.sceneNumber == 1 && turns.size <= 1

  BackHandler(enabled = showCustomInput) {
    showCustomInput = false
  }

  LaunchedEffect(isGenerating, streamingText) {
    if (isGenerating && streamingText.isNotBlank()) {
      lastTurnWasStreamed = true
    }
  }

  // Scroll to top and gently fade in whenever a new non-streamed page lands
  LaunchedEffect(latestTurn?.id, isGenerating) {
    if (isGenerating || !lastTurnWasStreamed) {
      scrollState.scrollTo(0)
    }
    if (!isGenerating && latestTurn != null) {
      if (lastTurnWasStreamed) {
        openingReveal.snapTo(1f)
        pageAlpha.snapTo(1f)
        lastTurnWasStreamed = false
      } else if (isActOpening) {
        pageAlpha.snapTo(1f)
        openingReveal.snapTo(0f)
        openingReveal.animateTo(
          targetValue = 1f,
          animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        )
      } else {
        openingReveal.snapTo(1f)
        pageAlpha.snapTo(0.25f)
        pageAlpha.animateTo(1f, animationSpec = tween(220))
      }
    }
  }
  LaunchedEffect(customInput) {
    if (customInput.isNotBlank()) showCustomInput = true
  }
  LaunchedEffect(showCustomInput) {
    if (showCustomInput) {
      runCatching { inputFocusRequester.requestFocus() }
    }
  }

  fun fireHaptic() {
    if (settings.hapticsEnabled) {
      view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(palette.canvas)
      .statusBarsPadding()
      .navigationBarsPadding()
      .imePadding(),
  ) {
    // Minimal Header: Library/Skip | Profile | Settings
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (isOrimGuide) "Skip to Library" else "Library",
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clickable(onClick = onBackToLibrary)
          .padding(vertical = 4.dp),
      )

      Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (!isOrimGuide) {
          val totalChapters = when (snapshot.run.storyLength) {
            com.echoesofchoice.app.domain.StoryLength.SHORT -> 3
            com.echoesofchoice.app.domain.StoryLength.FULL -> 5
            com.echoesofchoice.app.domain.StoryLength.EPIC -> 8
          }
          val currentBeat = snapshot.run.chapterSpine.firstOrNull { it.chapter == snapshot.run.currentAct }
          val chLabel = currentBeat?.label?.takeIf { it.isNotBlank() && !it.startsWith("Chapter ", true) }
          val headerProgress = if (chLabel != null) {
            "$chLabel (${snapshot.run.currentAct}/$totalChapters)"
          } else {
            "Ch. ${snapshot.run.currentAct}/$totalChapters"
          }
          Text(
            text = headerProgress,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = palette.inkMuted,
          )
        }
        Text(
          text = "Aa",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
          modifier = Modifier
            .clickable { showQuickReaderSheet = true }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        )
        Text(
          text = "Journal",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Medium,
          color = palette.ink,
          modifier = Modifier
            .clickable(onClick = onOpenProfile)
            .padding(vertical = 4.dp),
        )
      }
    }

    HorizontalDivider(color = hairline)

    // Quiet error/retry bar
    if (offlineBanner != null) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.cardMuted)
          .padding(horizontal = 24.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = offlineBanner,
          fontSize = 13.sp,
          color = palette.ink,
          modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        Text(
          text = if (offlineBannerRetryable) "Retry" else "Dismiss",
          fontSize = 13.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
          modifier = Modifier
            .clickable(onClick = if (offlineBannerRetryable) onRetry else onDismissBanner)
            .padding(vertical = 4.dp, horizontal = 4.dp),
        )
      }
      HorizontalDivider(color = hairline)
    } else if (inkwellStatus.inkPercent in 1..19) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.cardMuted.copy(alpha = 0.65f))
          .padding(horizontal = 24.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Your ink is running low.",
          fontSize = 12.sp,
          color = palette.inkMuted,
        )
      }
      HorizontalDivider(color = hairline)
    }

    // Current Page Only (Hosted-Games Page-Turn)
    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(scrollState)
        .alpha(pageAlpha.value)
        .padding(horizontal = 26.dp, vertical = 24.dp),
      verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
      if (isGenerating) {
        if (!pendingActionEcho.isNullOrBlank()) {
          Text(
            text = "“$pendingActionEcho”",
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontStyle = FontStyle.Italic,
            color = palette.inkMuted,
          )
        }
        if (streamingText.isNotBlank()) {
          Text(
            text = formatInlineItalics(streamingText),
            style = EchoesType.prose(settings.proseSizeSp),
            color = palette.ink,
          )
        }
        PageTurnBreath(color = palette.accent)
      } else if (latestTurn == null && chapterTransition != null) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "CHAPTER ${snapshot.run.currentAct}",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = palette.accent,
          )
          if (snapshot.run.chapterTitle.isNotBlank()) {
            Text(
              text = snapshot.run.chapterTitle,
              style = EchoesType.titleSerif.copy(fontSize = 22.sp, lineHeight = 28.sp),
              color = palette.ink,
            )
          }
        }
        Spacer(Modifier.height(8.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.accent)
            .clickable {
              fireHaptic()
              onContinueChapter()
            }
            .padding(vertical = 15.dp),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = "Begin ${chapterTransition.nextLabel}",
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccent,
          )
        }
      } else if (latestTurn != null) {
        val proseProgress = if (isActOpening) (openingReveal.value / 0.55f).coerceIn(0f, 1f) else 1f
        if (isActOpening && !isOrimGuide && snapshot.run.currentAct > 1) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = "CHAPTER ${snapshot.run.currentAct}",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.2.sp,
              color = palette.accent,
            )
            if (snapshot.run.chapterTitle.isNotBlank()) {
              Text(
                text = snapshot.run.chapterTitle,
                style = EchoesType.titleSerif.copy(fontSize = 22.sp, lineHeight = 28.sp),
                color = palette.ink,
              )
            }
          }
        }
        // Optional in-world artifact (letter, ledger, message) — clean typographic inset, no left border stripe
        if (!latestTurn.artifactBody.isNullOrBlank()) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .graphicsLayer {
                alpha = proseProgress
                translationY = (1f - proseProgress) * 10f
              }
              .clip(RoundedCornerShape(10.dp))
              .background(palette.cardMuted)
              .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            if (!latestTurn.artifactTitle.isNullOrBlank()) {
              Text(
                text = latestTurn.artifactTitle,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp,
                color = palette.accent,
              )
            }
            Text(
              text = latestTurn.artifactBody,
              fontSize = (settings.proseSizeSp - 1f).sp,
              lineHeight = (settings.proseSizeSp * 1.45f).sp,
              fontStyle = FontStyle.Italic,
              color = palette.ink,
            )
          }
        }

        val cue = latestTurn.outcomeCue?.trim().orEmpty()
        if (cue.isNotBlank() && settings.numberVisibility != NumberVisibility.KEEP_HIDDEN) {
          Text(
            text = cue,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.2.sp,
            color = palette.accent,
            modifier = Modifier.graphicsLayer {
              alpha = proseProgress
              translationY = (1f - proseProgress) * 10f
            },
          )
        }

        // Echo the player's action seamlessly (matches streaming state so nothing vanishes on completion)
        val echoedInput = latestTurn.playerInput?.trim().orEmpty()
        if (echoedInput.isNotBlank() && !echoedInput.startsWith("Begin Chapter", ignoreCase = true)) {
          Text(
            text = "“$echoedInput”",
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontStyle = FontStyle.Italic,
            color = palette.inkMuted,
          )
        }

        // Page Prose
        Text(
          text = formatInlineItalics(latestTurn.proseText),
          style = EchoesType.prose(settings.proseSizeSp),
          color = palette.ink,
          modifier = Modifier.graphicsLayer {
            alpha = proseProgress
            translationY = (1f - proseProgress) * 10f
          },
        )

        Spacer(Modifier.height(4.dp))

        // Choices / Chapter Break / Book Ending
        if (isEnding) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.accent)
              .clickable {
                fireHaptic()
                onOpenEpilogue()
              }
              .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Close Book",
              fontSize = 15.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.onAccent,
            )
          }
        } else if (chapterTransition != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.accent)
              .clickable {
                fireHaptic()
                onContinueChapter()
              }
              .padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Begin ${chapterTransition.nextLabel}",
              fontSize = 15.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.onAccent,
            )
          }
        } else if (isContinueOnly) {
          val rawContinue = latestTurn.choices.firstOrNull()?.trim().orEmpty()
          val continueLabel = if (rawContinue.isNotBlank() && rawContinue.split(" ").size <= 3) rawContinue else "Continue"
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.accent)
              .clickable {
                fireHaptic()
                onSelectChoice(continueLabel)
              }
              .padding(vertical = 15.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = continueLabel,
              fontSize = 15.5.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.onAccent,
            )
          }
        } else {
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (latestTurn.choices.isNotEmpty()) {
              latestTurn.choices.forEachIndexed { index, rawChoice ->
                val lockMatch = Regex("^\\[LOCKED:\\s*([^\\]]+)\\]\\s*(.+)$", RegexOption.IGNORE_CASE).find(rawChoice.trim())
                val isLocked = lockMatch != null
                val lockReason = lockMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
                val choiceText = lockMatch?.groupValues?.getOrNull(2)?.trim() ?: rawChoice

                val choiceProgress = if (isActOpening) {
                  val start = (0.32f + index * 0.14f).coerceAtMost(0.70f)
                  ((openingReveal.value - start) / 0.30f).coerceIn(0f, 1f)
                } else {
                  1f
                }
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                      alpha = if (isLocked) choiceProgress * 0.45f else choiceProgress
                      translationY = (1f - choiceProgress) * 8f
                    }
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isLocked) palette.cardMuted.copy(alpha = 0.65f) else palette.card)
                    .border(1.dp, hairline, RoundedCornerShape(12.dp))
                    .clickable(enabled = !isLocked) {
                      fireHaptic()
                      onSelectChoice(choiceText)
                    }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.Top,
                ) {
                  Box(
                    modifier = Modifier
                      .padding(top = 8.dp)
                      .size(6.dp)
                      .clip(CircleShape)
                      .background(if (isLocked) palette.inkMuted.copy(alpha = 0.45f) else palette.accent),
                  )
                  Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                  ) {
                    Text(
                      text = choiceText,
                      fontSize = 15.5.sp,
                      lineHeight = 22.sp,
                      color = if (isLocked) palette.inkMuted else palette.ink,
                    )
                    if (isLocked && lockReason.isNotBlank()) {
                      Text(
                        text = lockReason,
                        fontSize = 12.sp,
                        color = palette.inkMuted,
                      )
                    }
                  }
                  if (!isLocked) {
                    Text(
                      text = "›",
                      fontSize = 18.sp,
                      color = palette.inkMuted.copy(alpha = 0.55f),
                      modifier = Modifier.padding(top = 1.dp),
                    )
                  }
                }
              }
            }
            if (allowCustomTyping && !showCustomInput) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(palette.cardMuted.copy(alpha = 0.55f))
                  .border(1.dp, palette.accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                  .clickable { showCustomInput = true }
                  .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text(
                  text = "+",
                  fontSize = 16.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.accent,
                )
                Text(
                  text = "Write your own action",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Medium,
                  color = palette.ink.copy(alpha = 0.85f),
                )
              }
            }
          }
        }
      }
    }

    // Slim Bottom Input Bar (only shown when user taps "Write your own action")
    if (allowCustomTyping && showCustomInput) {
      HorizontalDivider(color = hairline)
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .background(palette.canvas)
          .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        BasicTextField(
          value = customInput,
          onValueChange = { onCustomInputChange(it.take(150)) },
          maxLines = 3,
          textStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, color = palette.ink),
          cursorBrush = SolidColor(palette.accent),
          decorationBox = { inner ->
            if (customInput.isEmpty()) {
              Text(
                text = "Write your own action...",
                fontSize = 15.sp,
                color = palette.inkMuted.copy(alpha = 0.55f),
              )
            }
            inner()
          },
          modifier = Modifier
            .weight(1f)
            .focusRequester(inputFocusRequester)
            .padding(vertical = 6.dp),
        )

        if (customInput.length >= 110) {
          Text(
            text = "${customInput.length}/150",
            fontSize = 11.sp,
            color = if (customInput.length >= 145) palette.accent else palette.inkMuted,
          )
        }

        val canSend = customInput.count { it.isLetterOrDigit() } >= 2
        if (!canSend) {
          Text(
            text = "Close",
            fontSize = 13.5.sp,
            color = palette.inkMuted,
            modifier = Modifier
              .clickable { showCustomInput = false }
              .padding(vertical = 6.dp, horizontal = 4.dp),
          )
        } else {
          Text(
            text = "Send",
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier
              .clickable {
                fireHaptic()
                onSubmitCustom(customInput.trim())
                showCustomInput = false
              }
              .padding(vertical = 6.dp, horizontal = 4.dp),
          )
        }
      }
    }
  }

  if (showQuickReaderSheet) {
    val sizePresets = listOf(15.5f to "S", 17.5f to "M", 19.5f to "L", 21.5f to "XL")
    ModalBottomSheet(
      onDismissRequest = { showQuickReaderSheet = false },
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
        HorizontalDivider(color = hairline)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Open All Settings",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.accent,
            modifier = Modifier
              .clickable {
                showQuickReaderSheet = false
                onOpenSettings()
              }
              .padding(vertical = 6.dp),
          )
          if (isBetaOrDev) {
            Text(
              text = "Flag This Page",
              fontSize = 13.5.sp,
              fontWeight = FontWeight.Medium,
              color = palette.inkMuted,
              modifier = Modifier
                .clickable {
                  showQuickReaderSheet = false
                  flagStatus = null
                  showFlagDialog = true
                }
                .padding(vertical = 6.dp),
            )
          }
        }
        Spacer(Modifier.height(8.dp))
      }
    }
  }

  if (showFlagDialog) {
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { showFlagDialog = false },
      containerColor = palette.card,
      title = {
        Text(
          text = "Flag This Page",
          style = EchoesType.titleSerif.copy(fontSize = 19.sp),
          color = palette.ink,
        )
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Book, chapter, and turn are attached automatically. Describe what broke:",
            fontSize = 13.sp,
            color = palette.inkMuted,
          )
          BasicTextField(
            value = flagDraft,
            onValueChange = { flagDraft = it.take(400) },
            textStyle = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            decorationBox = { inner ->
              if (flagDraft.isEmpty()) {
                Text(
                  text = "e.g., Wrong pronoun, character teleported, odd choice...",
                  fontSize = 13.5.sp,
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
          flagStatus?.let {
            Text(text = it, fontSize = 12.5.sp, color = palette.accent)
          }
        }
      },
      confirmButton = {
        androidx.compose.material3.TextButton(
          onClick = {
            onFlagPage(flagDraft) { ok, err ->
              if (ok) {
                flagDraft = ""
                showFlagDialog = false
              } else {
                flagStatus = err ?: "Could not send report."
              }
            }
          },
        ) {
          Text("Send", color = palette.accent, fontWeight = FontWeight.Bold)
        }
      },
      dismissButton = {
        androidx.compose.material3.TextButton(onClick = { showFlagDialog = false }) {
          Text("Cancel", color = palette.inkMuted)
        }
      },
    )
  }
}

@Composable
private fun PageTurnBreath(color: androidx.compose.ui.graphics.Color) {
  val transition = rememberInfiniteTransition(label = "page_breath")
  val alpha by transition.animateFloat(
    initialValue = 0.22f,
    targetValue = 0.85f,
    animationSpec = infiniteRepeatable(
      animation = tween(800),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulse",
  )
  Box(
    modifier = Modifier
      .width(44.dp)
      .height(2.dp)
      .alpha(alpha)
      .background(color),
  )
}

internal fun formatInlineItalics(raw: String): AnnotatedString {
  val cleaned = raw.replace("**", "")
  val regex = Regex("\\*([^*\\n]+)\\*")
  return buildAnnotatedString {
    var lastIndex = 0
    for (match in regex.findAll(cleaned)) {
      if (match.range.first > lastIndex) {
        append(cleaned.substring(lastIndex, match.range.first))
      }
      withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
        append(match.groupValues[1])
      }
      lastIndex = match.range.last + 1
    }
    if (lastIndex < cleaned.length) {
      append(cleaned.substring(lastIndex))
    }
  }
}
