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
            "Orim sets his pen neatly across the notebook. \"Long story,\" he says, with an easy half-smile. \"Someone has to keep the front study swept and make sure visitors find the right shelf before dark.\"\n\nHe crosses to the tall cedar door and pulls it ajar, letting the quiet hum of the Library spill in. \"Everything out there belongs to you once you cross the threshold.\""
          lastId == "orim_t3" && !trimmedAction.contains("Fair enough", ignoreCase = true) ->
            "Orim listens without interrupting, then inclines his head. \"Good,\" he says simply. \"You don't wait to be handed an answer—that will serve you well once the door closes behind you.\"\n\nHe shuts the notebook and opens the cedar door onto the main hall. \"The shelves are yours whenever you're ready.\""
          else ->
            "Orim closes the notebook and tucks it under one arm, opening the cedar door toward the main gallery.\n\n\"Every book out there answers honestly to whatever you bring into it. Go on—find one that pulls at you.\""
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
            "You pull out the chair and sit. The cedar table is cool under your palms.\n\nOrim takes the seat opposite and slides the worn notebook between you. \"Most visitors drop straight into the first chair,\" he says mildly. \"Out there, though, nobody minds if you refuse an invitation—or take a moment before answering.\""
          trimmedAction.contains("standing", true) ->
            "You stay on your feet, keeping the table between you.\n\nOrim gives a small, approving nod and slides the notebook across the wood toward your side. \"Sensible,\" he says. \"No need to accept every offer just because someone sets a chair out for you.\""
          else ->
            "You take a slow turn along the bookshelves—dust motes hanging in the slant of light, cedar panels scarred by old brass hinges.\n\nOrim watches patiently until you come back to the table, then pushes the notebook forward. \"Always worth checking a room before you commit to it.\""
        }
        TurnRecord(
          id = "orim_t2",
          actNumber = 1,
          sceneNumber = 1,
          beatType = BeatType.DIALOGUE_ACTION,
          playerInput = trimmedAction,
          proseText = prose,
          choices = listOf(
            "What's in the notebook?",
            "Where does the Library actually begin?",
          ),
          allowCustomInput = false,
        )
      }
      else -> {
        val prose = if (trimmedAction.contains("begin", ignoreCase = true)) {
          "Orim nods toward the tall cedar door behind you. \"Right beyond that frame. Each shelf opens onto a different life—different people, different pressures—and none of them reset cleanly if you push too hard.\"\n\nHe rests two fingers on the corner of the desk. \"Say what you'd say in person, or hold your tongue when it suits you.\""
        } else {
          "Orim flips the cover open to a half-filled page. Halfway down, a neat line has been crossed out twice in darker ink.\n\n\"Notes from readers who came through before you,\" he says lightly. \"Not rules—just reminders that once you act or speak out there, the room remembers it. Answer however you like below, or say your own piece before we open the door.\""
        }
        TurnRecord(
          id = "orim_t3",
          actNumber = 1,
          sceneNumber = 1,
          beatType = BeatType.DIALOGUE_ACTION,
          playerInput = trimmedAction,
          proseText = prose,
          choices = listOf(
            "Fair enough. Show me what waits beyond this room.",
            "Ask Orim how he ended up in the study.",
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
    replaceRunId: String? = null,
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
    replaceRunId = replaceRunId,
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
