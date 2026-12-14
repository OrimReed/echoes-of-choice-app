package com.echoesofchoice.app.ai

import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.domain.FullSaveSnapshot
import com.echoesofchoice.app.domain.TurnRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.IOException
import java.io.InputStreamReader
import java.net.SocketTimeoutException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object SupabaseConfig {
  const val SUPABASE_URL = "https://awwreqcnyvgzheuitduj.supabase.co"
  const val SUPABASE_ANON_KEY = "sb_publishable_KmfyvK41d4DDfwsA7J4SeQ_Yw70FJQk"

  val isConfigured: Boolean
    get() = SUPABASE_URL.isNotBlank() && SUPABASE_ANON_KEY.isNotBlank()
}

data class InkwellStatus(
  val inkPercent: Int = 100,
  val tier: String = "FREE",
  val badgeLabel: String = "",
  val retryAfterMinutes: Int = 0,
)

data class ChapterTransitionPayload(
  val completedLabel: String,
  val nextLabel: String,
  val recap: String = "",
)

sealed class ServerTurnEvent {
  data class Chunk(val text: String) : ServerTurnEvent()
  data class Completed(
    val turn: TurnRecord,
    val snapshot: FullSaveSnapshot,
    val chapterTransition: ChapterTransitionPayload? = null,
    val inkwell: InkwellStatus? = null,
  ) : ServerTurnEvent()

  data class Error(
    val message: String,
    val isOfflineOrNetwork: Boolean,
    val isAuthExpired: Boolean = false,
    val isQuotaExceeded: Boolean = false,
  ) : ServerTurnEvent()
}

sealed class StoryStartResult {
  data class Success(
    val snapshot: FullSaveSnapshot,
    val openingTurn: TurnRecord,
    val genreTag: String = "",
    val ctaLabel: String = "",
  ) : StoryStartResult()

  data class Error(
    val message: String,
    val isAuthExpired: Boolean = false,
  ) : StoryStartResult()
}

sealed class SnapshotUpdateResult {
  data class Success(val snapshot: FullSaveSnapshot) : SnapshotUpdateResult()
  data class Error(
    val message: String,
    val isAuthExpired: Boolean = false,
  ) : SnapshotUpdateResult()
}

/**
 * Thin-client OkHttp client talking exclusively to server-authoritative Supabase endpoints.
 * Holds zero prompts, referee math, story blueprints, or Gemini keys.
 */
