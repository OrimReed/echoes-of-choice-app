package com.echoesofchoice.app.data

import com.echoesofchoice.app.ai.ServerTurnEvent
import com.echoesofchoice.app.ai.SnapshotUpdateResult
import com.echoesofchoice.app.ai.StoryStartResult
import com.echoesofchoice.app.ai.SupabaseAiClient
import com.echoesofchoice.app.domain.BeatType
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.TurnRecord
import kotlinx.coroutines.flow.Flow

sealed interface OrimAdvanceResult {
  data object CompletedGuide : OrimAdvanceResult
  data class NextTurn(
    val updatedSnapshot: FullSaveSnapshot,
    val nextTurn: TurnRecord,
  ) : OrimAdvanceResult
}

/**
 * Orchestrates thin-client story API calls and the local Orim's Guide onboarding script,
 * keeping EchoesViewModel clean and focused on UI state and navigation.
 */
class StoryTurnCoordinator(
  private val aiClient: SupabaseAiClient,
) {

  fun advanceOrimGuide(
    snapshot: FullSaveSnapshot,
    activeTurns: List<TurnRecord>,
    trimmedAction: String,
  ): OrimAdvanceResult {
    if (trimmedAction == "Enter the Library" || trimmedAction == "Enter Library") {
      return OrimAdvanceResult.CompletedGuide
    }

    val lastId = activeTurns.lastOrNull()?.id
    val nextTurn = when {
      trimmedAction == "Step toward the Library" || lastId == "orim_t3" -> {
        val responseProse = when {
          lastId == "orim_t3" && trimmedAction.contains("ended up", ignoreCase = true) ->
            "Orim laughs softly, tapping the edge of the notebook. \"I stayed behind to make sure new travelers understand the rules before the doors open out there.\"\n\nHe rises and nods toward the tall cedar door behind you. \"Every shelf in that Library holds a different world. Whenever you're ready, step on through.\""
          lastId == "orim_t3" && !trimmedAction.contains("Fair enough", ignoreCase = true) ->
            "Orim studies you for a beat, then gives a quiet nod of approval. \"See how natural that felt? Even when you go off-script, the room answers back honestly.\"\n\nHe shuts the worn notebook and gestures toward the cedar study door. \"The Library shelves are open whenever you're ready.\""
          else ->
            "Orim closes the worn notebook and steps back from the table, his smile warm now.\n\n\"Whenever you're ready, the shelf is waiting—or you can build a world of your own from scratch. Good luck out there.\""
        }
        TurnRecord(
          id = "orim_t4",
          actNumber = 1,
          sceneNumber = 1,
          beatType = BeatType.CONTINUE_BEAT,
          playerInput = trimmedAction,
          proseText = responseProse,
          choices = listOf("Enter the Library"),
          allowCustomInput = false,
        )
      }
      lastId == "orim_t1" -> {
        val prose = when {
          trimmedAction.contains("chair", true) || trimmedAction.contains("sit", true) ->
            "You pull out the chair and sit across from him. The cedar table is cool under your palms.\n\nOrim taps the worn notebook and slides it halfway toward you. \"Good,\" he says lightly. \"Though you didn't have to sit just because I asked. Keep that in mind once you leave this room—nobody here writes your script for you.\""
          trimmedAction.contains("standing", true) ->
            "You stay on your feet, keeping the table between you.\n\nOrim's smile eases into genuine approval. \"You didn't take the easy chair just because it was offered,\" he says, sliding the worn notebook across the wood. \"Keep that habit. Nobody here writes your script for you.\""
          else ->
            "You take your time walking the edge of the study—sunlight on bare floorboards, cedar dust, a quiet study with nothing hidden.\n\nOrim watches without rushing you, then slides the worn notebook across the table. \"Checking the room before committing. Smart. Nothing here forces your hand—you're free to question, refuse, or go your own way.\""
        }
        TurnRecord(
          id = "orim_t2",
          actNumber = 1,
          sceneNumber = 1,
          beatType = BeatType.DIALOGUE_ACTION,
          playerInput = trimmedAction,
          proseText = prose,
          choices = listOf(
            "\"What's in the notebook?\"",
            "\"So where does the story actually begin?\"",
          ),
          allowCustomInput = false,
        )
      }
      else -> {
        val prose = if (trimmedAction.contains("begin", ignoreCase = true)) {
          "Orim nods toward the tall cedar door behind you. \"Right beyond that door,\" he says. \"Every shelf in the Library holds a different world—and every one of them runs on real-world logic, not wishful thinking. Whatever you do out there stays with you.\"\n\nHe taps the margin of his notebook. \"Pick a path below, or tap '+ Write your own action' and see how the room answers you.\""
        } else {
          "Orim flips the cover open to a single page. Halfway down, someone's old line is crossed out—the ink still slightly smudged against the paper.\n\n\"A reminder,\" he says simply. \"Whatever you do out there stays with you—you can't always turn back the hands of the clock. And the world runs on real-world logic, not wishful thinking. Pick a path below, or tap '+ Write your own action' and see how the room answers you.\""
        }
        TurnRecord(
          id = "orim_t3",
          actNumber = 1,
          sceneNumber = 1,
          beatType = BeatType.DIALOGUE_ACTION,
          playerInput = trimmedAction,
          proseText = prose,
          choices = listOf(
            "\"Fair enough. Show me what waits beyond this room.\"",
            "\"Ask Orim how he ended up in the study.\"",
          ),
          allowCustomInput = true,
        )
      }
    }

    val updatedSnap = snapshot.copy(
      run = snapshot.run.copy(
        turnCountInScene = snapshot.run.turnCountInScene + 1,
        lifecycleState = RunLifecycleState.ACTIVE,
        lastUpdatedAtMs = System.currentTimeMillis(),
      ),
    )
    return OrimAdvanceResult.NextTurn(updatedSnap, nextTurn)
  }

  suspend fun startFeatured(
    userJwt: String,
    bookId: String,
    playerName: String,
    pronouns: String,
    stakesMode: String,
    storyLength: String,
    intensity: String,
    skillOverrides: Map<String, Int>,
    loveInterest: String? = null,
    onRefreshToken: suspend () -> String?,
  ): StoryStartResult = aiClient.startFeaturedStory(
    userJwt = userJwt,
    bookId = bookId,
    playerName = playerName,
    pronouns = pronouns,
    stakesMode = stakesMode,
    storyLength = storyLength,
    intensity = intensity,
    skillOverrides = skillOverrides,
    loveInterest = loveInterest,
    onRefreshToken = onRefreshToken,
  )

  suspend fun setupCustom(
    userJwt: String,
    playerName: String,
    pronouns: String,
    pitch: String,
    genres: List<String>,
    length: String,
    stakesMode: String,
    intensity: String,
    isWildcard: Boolean,
    onRefreshToken: suspend () -> String?,
  ): StoryStartResult = aiClient.setupCustomStory(
    userJwt = userJwt,
    playerName = playerName,
    pronouns = pronouns,
    pitch = pitch,
    genres = genres,
    length = length,
    stakesMode = stakesMode,
    intensity = intensity,
    isWildcard = isWildcard,
    onRefreshToken = onRefreshToken,
  )

  suspend fun finalizeCustomSkills(
    userJwt: String,
    runId: String,
    skillAllocation: Map<String, Int>,
    onRefreshToken: suspend () -> String?,
  ): SnapshotUpdateResult = aiClient.finalizeCustomSkills(
    userJwt = userJwt,
    runId = runId,
    skillAllocation = skillAllocation,
    onRefreshToken = onRefreshToken,
  )

  suspend fun completeRun(
    userJwt: String,
    runId: String,
    onRefreshToken: suspend () -> String?,
  ): SnapshotUpdateResult = aiClient.completeRun(
    userJwt = userJwt,
    runId = runId,
    onRefreshToken = onRefreshToken,
  )

  suspend fun continueSaga(
    userJwt: String,
    runId: String,
    timeSkip: String = "DAYS_LATER",
    sequelDirection: String = "",
    storyLength: String = "FULL",
    onRefreshToken: suspend () -> String?,
  ): StoryStartResult = aiClient.continueSaga(
    userJwt = userJwt,
    runId = runId,
    timeSkip = timeSkip,
    sequelDirection = sequelDirection,
    storyLength = storyLength,
    onRefreshToken = onRefreshToken,
  )

  fun streamTurn(
    userJwt: String,
    runId: String,
    actionText: String,
    isCustomTyped: Boolean,
    beginNextChapter: Boolean,
    onRefreshToken: suspend () -> String?,
  ): Flow<ServerTurnEvent> = aiClient.streamServerTurn(
    userJwt = userJwt,
    runId = runId,
    actionText = actionText,
    isCustomTyped = isCustomTyped,
    beginNextChapter = beginNextChapter,
    onRefreshToken = onRefreshToken,
  )
}
