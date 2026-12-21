package com.echoesofchoice.app.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.echoesofchoice.app.ui.theme.EchoesType
import com.echoesofchoice.app.ui.theme.LocalEchoesPalette

enum class OrimArrival { SIT, STAND, SHELVES }
enum class OrimTopic { NAME, NOTEBOOK, DOOR }
enum class OrimStage { ARRIVAL, REACTION, TOPIC, THRESHOLD }

/**
 * Pure, unit-testable state machine for Orim's Guide.
 * Tracks which topics (Name, Notebook, Door) were already asked so choices never repeat or loop backward.
 */
data class OrimGuideState(
  val stage: OrimStage = OrimStage.ARRIVAL,
  val arrival: OrimArrival? = null,
  val activeTopic: OrimTopic? = null,
  val askedTopics: Set<OrimTopic> = emptySet(),
  val lastActionEcho: String = "",
) {
  val remainingTopics: List<OrimTopic>
    get() = OrimTopic.entries.filter { it !in askedTopics }

  fun chooseArrival(choice: OrimArrival, echo: String): OrimGuideState = copy(
    stage = OrimStage.REACTION,
    arrival = choice,
    activeTopic = null,
    lastActionEcho = echo,
  )

  fun chooseTopic(topic: OrimTopic, echo: String): OrimGuideState = copy(
    stage = OrimStage.TOPIC,
    activeTopic = topic,
    askedTopics = askedTopics + topic,
    lastActionEcho = echo,
  )

  fun proceedToThreshold(echo: String = "\"I'm ready to see the Library.\""): OrimGuideState = copy(
    stage = OrimStage.THRESHOLD,
    activeTopic = null,
    lastActionEcho = echo,
  )

  fun stepBack(): OrimGuideState? = when (stage) {
    OrimStage.ARRIVAL -> null
    OrimStage.REACTION -> OrimGuideState()
    OrimStage.TOPIC -> copy(stage = OrimStage.REACTION, activeTopic = null)
    OrimStage.THRESHOLD -> {
      val prevTopic = askedTopics.lastOrNull()
      if (prevTopic != null) copy(stage = OrimStage.TOPIC, activeTopic = prevTopic)
      else copy(stage = OrimStage.REACTION, activeTopic = null)
    }
  }

  fun topicLabel(topic: OrimTopic): String = when (topic) {
    OrimTopic.NAME -> when {
      askedTopics.isEmpty() && arrival == OrimArrival.STAND -> "\"You still haven't told me who you are.\""
      askedTopics.isEmpty() && arrival == OrimArrival.SHELVES -> "Turn back to him. \"Who are you?\""
      askedTopics.isNotEmpty() -> "\"Before I go—who are you?\""
      else -> "\"Who are you, anyway?\""
    }
    OrimTopic.NOTEBOOK -> when {
      askedTopics.isEmpty() && arrival == OrimArrival.SIT -> "Tap the notebook. \"What's inside that?\""
      askedTopics.isEmpty() && arrival == OrimArrival.STAND -> "Glance at the table. \"What were you writing before I walked in?\""
      askedTopics.isEmpty() && arrival == OrimArrival.SHELVES -> "Walk back to the table and look at the notebook he closed."
      else -> "\"What's in that notebook you closed?\""
    }
    OrimTopic.DOOR -> when {
      askedTopics.isEmpty() && arrival == OrimArrival.SHELVES -> "Test the handle of the far door."
      askedTopics.isEmpty() && arrival == OrimArrival.STAND -> "\"What's on the other side of that door?\""
      else -> "\"What's behind the door at the far end?\""
    }
  }
}

