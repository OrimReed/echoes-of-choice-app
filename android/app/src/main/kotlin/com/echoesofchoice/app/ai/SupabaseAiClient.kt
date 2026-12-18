package com.echoesofchoice.app.ai

import com.echoesofchoice.app.data.FeaturedBookCatalog
import com.echoesofchoice.app.data.FeaturedBookSummary
import com.echoesofchoice.app.data.QueuedCrashReport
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

data class DevCrashItem(
  val id: Long,
  val userEmail: String,
  val isFatal: Boolean,
  val appVersion: String,
  val androidVersion: String,
  val deviceModel: String,
  val screenName: String,
  val errorTitle: String,
  val stackTrace: String,
  val createdAt: String,
)

data class DevFeedbackItem(
  val id: Long,
  val userEmail: String,
  val category: String,
  val message: String,
  val appVersion: String,
  val bookTitle: String,
  val chapterNum: Int?,
  val createdAt: String,
)

data class DevKeyStatus(
  val id: Int,
  val tier: String,
  val provider: String = "GEMINI",
  val isHealthy: Boolean,
  val failures: Int,
  val successes: Int,
  val lastErrorReason: String = "",
)

data class DevTesterItem(
  val email: String,
  val badgeLabel: String,
  val lastActiveAt: String? = null,
  val turns24h: Int = 0,
)

data class DevBookStat(
  val title: String,
  val count: Int,
)

data class DevBookFunnel(
  val title: String,
  val started: Int,
  val reachedCh2: Int,
  val completed: Int,
)

data class DevDailyTurns(
  val date: String,
  val label: String,
  val turns: Int,
)

data class DevGenreStat(
  val genre: String,
  val count: Int,
)

data class DevPlayerActivity(
  val email: String,
  val lastActiveAt: String? = null,
  val turns24h: Int = 0,
  val turns7d: Int = 0,
  val lastTitle: String = "",
  val lastMode: String = "",
  val lastChapter: Int = 0,
  val preferredGenres: List<String> = emptyList(),
)

data class DevPlayerStory(
  val title: String,
  val mode: String,
  val chapter: Int,
  val state: String,
  val updatedAt: String = "",
)

data class DevPlayerDetail(
  val userId: String,
  val email: String,
  val tier: String,
  val ageTier: String = "UNSET",
  val createdAt: String? = null,
  val lastActiveAt: String? = null,
  val turns24h: Int = 0,
  val turns7d: Int = 0,
  val dailyCap: Int? = null,
  val effectiveDailyCap: Int = 25,
  val remainingToday: Int = 25,
  val pendingNotice: String = "",
  val preferredGenres: List<String> = emptyList(),
  val customGenres: List<String> = emptyList(),
  val stories: List<DevPlayerStory> = emptyList(),
)

data class DevActivityItem(
  val id: String,
  val type: String,
  val title: String,
  val detail: String,
  val createdAt: String,
)

data class ReaderPreferencesPayload(
  val ageTier: String = "",
  val preferredGenres: List<String> = emptyList(),
  val defaultPlayerName: String = "",
  val defaultPronouns: String = "",
  val onboardingCompleted: Boolean = false,
  val pendingNotice: String = "",
  val globalNotice: String = "",
)

data class DevAppConfig(
  val latestVersion: String = "7.2.0",
  val apkUrl: String = "",
  val noticeMessage: String = "",
)

