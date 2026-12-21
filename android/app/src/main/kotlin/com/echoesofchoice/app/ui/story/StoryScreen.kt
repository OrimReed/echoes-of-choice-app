package com.echoesofchoice.app.ui.story

import android.view.HapticFeedbackConstants
import android.widget.Toast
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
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
  pendingUsedItem: com.echoesofchoice.app.domain.PocketItem? = null,
  onClearPendingUsedItem: () -> Unit = {},
  hubFeedbackBanner: String? = null,
  onClearHubFeedback: () -> Unit = {},
  onHubAction: (String) -> Unit = {},
  onHubBack: () -> Unit = {},
  onHubResumeAfterScene: () -> Unit = {},
  onHubExit: () -> Unit = {},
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
  val context = LocalContext.current
  var lastBackPressMs by remember { mutableLongStateOf(0L) }
  BackHandler {
    val now = System.currentTimeMillis()
    if (now - lastBackPressMs <= 1800L) {
      onBackToLibrary()
    } else {
      lastBackPressMs = now
      Toast.makeText(context, "Press Back again to return to Desk", Toast.LENGTH_SHORT).show()
    }
  }

  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  val view = LocalView.current
  val scrollState = rememberScrollState()

  val latestTurn = turns.lastOrNull()
  val isOrimGuide = snapshot.run.id == "orim_guide"
  val isContinueOnly = latestTurn?.beatType == BeatType.CONTINUE_BEAT
  val isEnding = snapshot.run.lifecycleState == RunLifecycleState.ENDING ||
    snapshot.run.lifecycleState == RunLifecycleState.COMPLETED
  val activeHub = snapshot.run.activeHub
  val hubNode = activeHub?.let { com.echoesofchoice.app.engine.HubEngine.currentNode(it) }
  val hubParent = activeHub?.let { com.echoesofchoice.app.engine.HubEngine.parentNode(it) }
  val isHubActive = activeHub != null && !activeHub.isPaused && !isEnding && !isGenerating

  BackHandler(enabled = isHubActive && hubParent != null) {
    onHubBack()
  }
  val allowCustomTyping = !isEnding && !isGenerating && (latestTurn?.allowCustomInput != false)
  var showQuickReaderSheet by remember { mutableStateOf(false) }
  var showFlagDialog by remember { mutableStateOf(false) }
  var flagDraft by remember { mutableStateOf("") }
  var flagStatus by remember { mutableStateOf<String?>(null) }
  val inputFocusRequester = remember { FocusRequester() }
  val pageAlpha = remember { Animatable(1f) }
  val openingReveal = remember { Animatable(1f) }
  var lastTurnWasStreamed by remember { mutableStateOf(false) }
  val isActOpening = latestTurn?.sceneNumber == 1 && turns.size <= 1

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
          animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        )
      } else {
        openingReveal.snapTo(1f)
        pageAlpha.snapTo(0.25f)
        pageAlpha.animateTo(1f, animationSpec = tween(220))
      }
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
    // Minimal Header: Library/Skip | Chapter Progress | Aa | Journal
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 24.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = if (isOrimGuide) "Skip to Library" else "Library",
        fontSize = 13.5.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        maxLines = 1,
        softWrap = false,
        modifier = Modifier
          .clickable(onClick = onBackToLibrary)
          .padding(vertical = 4.dp),
      )

      if (!isOrimGuide) {
        val totalChapters = snapshot.run.authorChapterCount?.takeIf { it > 0 } ?: when (snapshot.run.storyLength) {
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
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.End,
          modifier = Modifier.weight(1f),
        )
      } else {
        Spacer(Modifier.weight(1f))
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 8.dp),
      ) {
        Text(
          text = "Aa",
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
          color = palette.accent,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier
            .clickable { showQuickReaderSheet = true }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        )
        Text(
          text = "Journal",
          fontSize = 13.5.sp,
          fontWeight = FontWeight.Medium,
          color = palette.ink,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Visible,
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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "END OF CHAPTER ${snapshot.run.currentAct}",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.4.sp,
            color = palette.accent,
          )
          if (chapterTransition.completedLabel.isNotBlank() &&
            !chapterTransition.completedLabel.startsWith("Chapter ", ignoreCase = true)
          ) {
            Text(
              text = chapterTransition.completedLabel,
              style = EchoesType.displayTitle(snapshot.run.fontMood).copy(fontSize = 24.sp, lineHeight = 30.sp),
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
            text = "Begin Chapter ${snapshot.run.currentAct + 1}",
            fontSize = 15.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.onAccent,
          )
        }
      } else if (latestTurn != null) {
        val proseProgress = if (isActOpening) (openingReveal.value / 0.55f).coerceIn(0f, 1f) else 1f
        if (isActOpening && !isOrimGuide) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 6.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "CHAPTER ${snapshot.run.currentAct}",
              fontSize = 11.5.sp,
              fontWeight = FontWeight.Bold,
              letterSpacing = 1.5.sp,
              color = palette.accent,
            )
            val displayChapterTitle = snapshot.run.chapterTitle
              .takeIf { it.isNotBlank() && !it.startsWith("Chapter ", ignoreCase = true) }
              ?: snapshot.run.chapterSpine.firstOrNull { it.chapter == snapshot.run.currentAct }?.label
                ?.takeIf { it.isNotBlank() && !it.startsWith("Chapter ", ignoreCase = true) }
            if (!displayChapterTitle.isNullOrBlank()) {
              Text(
                text = displayChapterTitle,
                style = EchoesType.displayTitle(snapshot.run.fontMood).copy(fontSize = 26.sp, lineHeight = 32.sp),
                color = palette.ink,
              )
            }
            Box(
              modifier = Modifier
                .width(34.dp)
                .height(1.5.dp)
                .background(palette.accent.copy(alpha = 0.65f)),
            )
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
              style = EchoesType.prose(settings.proseSizeSp - 1f).copy(
                lineHeight = (settings.proseSizeSp * 1.48f).sp,
                fontStyle = FontStyle.Italic,
              ),
              color = palette.ink,
            )
          }
        }

        // Echo the player's action first (strip redundant outer quotes so dialogue choices don't double-quote)
        val echoedInput = latestTurn.playerInput?.trim().orEmpty()
        if (echoedInput.isNotBlank() && !echoedInput.startsWith("Begin Chapter", ignoreCase = true)) {
          val unquoted = echoedInput
            .removePrefix("\"")
            .removeSuffix("\"")
            .removePrefix("“")
            .removeSuffix("”")
            .trim()
          Text(
            text = "“$unquoted”",
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            fontStyle = FontStyle.Italic,
            color = palette.inkMuted,
          )
        }

        // Page Prose / Active Hub Canvas
        if (isHubActive && hubNode != null) {
          val currencyLabel = snapshot.character.currencyName?.takeIf { it.isNotBlank() } ?: activeHub.currencyName
          val statusBits = buildList {
            if (activeHub.timeMax > 0) add("${activeHub.timeRemaining} ${activeHub.timeUnit} left")
            if (currencyLabel.isNotBlank()) add("${snapshot.character.currencyBalance} $currencyLabel")
            add("Bag ${snapshot.pocket.size}/${activeHub.pocketLimit}")
          }.joinToString(" · ")

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (hubNode.tag.isNotBlank()) {
              Text(
                text = hubNode.tag.uppercase(),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = palette.accent,
              )
            }
            Text(
              text = hubNode.title,
              style = EchoesType.titleSerif.copy(fontSize = 24.sp, lineHeight = 30.sp),
              color = palette.ink,
            )
            if (statusBits.isNotBlank()) {
              Text(
                text = statusBits,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = palette.inkMuted,
              )
            }
            if (hubNode.prose.isNotBlank()) {
              Spacer(Modifier.height(2.dp))
              Text(
                text = hubNode.prose,
                style = EchoesType.prose(settings.proseSizeSp),
                color = palette.ink,
              )
            }
          }

          if (!hubFeedbackBanner.isNullOrBlank()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(palette.accent.copy(alpha = 0.10f))
                .clickable(onClick = onClearHubFeedback)
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = hubFeedbackBanner,
                fontSize = 13.sp,
                color = palette.ink,
                modifier = Modifier.weight(1f),
              )
              Text(
                text = "×",
                fontSize = 16.sp,
                color = palette.inkMuted,
                modifier = Modifier.padding(start = 8.dp),
              )
            }
          }

          Column(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.card)
              .border(1.dp, hairline, RoundedCornerShape(12.dp)),
          ) {
            hubNode.actions.forEachIndexed { idx, act ->
              if (idx > 0) HorizontalDivider(color = hairline)
              val exhausted = act.done || (act.maxUses != null && act.usedCount >= act.maxUses)
              val rightLabel = when {
                act.done && act.type == com.echoesofchoice.app.domain.HubActionType.STOCK -> "Sold Out"
                act.done -> "Done"
                act.type == com.echoesofchoice.app.domain.HubActionType.STOCK && act.price > 0 ->
                  "${act.price} ${currencyLabel.ifBlank { "Coins" }}"
                act.type == com.echoesofchoice.app.domain.HubActionType.MOVE ->
                  if (act.timeCost > 0) "${act.timeCost} ${activeHub.timeUnit} ›" else "Enter ›"
                act.type == com.echoesofchoice.app.domain.HubActionType.SCENE ->
                  if (act.timeCost > 0) "Scene · ${act.timeCost} ${activeHub.timeUnit}" else "Scene ›"
                act.type == com.echoesofchoice.app.domain.HubActionType.WORK ->
                  "+${act.rewardCurrency} ${currencyLabel.ifBlank { "Coins" }}"
                act.type == com.echoesofchoice.app.domain.HubActionType.PREP ->
                  if (act.statName.isNotBlank()) "+${act.statDelta}% ${act.statName}" else "Train"
                act.type == com.echoesofchoice.app.domain.HubActionType.REST ->
                  if (act.timeCost > 0) "Rest · ${act.timeCost} ${activeHub.timeUnit}" else "Rest"
                else -> "Go"
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .alpha(if (exhausted) 0.45f else 1f)
                  .clickable(enabled = !exhausted) {
                    fireHaptic()
                    onHubAction(act.id)
                  }
                  .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(
                  modifier = Modifier.weight(1f).padding(end = 12.dp),
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Text(
                    text = act.label,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.ink,
                  )
                  if (act.subtitle.isNotBlank()) {
                    Text(
                      text = act.subtitle,
                      fontSize = 12.5.sp,
                      color = palette.inkMuted,
                    )
                  }
                }
                Text(
                  text = rightLabel,
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (exhausted) palette.inkMuted else palette.accent,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (hubParent != null) {
              Text(
                text = "← Back to ${hubParent.title}",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable {
                    fireHaptic()
                    onHubBack()
                  }
                  .padding(vertical = 8.dp, horizontal = 4.dp),
              )
            } else {
              Spacer(Modifier.width(1.dp))
            }
            if (com.echoesofchoice.app.engine.HubEngine.canExitHubHere(activeHub)) {
              Box(
                modifier = Modifier
                  .clip(CircleShape)
                  .background(palette.accent)
                  .clickable {
                    fireHaptic()
                    onHubExit()
                  }
                  .padding(horizontal = 20.dp, vertical = 11.dp),
              ) {
                Text(
                  text = if (activeHub.timeRemaining <= 0) "Time Up · ${activeHub.exitLabel}" else activeHub.exitLabel,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.onAccent,
                )
              }
            }
          }
        } else {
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

        if (activeHub != null && activeHub.isPaused && !isEnding && !isGenerating && hubNode != null) {
          Box(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .background(palette.card)
              .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
              .clickable {
                fireHaptic()
                onHubResumeAfterScene()
              }
              .padding(vertical = 12.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "Return to ${hubNode.title}",
              fontSize = 14.sp,
              fontWeight = FontWeight.SemiBold,
              color = palette.accent,
            )
          }
        }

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
            val isAftermath = snapshot.run.protagonistFate == "FALLEN" ||
              snapshot.run.endingOutcome == "EARLY_DEATH"
            Text(
              text = if (isAftermath) "View Aftermath" else "Read Epilogue",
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
          var showContinueCustom by remember(latestTurn.id) { mutableStateOf(customInput.isNotBlank()) }
          LaunchedEffect(customInput) {
            if (customInput.isNotBlank()) showContinueCustom = true
          }
          BackHandler(enabled = allowCustomTyping && showContinueCustom) {
            showContinueCustom = false
          }
          val canSubmitContinueCustom = allowCustomTyping && customInput.count { it.isLetterOrDigit() } >= 2
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent)
                .clickable {
                  fireHaptic()
                  if (showContinueCustom && canSubmitContinueCustom) {
                    onSubmitCustom(customInput.trim())
                  } else {
                    onSelectChoice(continueLabel)
                  }
                }
                .padding(vertical = 15.dp, horizontal = 16.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = if (showContinueCustom && canSubmitContinueCustom) "Send action" else continueLabel,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onAccent,
              )
            }
            if (allowCustomTyping) {
              if (!showContinueCustom) {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, palette.ink.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .clickable { showContinueCustom = true }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = "Or do or say something instead...",
                    fontSize = 13.sp,
                    color = palette.inkMuted,
                  )
                }
              } else {
                Box(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                  BasicTextField(
                    value = customInput,
                    onValueChange = { onCustomInputChange(it.take(150)) },
                    modifier = Modifier
                      .fillMaxWidth()
                      .focusRequester(inputFocusRequester),
                    textStyle = TextStyle(fontSize = 14.sp, color = palette.ink),
                    cursorBrush = SolidColor(palette.accent),
                    singleLine = false,
                    maxLines = 3,
                    decorationBox = { inner ->
                      if (customInput.isEmpty()) {
                        Text(
                          text = "Describe what you do or say instead...",
                          fontSize = 13.5.sp,
                          color = palette.inkMuted.copy(alpha = 0.65f),
                        )
                      }
                      inner()
                    },
                  )
                }
              }
            }
          }
        } else {
          var selectedChoiceIndex by remember(latestTurn.id) { mutableStateOf<Int?>(null) }
          var isCustomSelected by remember(latestTurn.id) { mutableStateOf(customInput.isNotBlank()) }
          LaunchedEffect(customInput) {
            if (customInput.isNotBlank()) {
              selectedChoiceIndex = null
              isCustomSelected = true
            }
          }
          BackHandler(enabled = allowCustomTyping && isCustomSelected) {
            isCustomSelected = false
          }
          LaunchedEffect(isCustomSelected) {
            if (isCustomSelected) {
              runCatching { inputFocusRequester.requestFocus() }
            }
          }
          val parsedChoices = remember(latestTurn.id, latestTurn.choices) {
            val lockRegex = Regex("^\\[LOCKED:\\s*([^\\]]+)\\]\\s*(.+)$", RegexOption.IGNORE_CASE)
            latestTurn.choices.map { rawChoice ->
              val match = lockRegex.find(rawChoice.trim())
              Triple(match != null, match?.groupValues?.getOrNull(1)?.trim().orEmpty(), match?.groupValues?.getOrNull(2)?.trim() ?: rawChoice)
            }
          }
          val selectedChoiceText = if (isCustomSelected) {
            null
          } else {
            selectedChoiceIndex?.let { idx ->
              parsedChoices.getOrNull(idx)?.takeIf { !it.first }?.third
            }
          }
          val canSubmitCustom = allowCustomTyping && isCustomSelected && customInput.count { it.isLetterOrDigit() } >= 2
          val canPressNext = selectedChoiceText != null || canSubmitCustom

          Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (pendingUsedItem != null) {
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(999.dp))
                  .background(palette.accent.copy(alpha = 0.12f))
                  .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(999.dp))
                  .padding(start = 12.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = "Using: ${pendingUsedItem.name}",
                  fontSize = 12.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = palette.accent,
                )
                Text(
                  text = "×",
                  fontSize = 15.sp,
                  fontWeight = FontWeight.Bold,
                  color = palette.accent,
                  modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onClearPendingUsedItem)
                    .padding(horizontal = 4.dp),
                )
              }
            }
            if (parsedChoices.isNotEmpty() || allowCustomTyping) {
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(palette.card)
                  .border(1.dp, hairline, RoundedCornerShape(12.dp)),
              ) {
                parsedChoices.forEachIndexed { index, (isLocked, lockReason, choiceText) ->
                  val isSelected = !isCustomSelected && selectedChoiceIndex == index && !isLocked
                  val choiceProgress = if (isActOpening) {
                    val start = (0.32f + index * 0.14f).coerceAtMost(0.70f)
                    ((openingReveal.value - start) / 0.30f).coerceIn(0f, 1f)
                  } else {
                    1f
                  }
                  if (index > 0) {
                    HorizontalDivider(color = hairline)
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .graphicsLayer {
                        alpha = if (isLocked) choiceProgress * 0.45f else choiceProgress
                        translationY = (1f - choiceProgress) * 6f
                      }
                      .background(
                        when {
                          isLocked -> palette.cardMuted.copy(alpha = 0.5f)
                          isSelected -> palette.accent.copy(alpha = 0.10f)
                          else -> Color.Transparent
                        },
                      )
                      .clickable(enabled = !isLocked) {
                        fireHaptic()
                        isCustomSelected = false
                        selectedChoiceIndex = index
                      }
                      .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                  ) {
                    Box(
                      modifier = Modifier
                        .padding(top = 3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(
                          width = 1.6.dp,
                          color = when {
                            isLocked -> palette.inkMuted.copy(alpha = 0.35f)
                            isSelected -> palette.accent
                            else -> palette.inkMuted.copy(alpha = 0.55f)
                          },
                          shape = CircleShape,
                        ),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (isSelected) {
                        Box(
                          modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        )
                      }
                    }
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                      Text(
                        text = choiceText,
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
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
                  }
                }
                if (allowCustomTyping) {
                  if (parsedChoices.isNotEmpty()) {
                    HorizontalDivider(color = hairline)
                  }
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .background(
                        if (isCustomSelected) palette.accent.copy(alpha = 0.10f) else Color.Transparent,
                      )
                      .clickable {
                        fireHaptic()
                        selectedChoiceIndex = null
                        isCustomSelected = true
                      }
                      .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                  ) {
                    Box(
                      modifier = Modifier
                        .padding(top = 3.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .border(
                          width = 1.6.dp,
                          color = if (isCustomSelected) palette.accent else palette.inkMuted.copy(alpha = 0.55f),
                          shape = CircleShape,
                        ),
                      contentAlignment = Alignment.Center,
                    ) {
                      if (isCustomSelected) {
                        Box(
                          modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(palette.accent),
                        )
                      }
                    }
                    Column(
                      modifier = Modifier.weight(1f),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      if (!isCustomSelected) {
                        Text(
                          text = "Write your own action",
                          fontSize = 15.5.sp,
                          lineHeight = 22.sp,
                          color = palette.ink.copy(alpha = 0.85f),
                        )
                      } else {
                        BasicTextField(
                          value = customInput,
                          onValueChange = { onCustomInputChange(it.take(150)) },
                          maxLines = 4,
                          textStyle = TextStyle(fontSize = 15.5.sp, lineHeight = 22.sp, color = palette.ink),
                          cursorBrush = SolidColor(palette.accent),
                          decorationBox = { inner ->
                            if (customInput.isEmpty()) {
                              Text(
                                text = "Describe what you say or do...",
                                fontSize = 15.5.sp,
                                lineHeight = 22.sp,
                                color = palette.inkMuted.copy(alpha = 0.55f),
                              )
                            }
                            inner()
                          },
                          modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(inputFocusRequester),
                        )
                        if (customInput.length >= 110) {
                          Text(
                            text = "${customInput.length}/150",
                            fontSize = 11.sp,
                            color = if (customInput.length >= 145) palette.accent else palette.inkMuted,
                          )
                        }
                      }
                    }
                  }
                }
              }

              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(12.dp))
                  .background(
                    if (canPressNext) palette.accent else palette.cardMuted,
                  )
                  .border(
                    width = 1.dp,
                    color = if (canPressNext) palette.accent else hairline,
                    shape = RoundedCornerShape(12.dp),
                  )
                  .clickable(enabled = canPressNext) {
                    fireHaptic()
                    if (isCustomSelected) {
                      onSubmitCustom(customInput.trim())
                      isCustomSelected = false
                    } else {
                      val chosen = selectedChoiceText ?: return@clickable
                      onSelectChoice(chosen)
                    }
                  }
                  .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = "Next",
                  fontSize = 15.5.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = if (canPressNext) palette.onAccent else palette.inkMuted,
                )
              }
            }
          }
        }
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
              ReadingTheme.AUTO,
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