private fun paragraphsFor(state: OrimGuideState): List<String> = when (state.stage) {
  OrimStage.ARRIVAL -> listOf(
    "The door clicks shut behind you, cutting off the street noise all at once. Inside, the room is cool and smells faintly of paper, rain-damp wool, and ink. A brass lamp burns low over a wooden table with two chairs; along the far wall, tall shelves rise to the ceiling around a single closed door.",
    "A young man stands beside the table, an uncapped pen resting between two fingers as he shuts the slim notebook in front of him. He doesn't look startled to see you—only faintly amused, as though you arrived three minutes after he expected.",
    "\"You made good time,\" he says, gesturing once toward the empty chair opposite him. \"Have a seat.\"",
  )
  OrimStage.REACTION -> when (state.arrival) {
    OrimArrival.SIT -> listOf(
      "The chair scrapes lightly against the floor as you take it. The wood of the table is cool beneath your palms, and up close you can see the notebook he just closed—a dark ribbon bookmark wedged halfway through, and a faint smudge of ink on the corner of the cover.",
      "He takes the seat across from you, setting his pen straight along the spine. For a beat he simply studies your face, unhurried.",
      "\"Most people sit when they're told to,\" he says, not unkindly. \"It's polite. Out there, though, politeness has a habit of deciding things for you before you've even looked around.\"",
    )
    OrimArrival.STAND -> listOf(
      "You stay on your feet, keeping the table between you. The lamp hums softly in the quiet, throwing a warm pool across the wood while leaving the corners of the room in shadow.",
      "A quick, genuine smile touches the corner of his mouth—the kind someone gives when a hunch pays off. Instead of sitting alone, he leans one hip against the edge of the table and caps his pen with a soft click.",
      "\"Good,\" he says lightly. \"No reason to take the first thing handed to you just because someone set it out nicely. Hold on to that once you open a book out there.\"",
    )
    OrimArrival.SHELVES -> listOf(
      "You leave the chair untouched and drift along the tall shelves instead. Most of the spines are unmarked linen—deep green, worn slate, dark wine—cool under your knuckles. Near the far wall, you stop by the closed door; a faint hush waits on the other side, like a much larger hall just beyond the frame.",
      "Behind you, the pen clicks shut. He hasn't followed you, only turned by the table to watch with quiet interest.",
      "\"You check the exits before you sit down,\" he says, his voice carrying cleanly across the room. \"That will save you plenty of trouble later—though it won't make every room easier to walk out of.\"",
    )
    null -> emptyList()
  }
  OrimStage.TOPIC -> when (state.activeTopic) {
    OrimTopic.NAME -> listOf(
      "He tilts his head slightly, as if it genuinely hadn't occurred to him that he'd skipped the formality.",
      "\"Orim Reed,\" he says. \"It's Hebrew—means light. The kind that sparks an idea before you even know where it's going.\"",
      "He rests one hand loosely on the back of the wooden chair. In the warm slant of the lamp, you notice how slender and straight-backed he is beside the tall shelves. *Maybe that's why he's Reed.*",
      "\"I just welcome people in,\" he adds, nodding toward the far door. \"Once you step into a story out there, every choice is yours.\"",
    )
    OrimTopic.NOTEBOOK -> listOf(
      "He turns the notebook around and flips it open halfway through. The handwriting is neat and unhurried, except for a single line near the bottom crossed out twice in darker ink, the nib pressing deep enough to dent the paper underneath.",
      "\"Notes from readers who came through before you,\" he says, watching your eyes catch the crossed-out line. \"Not rules—just proof that once you say something, or hold your tongue, it stays on the page. Stories out there don't reset just because you wish you'd handled a moment cleaner.\"",
      "He shuts the cover softly. \"Even the things you decide *not* to do leave a mark.\"",
    )
    OrimTopic.DOOR -> listOf(
      if (state.arrival == OrimArrival.SHELVES) {
        "The handle gives half an inch under your palm—unlocked, waiting—before you pause and look back."
      } else {
        "He glances toward the closed door at the far end of the room."
      },
      "\"The Library,\" he says. \"Every book behind that door is a life already in motion—people with their own goals, their own secrets, and very little patience if you try to push them without earning it.\"",
      "He turns his pen once between his fingers. \"Say what you'd really say. Walk away when you mean it.\"",
    )
    null -> emptyList()
  }
  OrimStage.THRESHOLD -> listOf(
    "Orim steps past the table and pulls the far door open. Warm light spills across the floorboards, opening onto tall shelves stretching into the quiet hall—spines waiting for a hand to pull one free.",
    "He rests one shoulder against the doorframe, letting you take the step first.",
    "\"And once you're inside—if none of the options fit what you'd do, write your own move beneath them. The story listens.\"",
    "\"Every choice echoes forward,\" he says quietly. \"Find one that pulls at you.\"",
  )
}