data class DevDashboardData(
  val activeUsersToday: Int = 0,
  val activeUsers7d: Int = 0,
  val returningUsers7d: Int = 0,
  val totalUsers: Int = 0,
  val freeUsers: Int = 0,
  val betaUsers: Int = 0,
  val paidUsers: Int = 0,
  val turnsToday: Int = 0,
  val turns7d: Int = 0,
  val customToday: Int = 0,
  val custom7d: Int = 0,
  val estimatedSpendTodayUsd: Double = 0.0,
  val estimatedSpend7dUsd: Double = 0.0,
  val totalStories: Int = 0,
  val reachedCh2: Int = 0,
  val completedStories: Int = 0,
  val featuredStoriesCount: Int = 0,
  val customStoriesCount: Int = 0,
  val wildcardStoriesCount: Int = 0,
  val totalKeys: Int = 0,
  val healthyKeys: Int = 0,
  val openRouterBalanceUsd: Double? = null,
  val openRouterUsedUsd: Double? = null,
  val topBooks: List<DevBookStat> = emptyList(),
  val bookFunnel: List<DevBookFunnel> = emptyList(),
  val dailyTurns7d: List<DevDailyTurns> = emptyList(),
  val genreDemand: List<DevGenreStat> = emptyList(),
  val customGenreDemand: List<DevGenreStat> = emptyList(),
  val recentPlayers: List<DevPlayerActivity> = emptyList(),
  val players: List<DevPlayerDetail> = emptyList(),
  val activityEvents: List<DevActivityItem> = emptyList(),
  val ageBreakdown: Map<String, Int> = emptyMap(),
  val keys: List<DevKeyStatus> = emptyList(),
  val crashes: List<DevCrashItem> = emptyList(),
  val feedback: List<DevFeedbackItem> = emptyList(),
  val testers: List<DevTesterItem> = emptyList(),
  val appConfig: DevAppConfig = DevAppConfig(),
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
    val retryAfterMinutes: Int = 0,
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
  data class Success(
    val snapshot: FullSaveSnapshot,
    val openingTurn: TurnRecord? = null,
  ) : SnapshotUpdateResult()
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

  suspend fun fetchReaderPreferences(
    userJwt: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): ReaderPreferencesPayload? = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured || userJwt.isBlank()) return@withContext null
    val payload = JSONObject().put("action", "get_preferences")
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-start")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) return@withContext null
        val pref = JSONObject(resp.body?.string().orEmpty()).optJSONObject("preferences") ?: return@withContext null
        val genresArr = pref.optJSONArray("preferredGenres") ?: JSONArray()
        ReaderPreferencesPayload(
          ageTier = pref.optString("ageTier", ""),
          preferredGenres = buildList {
            for (i in 0 until genresArr.length()) {
              val g = genresArr.optString(i).trim()
              if (g.isNotBlank()) add(g)
            }
          },
          defaultPlayerName = pref.optString("defaultPlayerName", ""),
          defaultPronouns = pref.optString("defaultPronouns", ""),
          onboardingCompleted = pref.optBoolean("onboardingCompleted", false),
          pendingNotice = pref.optString("pendingNotice", "").trim(),
          globalNotice = pref.optString("globalNotice", "").trim(),
        )
      }
    }.getOrNull()
  }

  suspend fun dismissPersonalNotice(
    userJwt: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured || userJwt.isBlank()) return@withContext false
    val payload = JSONObject().put("action", "dismiss_personal_notice")
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-start")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { it.isSuccessful }
    }.getOrDefault(false)
  }

  suspend fun saveReaderPreferences(
    userJwt: String,
    prefs: ReaderPreferencesPayload,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured || userJwt.isBlank()) return@withContext false
    val payload = JSONObject().apply {
      put("action", "save_preferences")
      put("ageTier", prefs.ageTier)
      put("preferredGenres", JSONArray(prefs.preferredGenres))
      put("defaultPlayerName", prefs.defaultPlayerName)
      put("defaultPronouns", prefs.defaultPronouns)
      put("onboardingCompleted", prefs.onboardingCompleted)
    }
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-start")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { it.isSuccessful }
    }.getOrDefault(false)
  }

  suspend fun requestOrimGuideReaction(
    userJwt: String,
    actionText: String,
    playerName: String,
    previousProse: String = "",
    onRefreshToken: (suspend () -> String?)? = null,
  ): String? = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured || userJwt.isBlank()) return@withContext null
    val payload = JSONObject().apply {
      put("action", "guide_turn")
      put("actionText", actionText)
      put("playerName", playerName)
      if (previousProse.isNotBlank()) put("previousProse", previousProse.takeLast(800))
    }
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/story-turn")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        if (!resp.isSuccessful) return@withContext null
        val txt = JSONObject(resp.body?.string().orEmpty()).optString("proseText", "").trim()
        txt.ifBlank { null }
      }
    }.getOrNull()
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
    replaceRunId: String? = null,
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
      if (!replaceRunId.isNullOrBlank()) put("replaceRunId", replaceRunId)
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
    timeSkip: String = "DAYS_LATER",
    sequelDirection: String = "",
    storyLength: String = "FULL",
    onRefreshToken: (suspend () -> String?)? = null,
  ): StoryStartResult = withContext(Dispatchers.IO) {
    val payload = JSONObject().apply {
      put("action", "continue_saga")
      put("runId", runId)
      put("timeSkip", timeSkip)
      if (sequelDirection.isNotBlank()) put("sequelDirection", sequelDirection)
      put("storyLength", storyLength)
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
        val parsedRoot = runCatching { JSONObject(raw) }.getOrNull()
        val snapObj = parsedRoot?.optJSONObject("snapshot")
        val snap = snapObj?.let { runCatching { json.decodeFromString<FullSaveSnapshot>(it.toString()) }.getOrNull() }
          ?: return SnapshotUpdateResult.Error("Couldn't read updated story state.")
        val turnObj = parsedRoot.optJSONObject("openingTurn")
        val parsedTurn = turnObj?.let { runCatching { json.decodeFromString<TurnRecord>(it.toString()) }.getOrNull() }
        SnapshotUpdateResult.Success(snap, parsedTurn)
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
          val retryMins = if (resp.code == 429) {
            runCatching {
              JSONObject(rawErr).optJSONObject("inkwell")?.optInt("retryAfterMinutes", 0) ?: 0
            }.getOrDefault(0)
          } else {
            0
          }
          emit(
            ServerTurnEvent.Error(
              message = msg,
              isOfflineOrNetwork = isNet,
              isAuthExpired = isAuth,
              isQuotaExceeded = resp.code == 429,
              retryAfterMinutes = retryMins,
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

  private suspend fun postAdminAction(
    userJwt: String,
    payload: JSONObject,
    onRefreshToken: (suspend () -> String?)?,
  ): Pair<Boolean, JSONObject?> = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured || userJwt.isBlank()) return@withContext false to null
    fun buildReq(token: String) = Request.Builder()
      .url("${SupabaseConfig.SUPABASE_URL}/functions/v1/admin-dashboard")
      .addHeader("Authorization", "Bearer $token")
      .addHeader("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
      .apply { if (deviceIdHash.isNotBlank()) addHeader("X-Device-Id", deviceIdHash) }
      .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
      .build()
    runCatching {
      executeWithAuthRefresh(userJwt, onRefreshToken, ::buildReq).use { resp ->
        val raw = resp.body?.string().orEmpty()
        val obj = runCatching { JSONObject(raw) }.getOrNull()
        resp.isSuccessful to obj
      }
    }.getOrElse { false to null }
  }

  suspend fun submitCrashReport(
    userJwt: String,
    report: QueuedCrashReport,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean {
    val payload = JSONObject().apply {
      put("action", "submit_crash")
      put("isFatal", report.isFatal)
      put("appVersion", report.appVersion)
      put("androidVersion", report.androidVersion)
      put("deviceModel", report.deviceModel)
      put("screenName", report.screenName)
      put("errorTitle", report.errorTitle)
      put("stackTrace", report.stackTrace)
    }
    return postAdminAction(userJwt, payload, onRefreshToken).first
  }

  suspend fun submitFeedback(
    userJwt: String,
    category: String,
    message: String,
    appVersion: String,
    runId: String = "",
    bookTitle: String = "",
    chapterNum: Int? = null,
    turnId: String = "",
    onRefreshToken: (suspend () -> String?)? = null,
  ): Pair<Boolean, String?> {
    val payload = JSONObject().apply {
      put("action", "submit_feedback")
      put("category", category)
      put("message", message)
      put("appVersion", appVersion)
      if (runId.isNotBlank()) put("runId", runId)
      if (bookTitle.isNotBlank()) put("bookTitle", bookTitle)
      if (chapterNum != null) put("chapterNum", chapterNum)
      if (turnId.isNotBlank()) put("turnId", turnId)
    }
    val (ok, obj) = postAdminAction(userJwt, payload, onRefreshToken)
    val err = if (ok) null else obj?.optString("error")?.takeIf { it.isNotBlank() } ?: "Could not send feedback."
    return ok to err
  }

  suspend fun fetchDevDashboard(
    userJwt: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Pair<DevDashboardData?, String?> {
    val payload = JSONObject().put("action", "dashboard_summary")
    val (ok, obj) = postAdminAction(userJwt, payload, onRefreshToken)
    if (!ok || obj == null) {
      val err = obj?.optString("error")?.takeIf { it.isNotBlank() } ?: "Could not load dashboard."
      return null to err
    }
    val m = obj.optJSONObject("metrics") ?: JSONObject()
    val booksArr = obj.optJSONArray("topBooks") ?: JSONArray()
    val bookFunnelArr = obj.optJSONArray("bookFunnel") ?: JSONArray()
    val dailyTurnsArr = obj.optJSONArray("dailyTurns7d") ?: JSONArray()
    val genreArr = obj.optJSONArray("genreDemand") ?: JSONArray()
    val customGenreArr = obj.optJSONArray("customGenreDemand") ?: JSONArray()
    val playersArr = obj.optJSONArray("recentPlayers") ?: JSONArray()
    val fullPlayersArr = obj.optJSONArray("players") ?: JSONArray()
    val activityArr = obj.optJSONArray("activityEvents") ?: JSONArray()
    val ageObj = obj.optJSONObject("ageBreakdown") ?: JSONObject()
    val keysArr = obj.optJSONArray("keys") ?: JSONArray()
    val crashesArr = obj.optJSONArray("crashes") ?: JSONArray()
    val fbArr = obj.optJSONArray("feedback") ?: JSONArray()
    val testersArr = obj.optJSONArray("testers") ?: JSONArray()
    val cfg = obj.optJSONObject("appConfig") ?: JSONObject()

    val data = DevDashboardData(
      activeUsersToday = m.optInt("activeUsersToday", 0),
      activeUsers7d = m.optInt("activeUsers7d", 0),
      returningUsers7d = m.optInt("returningUsers7d", 0),
      totalUsers = m.optInt("totalUsers", 0),
      freeUsers = m.optInt("freeUsers", 0),
      betaUsers = m.optInt("betaUsers", 0),
      paidUsers = m.optInt("paidUsers", 0),
      turnsToday = m.optInt("turnsToday", 0),
      turns7d = m.optInt("turns7d", 0),
      customToday = m.optInt("customToday", 0),
      custom7d = m.optInt("custom7d", 0),
      estimatedSpendTodayUsd = m.optDouble("estimatedSpendTodayUsd", 0.0),
      estimatedSpend7dUsd = m.optDouble("estimatedSpend7dUsd", 0.0),
      totalStories = m.optInt("totalStories", 0),
      reachedCh2 = m.optInt("reachedCh2", 0),
      completedStories = m.optInt("completedStories", 0),
      featuredStoriesCount = m.optInt("featuredStoriesCount", 0),
      customStoriesCount = m.optInt("customStoriesCount", 0),
      wildcardStoriesCount = m.optInt("wildcardStoriesCount", 0),
      totalKeys = m.optInt("totalKeys", 0),
      healthyKeys = m.optInt("healthyKeys", 0),
      openRouterBalanceUsd = if (m.has("openRouterBalanceUsd") && !m.isNull("openRouterBalanceUsd")) m.optDouble("openRouterBalanceUsd") else null,
      openRouterUsedUsd = if (m.has("openRouterUsedUsd") && !m.isNull("openRouterUsedUsd")) m.optDouble("openRouterUsedUsd") else null,
      topBooks = buildList {
        for (i in 0 until booksArr.length()) {
          val o = booksArr.optJSONObject(i) ?: continue
          add(DevBookStat(o.optString("title"), o.optInt("count")))
        }
      },
      bookFunnel = buildList {
        for (i in 0 until bookFunnelArr.length()) {
          val o = bookFunnelArr.optJSONObject(i) ?: continue
          add(
            DevBookFunnel(
              title = o.optString("title"),
              started = o.optInt("started", 0),
              reachedCh2 = o.optInt("reachedCh2", 0),
              completed = o.optInt("completed", 0),
            ),
          )
        }
      },
      dailyTurns7d = buildList {
        for (i in 0 until dailyTurnsArr.length()) {
          val o = dailyTurnsArr.optJSONObject(i) ?: continue
          add(
            DevDailyTurns(
              date = o.optString("date"),
              label = o.optString("label"),
              turns = o.optInt("turns", 0),
            ),
          )
        }
      },
      genreDemand = buildList {
        for (i in 0 until genreArr.length()) {
          val o = genreArr.optJSONObject(i) ?: continue
          add(DevGenreStat(o.optString("genre"), o.optInt("count")))
        }
      },
      customGenreDemand = buildList {
        for (i in 0 until customGenreArr.length()) {
          val o = customGenreArr.optJSONObject(i) ?: continue
          add(DevGenreStat(o.optString("genre"), o.optInt("count")))
        }
      },
      recentPlayers = buildList {
        for (i in 0 until playersArr.length()) {
          val o = playersArr.optJSONObject(i) ?: continue
          val prefs = o.optJSONArray("preferredGenres") ?: JSONArray()
          add(
            DevPlayerActivity(
              email = o.optString("email"),
              lastActiveAt = o.optString("lastActiveAt").takeIf { it.isNotBlank() && it != "null" },
              turns24h = o.optInt("turns24h", 0),
              turns7d = o.optInt("turns7d", 0),
              lastTitle = o.optString("lastTitle", ""),
              lastMode = o.optString("lastMode", ""),
              lastChapter = o.optInt("lastChapter", 0),
              preferredGenres = buildList {
                for (j in 0 until prefs.length()) {
                  val g = prefs.optString(j).trim()
                  if (g.isNotBlank()) add(g)
                }
              },
            ),
          )
        }
      },
      players = buildList {
        for (i in 0 until fullPlayersArr.length()) {
          val o = fullPlayersArr.optJSONObject(i) ?: continue
          val prefs = o.optJSONArray("preferredGenres") ?: JSONArray()
          val cust = o.optJSONArray("customGenres") ?: JSONArray()
          val storiesArr = o.optJSONArray("stories") ?: JSONArray()
          add(
            DevPlayerDetail(
              userId = o.optString("userId"),
              email = o.optString("email"),
              tier = o.optString("tier", "FREE"),
              ageTier = o.optString("ageTier", "UNSET"),
              createdAt = o.optString("createdAt").takeIf { it.isNotBlank() && it != "null" },
              lastActiveAt = o.optString("lastActiveAt").takeIf { it.isNotBlank() && it != "null" },
              turns24h = o.optInt("turns24h", 0),
              turns7d = o.optInt("turns7d", 0),
              dailyCap = if (o.isNull("dailyCap")) null else o.optInt("dailyCap"),
              effectiveDailyCap = o.optInt("effectiveDailyCap", 25),
              remainingToday = o.optInt("remainingToday", 25),
              pendingNotice = o.optString("pendingNotice", ""),
              preferredGenres = buildList {
                for (j in 0 until prefs.length()) {
                  val g = prefs.optString(j).trim()
                  if (g.isNotBlank()) add(g)
                }
              },
              customGenres = buildList {
                for (j in 0 until cust.length()) {
                  val g = cust.optString(j).trim()
                  if (g.isNotBlank()) add(g)
                }
              },
              stories = buildList {
                for (j in 0 until storiesArr.length()) {
                  val s = storiesArr.optJSONObject(j) ?: continue
                  add(
                    DevPlayerStory(
                      title = s.optString("title", "Untitled"),
                      mode = s.optString("mode", "Featured"),
                      chapter = s.optInt("chapter", 1),
                      state = s.optString("state", "ACTIVE"),
                      updatedAt = s.optString("updatedAt", ""),
                    ),
                  )
                }
              },
            ),
          )
        }
      },
      activityEvents = buildList {
        for (i in 0 until activityArr.length()) {
          val o = activityArr.optJSONObject(i) ?: continue
          add(
            DevActivityItem(
              id = o.optString("id"),
              type = o.optString("type", "SIGNUP"),
              title = o.optString("title"),
              detail = o.optString("detail"),
              createdAt = o.optString("created_at"),
            ),
          )
        }
      },
      ageBreakdown = buildMap {
        ageObj.keys().forEach { k -> put(k, ageObj.optInt(k, 0)) }
      },
      keys = buildList {
        for (i in 0 until keysArr.length()) {
          val o = keysArr.optJSONObject(i) ?: continue
          add(
            DevKeyStatus(
              id = o.optInt("id"),
              tier = o.optString("tier"),
              provider = o.optString("provider", "GEMINI"),
              isHealthy = o.optBoolean("isHealthy"),
              failures = o.optInt("failures"),
              successes = o.optInt("successes"),
              lastErrorReason = o.optString("lastErrorReason", ""),
            ),
          )
        }
      },
      crashes = buildList {
        for (i in 0 until crashesArr.length()) {
          val o = crashesArr.optJSONObject(i) ?: continue
          add(
            DevCrashItem(
              id = o.optLong("id"),
              userEmail = o.optString("user_email"),
              isFatal = o.optBoolean("is_fatal", true),
              appVersion = o.optString("app_version"),
              androidVersion = o.optString("android_version"),
              deviceModel = o.optString("device_model"),
              screenName = o.optString("screen_name"),
              errorTitle = o.optString("error_title"),
              stackTrace = o.optString("stack_trace"),
              createdAt = o.optString("created_at"),
            ),
          )
        }
      },
      feedback = buildList {
        for (i in 0 until fbArr.length()) {
          val o = fbArr.optJSONObject(i) ?: continue
          add(
            DevFeedbackItem(
              id = o.optLong("id"),
              userEmail = o.optString("user_email"),
              category = o.optString("category", "FEEDBACK"),
              message = o.optString("message"),
              appVersion = o.optString("app_version"),
              bookTitle = o.optString("book_title"),
              chapterNum = if (o.isNull("chapter_num")) null else o.optInt("chapter_num"),
              createdAt = o.optString("created_at"),
            ),
          )
        }
      },
      testers = buildList {
        for (i in 0 until testersArr.length()) {
          val o = testersArr.optJSONObject(i) ?: continue
          add(
            DevTesterItem(
              email = o.optString("email"),
              badgeLabel = o.optString("badge_label"),
              lastActiveAt = o.optString("last_active_at").takeIf { it.isNotBlank() && it != "null" },
              turns24h = o.optInt("turns_24h", 0),
            ),
          )
        }
      },
      appConfig = DevAppConfig(
        latestVersion = cfg.optString("latest_version", "7.2.0"),
        apkUrl = cfg.optString("apk_url", ""),
        noticeMessage = cfg.optString("notice_message", ""),
      ),
    )
    return data to null
  }

  suspend fun resolveCrash(
    userJwt: String,
    crashId: Long?,
    resolveAll: Boolean = false,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean {
    val payload = JSONObject().apply {
      put("action", "resolve_crash")
      if (crashId != null) put("id", crashId)
      if (resolveAll) put("all", true)
    }
    return postAdminAction(userJwt, payload, onRefreshToken).first
  }

  suspend fun resolveFeedback(
    userJwt: String,
    feedbackId: Long,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean {
    val payload = JSONObject().apply {
      put("action", "resolve_feedback")
      put("id", feedbackId)
    }
    return postAdminAction(userJwt, payload, onRefreshToken).first
  }

  suspend fun resetKeyCooldowns(
    userJwt: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean = postAdminAction(userJwt, JSONObject().put("action", "reset_key_cooldowns"), onRefreshToken).first

  suspend fun manageTester(
    userJwt: String,
    email: String,
    role: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Pair<Boolean, String?> {
    val payload = JSONObject().apply {
      put("action", "manage_tester")
      put("email", email)
      put("role", role)
    }
    val (ok, obj) = postAdminAction(userJwt, payload, onRefreshToken)
    val err = if (ok) null else obj?.optString("error")?.takeIf { it.isNotBlank() } ?: "Could not update tester."
    return ok to err
  }

  suspend fun updateAppConfig(
    userJwt: String,
    latestVersion: String,
    apkUrl: String,
    noticeMessage: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Boolean {
    val payload = JSONObject().apply {
      put("action", "update_app_config")
      put("latestVersion", latestVersion)
      put("apkUrl", apkUrl)
      put("noticeMessage", noticeMessage)
    }
    return postAdminAction(userJwt, payload, onRefreshToken).first
  }

  suspend fun resetPlayerQuota(
    userJwt: String,
    userId: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Pair<Boolean, String?> {
    val payload = JSONObject().apply {
      put("action", "reset_player_quota")
      put("userId", userId)
    }
    val (ok, obj) = postAdminAction(userJwt, payload, onRefreshToken)
    val err = if (ok) null else obj?.optString("error")?.takeIf { it.isNotBlank() } ?: "Could not reset quota."
    return ok to err
  }

  suspend fun setPlayerQuota(
    userJwt: String,
    userId: String,
    dailyCap: Int?,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Pair<Boolean, String?> {
    val payload = JSONObject().apply {
      put("action", "set_player_quota")
      put("userId", userId)
      put("dailyCap", dailyCap ?: JSONObject.NULL)
    }
    val (ok, obj) = postAdminAction(userJwt, payload, onRefreshToken)
    val err = if (ok) null else obj?.optString("error")?.takeIf { it.isNotBlank() } ?: "Could not update quota."
    return ok to err
  }

  suspend fun sendPlayerNotice(
    userJwt: String,
    userId: String,
    message: String,
    onRefreshToken: (suspend () -> String?)? = null,
  ): Pair<Boolean, String?> {
    val payload = JSONObject().apply {
      put("action", "send_player_notice")
      put("userId", userId)
      put("message", message)
    }
    val (ok, obj) = postAdminAction(userJwt, payload, onRefreshToken)
    val err = if (ok) null else obj?.optString("error")?.takeIf { it.isNotBlank() } ?: "Could not send message."
    return ok to err
  }
}
