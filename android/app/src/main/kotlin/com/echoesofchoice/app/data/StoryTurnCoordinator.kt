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

/**
 * Orchestrates thin-client story API calls, keeping EchoesViewModel clean and focused on UI state and navigation.
 */
class StoryTurnCoordinator(
  private val aiClient: SupabaseAiClient,
) {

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
