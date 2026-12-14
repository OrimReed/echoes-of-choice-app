package com.echoesofchoice.app.data

import com.echoesofchoice.app.ai.AuthSession
import com.echoesofchoice.app.ai.SupabaseAiClient
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.RunLifecycleState
import com.echoesofchoice.app.domain.TurnRecord
import kotlinx.serialization.json.Json

/**
 * Coordinates local SQLite read cache with server-authoritative Supabase Cloud Saves.
 */
class CloudSyncRepository(
  private val db: EchoesDatabaseHelper,
  private val aiClient: SupabaseAiClient,
) {
  private val syncJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  fun cacheRunLocally(snapshot: FullSaveSnapshot, turn: TurnRecord? = null) {
    db.saveSnapshot(snapshot.copy(archivedTurns = emptyList()))
    if (turn != null) {
      db.appendTurn(snapshot.run.id, turn)
    }
  }

  suspend fun mergeFromCloud(
    session: AuthSession,
    maxActiveRuns: Int,
    onRefreshToken: suspend () -> String?,
  ): Boolean {
    val cloudList = aiClient.fetchCloudSaves(session.accessToken, onRefreshToken = onRefreshToken)
    var mergedAny = false
    var currentActiveCount = db.listRuns().count {
      it.run.id != "orim_guide" && it.run.lifecycleState != RunLifecycleState.COMPLETED
    }
    for (rawSnap in cloudList) {
      val cloudSnap = runCatching { syncJson.decodeFromString<FullSaveSnapshot>(rawSnap) }.getOrNull() ?: continue
      val localSnap = db.loadSnapshot(cloudSnap.run.id)
      val isNewActive = localSnap == null &&
        cloudSnap.run.id != "orim_guide" &&
        cloudSnap.run.lifecycleState != RunLifecycleState.COMPLETED
      if (isNewActive && currentActiveCount >= maxActiveRuns) {
        continue
      }
      if (localSnap == null || cloudSnap.run.lastUpdatedAtMs > localSnap.run.lastUpdatedAtMs) {
        db.saveSnapshot(cloudSnap.copy(archivedTurns = emptyList()))
        val turns = aiClient.fetchStoryTurns(session.accessToken, cloudSnap.run.id, onRefreshToken)
        turns.forEach { turn -> db.appendTurn(cloudSnap.run.id, turn) }
        if (isNewActive) currentActiveCount += 1
        mergedAny = true
      }
    }
    return mergedAny
  }

  suspend fun refreshRunFromCloud(
    session: AuthSession,
    runId: String,
    onRefreshToken: suspend () -> String?,
  ): FullSaveSnapshot? {
    if (runId == "orim_guide") return null
    val fresh = aiClient.fetchSingleCloudSave(session.accessToken, runId, onRefreshToken) ?: return null
    db.saveSnapshot(fresh.copy(archivedTurns = emptyList()))
    return fresh
  }

  suspend fun ensureActTurnsCached(
    session: AuthSession,
    runId: String,
    actNumber: Int,
    onRefreshToken: suspend () -> String?,
  ): List<TurnRecord> {
    val local = db.getTurnsForAct(runId, actNumber)
    if (local.isNotEmpty() || runId == "orim_guide") return local
    val remoteTurns = aiClient.fetchStoryTurns(session.accessToken, runId, onRefreshToken)
    remoteTurns.forEach { t -> db.appendTurn(runId, t) }
    return db.getTurnsForAct(runId, actNumber)
  }
}