@Composable
fun OrimGuideScreen(
  proseSizeSp: Float,
  onSkipToLibrary: () -> Unit,
  onFinishGuide: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  val hairline = palette.ink.copy(alpha = 0.12f)
  var state by remember { mutableStateOf(OrimGuideState()) }
  val scrollState = rememberScrollState()

  LaunchedEffect(state.stage, state.activeTopic) {
    scrollState.scrollTo(0)
  }

  BackHandler {
    val prev = state.stepBack()
    if (prev != null) state = prev else onSkipToLibrary()
  }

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
        text = "Skip to Library",
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium,
        color = palette.inkMuted,
        modifier = Modifier
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onSkipToLibrary)
          .padding(vertical = 4.dp, horizontal = 2.dp),
      )
      Text(
        text = "Reading Room",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.6.sp,
        color = palette.inkMuted.copy(alpha = 0.72f),
      )
    }

    AnimatedContent(
      targetState = state,
      transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(180)) },
      modifier = Modifier.weight(1f),
      label = "orim_guide_page",
    ) { current ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(scrollState)
          .padding(horizontal = 24.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        if (current.lastActionEcho.isNotBlank()) {
          Text(
            text = current.lastActionEcho,
            fontSize = (proseSizeSp - 1.5f).sp,
            lineHeight = (proseSizeSp * 1.45f).sp,
            fontStyle = FontStyle.Italic,
            color = palette.inkMuted,
          )
        }

        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
          paragraphsFor(current).forEach { para ->
            Text(
              text = formatOrimItalics(para),
              style = EchoesType.prose(proseSizeSp),
              color = palette.ink,
            )
          }
        }

        Spacer(Modifier.height(10.dp))

        when (current.stage) {
          OrimStage.ARRIVAL -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OrimChoiceRow("Pull out the chair and sit down.", hairline) {
                state = current.chooseArrival(OrimArrival.SIT, "Pull out the chair and sit down.")
              }
              OrimChoiceRow("Stay standing with the table between you.", hairline) {
                state = current.chooseArrival(OrimArrival.STAND, "Stay standing with the table between you.")
              }
              OrimChoiceRow("Ignore the chair and walk along the shelves.", hairline) {
                state = current.chooseArrival(OrimArrival.SHELVES, "Ignore the chair and walk along the shelves.")
              }
            }
          }
          OrimStage.REACTION, OrimStage.TOPIC -> {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              current.remainingTopics.forEach { topic ->
                val label = current.topicLabel(topic)
                OrimChoiceRow(label, hairline) {
                  state = current.chooseTopic(topic, label)
                }
              }
              if (current.stage == OrimStage.TOPIC) {
                OrimChoiceRow(
                  label = if (current.remainingTopics.isEmpty()) "Open it. I'm ready for the Library." else "\"I'm ready to see the Library.\"",
                  hairline = hairline,
                  emphasize = current.remainingTopics.isEmpty(),
                ) {
                  state = current.proceedToThreshold()
                }
              }
            }
          }
          OrimStage.THRESHOLD -> {
            Spacer(Modifier.height(4.dp))
            Box(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(palette.accent)
                .clickable(onClick = onFinishGuide)
                .padding(vertical = 15.dp),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "Enter the Library",
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.onAccent,
              )
            }
          }
        }

        Spacer(Modifier.height(24.dp))
      }
    }
  }
}

@Composable
private fun OrimChoiceRow(
  label: String,
  hairline: androidx.compose.ui.graphics.Color,
  emphasize: Boolean = false,
  onClick: () -> Unit,
) {
  val palette = LocalEchoesPalette.current
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(12.dp))
      .background(if (emphasize) palette.accent.copy(alpha = 0.12f) else palette.card)
      .border(1.dp, if (emphasize) palette.accent else hairline, RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier = Modifier
        .width(6.dp)
        .height(6.dp)
        .clip(RoundedCornerShape(3.dp))
        .background(if (emphasize) palette.accent else palette.inkMuted.copy(alpha = 0.45f)),
    )
    Spacer(Modifier.width(12.dp))
    Text(
      text = label,
      fontSize = 14.5.sp,
      lineHeight = 20.sp,
      fontWeight = if (emphasize) FontWeight.SemiBold else FontWeight.Normal,
      color = palette.ink,
    )
  }
}

private fun formatOrimItalics(raw: String): androidx.compose.ui.text.AnnotatedString {
  val builder = androidx.compose.ui.text.AnnotatedString.Builder()
  var idx = 0
  while (idx < raw.length) {
    val start = raw.indexOf('*', idx)
    if (start < 0) {
      builder.append(raw.substring(idx))
      break
    }
    val end = raw.indexOf('*', start + 1)
    if (end < 0) {
      builder.append(raw.substring(idx))
      break
    }
    builder.append(raw.substring(idx, start))
    builder.pushStyle(androidx.compose.ui.text.SpanStyle(fontStyle = FontStyle.Italic))
    builder.append(raw.substring(start + 1, end))
    builder.pop()
    idx = end + 1
  }
  return builder.toAnnotatedString()
}