class SupabaseAiClient(
  private val deviceIdHash: String = "",
) {
  companion object {
    private val cutMarkers = listOf(
      "[CHOICES]",
      "[CONTINUE",
      "[END_CHAPTER]",
      "[END_STORY]",
      "[REFEREE NOTE",
      "*[REFEREE NOTE",
    )

    fun stripStreamingMarkers(raw: String): String {
      var cutIdx = raw.length
      for (marker in cutMarkers) {
        val idx = raw.indexOf(marker, ignoreCase = true)
        if (idx in 0 until cutIdx) cutIdx = idx
      }
      return raw.substring(0, cutIdx)
        .replace(Regex("(?m)^\\s*(\\*\\*\\*|---)\\s*$"), "")
        .trim()
    }
  }

  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  private val client = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(90, TimeUnit.SECONDS)
    .writeTimeout(30, TimeUnit.SECONDS)
    .retryOnConnectionFailure(true)
    .build()

  private suspend fun executeWithAuthRefresh(
    initialToken: String,
    onRefreshToken: (suspend () -> String?)?,
    buildReq: (String) -> Request,
  ): okhttp3.Response {
    var resp = client.newCall(buildReq(initialToken)).execute()
    if (resp.code == 401 && onRefreshToken != null) {
      resp.close()
      val refreshed = onRefreshToken.invoke()
      if (!refreshed.isNullOrBlank()) {
        resp = client.newCall(buildReq(refreshed)).execute()
      }
    }
    return resp
  }

  private fun classifyIoError(err: IOException): String =
    if (err is SocketTimeoutException) {
      "The storyteller took too long — Tap Retry."
    } else {
      "You're offline — Reconnect to continue"
    }

  private fun parseInkwellJson(obj: JSONObject?): InkwellStatus? {
    obj ?: return null
    return InkwellStatus(
      inkPercent = obj.optInt("inkPercent", 100).coerceIn(0, 100),
      tier = obj.optString("tier", "FREE"),
      badgeLabel = obj.optString("badgeLabel", ""),
      retryAfterMinutes = obj.optInt("retryAfterMinutes", 0).coerceAtLeast(0),
    )
  }

  private fun classifyHttpError(code: Int, rawBody: String = ""): Triple<String, Boolean, Boolean> {
    val serverErr = runCatching { JSONObject(rawBody).optString("error", "").trim() }.getOrDefault("")
    return when (code) {
      401 -> Triple("Your session timed out — please sign in again.", false, true)
      429 -> Triple(
        serverErr.ifBlank { "Your inkwell is resting for now. Fresh ink returns soon." },
        false,
        false,
      )
      409, 400 -> Triple(serverErr.ifBlank { "Unable to continue this request right now." }, false, false)
      else -> Triple(
        serverErr.ifBlank { "The storyteller is taking a brief pause right now. Tap Retry in a moment." },
        code >= 500,
        false,
      )
    }
  }

  suspend fun fetchFeaturedBooks(): List<FeaturedBookSummary> = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured) return@withContext emptyList()
    val req = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/rest/v1/featured_books?select=*&is_published=eq.true&order=sort_order.asc")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .addHeader("Authorization", "Bearer ${SupabaseConfig.SUPABASE_ANON_KEY}")
      .get()
      .build()
    runCatching {
      client.newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@withContext emptyList()
        FeaturedBookCatalog.parseFeaturedBooksJson(resp.body?.string().orEmpty())
      }
    }.getOrDefault(emptyList())
  }

  suspend fun startFeaturedStory(
    userJwt: String,
    bookId: String,
    playerName: String,
    pronouns: String,
    stakesMode: String,
    storyLength: String,
    intensity: String,
    skillOverrides: Map<String, Int>,
    loveInterest: String? = null,
    onRefreshToken: (suspend () -> String?)? = null,
  ): StoryStartResult = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("action", "start_featured")
      put("bookId", bookId)
      put("playerName", playerName)
      put("pronouns", pronouns)
      put("stakesMode", stakesMode)
      put("storyLength", storyLength)
      put("intensity", intensity)
      put("skillOverrides", JSONObject(skillOverrides))
      if (!loveInterest.isNullOrBlank()) {
        put("loveInterest", loveInterest)
      }
    }
    postStoryStart(userJwt, payload, onRefreshToken)
  }

  suspend fun setupCustomStory(
    userJwt: String,
    playerName: String,
    pronouns: String,
    pitch: String,
    genres: List<String>,
    length: String,
    stakesMode: String,
    intensity: String,
    isWildcard: Boolean,
    onRefreshToken: (suspend () -> String?)? = null,
  ): StoryStartResult = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("action", "setup_custom")
      put("playerName", playerName)
      put("pronouns", pronouns)
      put("pitch", pitch)
      put("genres", JSONArray(genres))
      put("length", length)
      put("stakesMode", stakesMode)
      put("intensity", intensity)
      put("isWildcard", isWildcard)
    }
    postStoryStart(userJwt, payload, onRefreshToken)
  }

  suspend fun fetchInkwellStatus(
    userJwt: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): InkwellStatus? = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured || userJwt.isBlank()) return@withContext null
    val payload = JSONObject().put("action", "inkwell_status").toString()
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-start")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) return@withContext null
        val obj = JSONObject(resp.body?.string().orEmpty())
        parseInkwellJson(obj.optJSONObject("inkwell"))
      }
    }.getOrNull()
  }

  private suspend fun postStoryStart(
    userJwt: String,
    payload: JSONObject,
    onRefreshToken: (suspend () -> String?)?,
  ): StoryStartResult {
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-start")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    return try {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val (msg, _, isAuth) = classifyHttpError(resp.code, raw)
          return StoryStartResult.Error(msg, isAuthExpired = isAuth)
        }
        val obj = runCatching { JSONObject(raw) }.getOrNull()
          ?: return StoryStartResult.Error("Couldn't read server response. Tap Retry.")
        val snapObj = obj.optJSONObject("snapshot")
        val turnObj = obj.optJSONObject("openingTurn")
        if (snapObj == null || turnObj == null) {
          return StoryStartResult.Error("Incomplete story setup returned. Tap Retry.")
        }
        val snap = runCatching { json.decodeFromString<FullSaveSnapshot>(snapObj.toString()) }.getOrNull()
        val turn = runCatching { json.decodeFromString<TurnRecord>(turnObj.toString()) }.getOrNull()
        if (snap == null || turn == null) {
          return StoryStartResult.Error("Couldn't decode story setup. Tap Retry.")
        }
        StoryStartResult.Success(
          snapshot = snap,
          openingTurn = turn,
          genreTag = obj.optString("genreTag", ""),
          ctaLabel = obj.optString("ctaLabel", ""),
        )
      }
    } catch (e: IOException) {
      StoryStartResult.Error(classifyIoError(e))
    }
  }

  suspend fun finalizeCustomSkills(
    userJwt: String,
    runId: String,
    skillAllocation: Map<String, Int>,
    onRefreshToken: (suspend () -> String?)? = null,
  ): SnapshotUpdateResult = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("action", "finalize_custom_skills")
      put("runId", runId)
      put("skillAllocation", JSONObject(skillAllocation))
    }
    postSnapshotUpdate(userJwt, payload, onRefreshToken)
  }

  suspend fun completeRun(
    userJwt: String,
    runId: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): SnapshotUpdateResult = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("action", "complete_run")
      put("runId", runId)
    }
    postSnapshotUpdate(userJwt, payload, onRefreshToken)
  }

  suspend fun continueSaga(
    userJwt: String,
    runId: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): StoryStartResult = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("action", "continue_saga")
      put("runId", runId)
    }
    postStoryStart(userJwt, payload, onRefreshToken)
  }

  private suspend fun postSnapshotUpdate(
    userJwt: String,
    payload: JSONObject,
    onRefreshToken: (suspend () -> String?)?,
  ): SnapshotUpdateResult {
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-start")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    return try {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        val raw = resp.body?.string().orEmpty()
        if (!resp.isSuccessful) {
          val (msg, _, isAuth) = classifyHttpError(resp.code, raw)
          return SnapshotUpdateResult.Error(msg, isAuthExpired = isAuth)
        }
        val snapObj = runCatching { JSONObject(raw).optJSONObject("snapshot") }.getOrNull()
        val snap = snapObj?.let { runCatching { json.decodeFromString<FullSaveSnapshot>(it.toString()) }.getOrNull() }
          ?: return SnapshotUpdateResult.Error("Couldn't read updated story state.")
        SnapshotUpdateResult.Success(snap)
      }
    } catch (e: IOException) {
      SnapshotUpdateResult.Error(classifyIoError(e))
    }
  }

  fun streamServerTurn(
    userJwt: String,
    runId: String,
    actionText: String,
    isCustomTyped: Boolean,
    beginNextChapter: Boolean = false,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Flow<ServerTurnEvent> = flow {
    if (!SupabaseConfig.isConfigured) {
      emit(ServerTurnEvent.Error("Backend not configured.", isOfflineOrNetwork = false))
      return@flow
    }
    val payload = JSONObject().apply {
      put("runId", runId)
      put("actionText", actionText)
      put("isCustomTyped", isCustomTyped)
      put("beginNextChapter", beginNextChapter)
    }
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-turn")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()

    try {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) {
          val rawErr = resp.body?.string().orEmpty()
          val (msg, isNet, isAuth) = classifyHttpError(resp.code, rawErr)
          emit(
            ServerTurnEvent.Error(
              message = msg,
              isOfflineOrNetwork = isNet,
              isAuthExpired = isAuth,
              isQuotaExceeded = resp.code == 429,
            ),
          )
          return@flow
        }
        val body = resp.body ?: run {
          emit(ServerTurnEvent.Error("Empty response. Tap Retry.", isOfflineOrNetwork = true))
          return@flow
        }
        val reader = BufferedReader(InputStreamReader(body.byteStream()))
        var currentEvent = ""
        var completedEmitted = false
        var line = reader.readLine()
        while (line != null) {
          when {
            line.startsWith("event:") -> currentEvent = line.removePrefix("event:").trim()
            line.startsWith("data:") -> {
              val data = line.removePrefix("data:").trim()
              if (data.isNotBlank() && data != "[DONE]") {
                val obj = runCatching { JSONObject(data) }.getOrNull()
                if (obj != null) {
                  when (currentEvent) {
                    "chunk" -> obj.optString("text", "").takeIf { it.isNotEmpty() }?.let {
                      emit(ServerTurnEvent.Chunk(it))
                    }
                    "error" -> {
                      emit(
                        ServerTurnEvent.Error(
                          message = obj.optString("message", "The storyteller paused. Tap Retry."),
                          isOfflineOrNetwork = true,
                        ),
                      )
                      return@flow
                    }
                    "complete" -> {
                      val turnObj = obj.optJSONObject("turn")
                      val snapObj = obj.optJSONObject("snapshot")
                      val trObj = obj.optJSONObject("chapterTransition")
                      val parsedTurn = turnObj?.let {
                        runCatching { json.decodeFromString<TurnRecord>(it.toString()) }.getOrNull()
                      }
                      val parsedSnap = snapObj?.let {
                        runCatching { json.decodeFromString<FullSaveSnapshot>(it.toString()) }.getOrNull()
                      }
                      if (parsedTurn != null && parsedSnap != null) {
                        val tr = trObj?.let {
                          ChapterTransitionPayload(
                            completedLabel = it.optString("completedLabel", ""),
                            nextLabel = it.optString("nextLabel", ""),
                            recap = it.optString("recap", ""),
                          )
                        }
                        val ink = parseInkwellJson(obj.optJSONObject("inkwell"))
                        emit(ServerTurnEvent.Completed(parsedTurn, parsedSnap, tr, ink))
                        completedEmitted = true
                      } else {
                        emit(ServerTurnEvent.Error("Couldn't read completed page. Tap Retry.", isOfflineOrNetwork = true))
                        return@flow
                      }
                    }
                  }
                }
              }
            }
            line.isBlank() -> currentEvent = ""
          }
          line = reader.readLine()
        }
        if (!completedEmitted) {
          emit(ServerTurnEvent.Error("Connection ended before page finished. Tap Retry.", isOfflineOrNetwork = true))
        }
      }
    } catch (e: IOException) {
      emit(ServerTurnEvent.Error(classifyIoError(e), isOfflineOrNetwork = true))
    }
  }.flowOn(Dispatchers.IO)

  suspend fun fetchCloudSaves(
    userJwt: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): List<String> = withContext(Dispatchers.IO) {
    if (userJwt.isBlank()) return@withContext emptyList()
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/rest/v1/cloud_saves?select=snapshot_json&order=updated_at.desc")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .get()
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) return@withContext emptyList()
        val arr = JSONArray(resp.body?.string().orEmpty())
        buildList {
          for (i in 0 until arr.length()) {
            val snapObj = arr.getJSONObject(i).optJSONObject("snapshot_json") ?: continue
            add(snapObj.toString())
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  suspend fun fetchSingleCloudSave(
    userJwt: String,
    runId: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): FullSaveSnapshot? = withContext(Dispatchers.IO) {
    if (userJwt.isBlank() || runId.isBlank()) return@withContext null
    val encodedId = URLEncoder.encode(runId, "UTF-8")
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/rest/v1/cloud_saves?id=eq.$encodedId&select=snapshot_json&limit=1")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .get()
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) return@withContext null
        val arr = JSONArray(resp.body?.string().orEmpty())
        if (arr.length() == 0) return@withContext null
        val snapObj = arr.getJSONObject(0).optJSONObject("snapshot_json") ?: return@withContext null
        json.decodeFromString<FullSaveSnapshot>(snapObj.toString())
      }
    }.getOrNull()
  }

  suspend fun fetchStoryTurns(
    userJwt: String,
    runId: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): List<TurnRecord> = withContext(Dispatchers.IO) {
    if (userJwt.isBlank() || runId.isBlank()) return@withContext emptyList()
    val encodedId = URLEncoder.encode(runId, "UTF-8")
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/rest/v1/story_turns?run_id=eq.$encodedId&select=turn_json&order=created_at_ms.asc")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .get()
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) return@withContext emptyList()
        val arr = JSONArray(resp.body?.string().orEmpty())
        buildList {
          for (i in 0 until arr.length()) {
            val turnObj = arr.getJSONObject(i).optJSONObject("turn_json") ?: continue
            runCatching { json.decodeFromString<TurnRecord>(turnObj.toString()) }.getOrNull()?.let(::add)
          }
        }
      }
    }.getOrDefault(emptyList())
  }

  suspend fun deleteCloudSave(
    userJwt: String,
    runId: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ) = withContext(Dispatchers.IO) {
    if (userJwt.isBlank()) return@withContext
    val encodedId = URLEncoder.encode(runId, "UTF-8")
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/rest/v1/cloud_saves?id=eq.$encodedId")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .delete()
      .build()
    runCatching { executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).close() }
  }
}
