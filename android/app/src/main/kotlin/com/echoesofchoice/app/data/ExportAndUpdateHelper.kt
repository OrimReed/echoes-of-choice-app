package com.echoesofchoice.app.data

import android.content.Context
import android.net.Uri
import android.os.Build
import com.echoesofchoice.app.ai.SupabaseConfig
import com.echoesofchoice.app.domain.FullSaveSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseCheckResult(
  val latestVersion: String,
  val latestVersionCode: Int,
  val releaseUrl: String,
  val isNewer: Boolean,
  val isBeta: Boolean = false,
  val isRequired: Boolean = false,
)

data class AppConfigUpdateInfo(
  val latestVersion: String = "",
  val latestVersionCode: Int = 0,
  val apkUrl: String = "",
  val latestBetaTag: String = "",
  val latestBetaCode: Int = 0,
  val latestBetaUrl: String = "",
  val minVersionCode: Int = 0,
)

data class UpdateEvaluation(
  val hasUpdate: Boolean,
  val targetVersionLabel: String,
  val targetVersionCode: Int,
  val downloadUrl: String,
  val isBeta: Boolean,
  val isRequired: Boolean,
)

/**
 * Handles story PDF export, Supabase app_config beta-first update checks,
 * and safe release URL verification.
 */
object ExportAndUpdateHelper {

  private const val STABLE_FALLBACK_URL =
    "https://github.com/OrimReed/echoes-of-choice-app/releases/latest/download/Echoes-of-Choice.apk"
  private const val ALLOWED_RELEASES_PREFIX =
    "https://github.com/OrimReed/echoes-of-choice-app/releases/"

  fun exportStoryPdfUri(
    context: Context,
    db: EchoesDatabaseHelper,
    snapshot: FullSaveSnapshot,
    format: ExportFormat = ExportFormat.FINISHED_BOOK,
  ): Uri {
    val allTurns = db.getAllTurnsForRun(snapshot.run.id)
    return StoryPdfExporter.exportToPdfUri(context, snapshot, allTurns, format)
  }

  fun saveStoryPdfToDownloads(
    context: Context,
    db: EchoesDatabaseHelper,
    snapshot: FullSaveSnapshot,
    format: ExportFormat = ExportFormat.FINISHED_BOOK,
  ): SavedPdfResult {
    val allTurns = db.getAllTurnsForRun(snapshot.run.id)
    return StoryPdfExporter.saveToDownloads(context, snapshot, allTurns, format)
  }

  fun getInstalledVersionCode(context: Context): Int = runCatching {
    val pm = context.packageManager
    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
      @Suppress("DEPRECATION")
      pm.getPackageInfo(context.packageName, 0)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      pkgInfo.longVersionCode.toInt()
    } else {
      @Suppress("DEPRECATION")
      pkgInfo.versionCode
    }
  }.getOrDefault(1)

  fun getInstalledVersionName(context: Context): String = runCatching {
    val pm = context.packageManager
    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
    } else {
      @Suppress("DEPRECATION")
      pm.getPackageInfo(context.packageName, 0)
    }
    pkgInfo.versionName ?: "9.1.0"
  }.getOrDefault("9.1.0")

  fun isAllowedReleaseUrl(url: String?): Boolean {
    val clean = url?.trim().orEmpty()
    if (!clean.startsWith("https://")) return false
    if (clean.contains(" ") || clean.contains("\n")) return false
    return clean.startsWith(ALLOWED_RELEASES_PREFIX)
  }

  fun normalizeVersionLabel(raw: String): String {
    val cleaned = raw.trim().removePrefix("v").removePrefix("V")
    return if (cleaned.isBlank()) "" else "v$cleaned"
  }

  /**
   * Pure versionCode-based update evaluator:
   * - Never downgrades (strictly remoteCode > installedVersionCode)
   * - Beta testers get whichever of stable or beta has the higher versionCode
   * - Stable users only see stable releases
   * - minVersionCode > 0 forces update only when installedVersionCode < minVersionCode
   */
  fun evaluateUpdate(
    config: AppConfigUpdateInfo,
    installedVersionCode: Int,
    betaEnabled: Boolean,
  ): UpdateEvaluation {
    val stableCode = config.latestVersionCode
    val stableUrl = config.apkUrl.trim().takeIf { isAllowedReleaseUrl(it) } ?: STABLE_FALLBACK_URL
    val stableLabel = normalizeVersionLabel(config.latestVersion)

    val betaCode = if (betaEnabled) config.latestBetaCode else 0
    val betaUrl = config.latestBetaUrl.trim().takeIf { isAllowedReleaseUrl(it) } ?: ""
    val betaLabel = normalizeVersionLabel(config.latestBetaTag)

    val isRequired = config.minVersionCode > 0 && installedVersionCode < config.minVersionCode

    val useBeta = betaEnabled && betaCode > stableCode && betaCode > installedVersionCode && betaUrl.isNotBlank()
    if (useBeta) {
      return UpdateEvaluation(
        hasUpdate = true,
        targetVersionLabel = betaLabel.ifBlank { "beta" },
        targetVersionCode = betaCode,
        downloadUrl = betaUrl,
        isBeta = true,
        isRequired = isRequired,
      )
    }

    if (stableCode > installedVersionCode && stableLabel.isNotBlank()) {
      return UpdateEvaluation(
        hasUpdate = true,
        targetVersionLabel = stableLabel,
        targetVersionCode = stableCode,
        downloadUrl = stableUrl,
        isBeta = false,
        isRequired = isRequired,
      )
    }

    return UpdateEvaluation(
      hasUpdate = isRequired,
      targetVersionLabel = stableLabel.ifBlank { "latest" },
      targetVersionCode = maxOf(stableCode, config.minVersionCode),
      downloadUrl = stableUrl,
      isBeta = false,
      isRequired = isRequired,
    )
  }

  /**
   * Unauthenticated read-only fetch of single-row public.app_config using SUPABASE_ANON_KEY.
   * Safe for WorkManager background checks even when a user's JWT is expired or absent.
   */
  suspend fun fetchAppConfig(): AppConfigUpdateInfo? = withContext(Dispatchers.IO) {
    if (!SupabaseConfig.isConfigured) return@withContext null
    val url = "${SupabaseConfig.SUPABASE_URL}/rest/v1/app_config?id=eq.1&select=latest_version,latest_version_code,apk_url,latest_beta_tag,latest_beta_code,latest_beta_url,min_version_code"
    var conn: HttpURLConnection? = null
    try {
      conn = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 7000
        readTimeout = 7000
        setRequestProperty("apikey", SupabaseConfig.SUPABASE_ANON_KEY)
        setRequestProperty("Authorization", "Bearer ${SupabaseConfig.SUPABASE_ANON_KEY}")
      }
      if (conn.responseCode != 200) return@withContext null
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val arr = JSONArray(body)
      if (arr.length() == 0) return@withContext null
      val obj = arr.optJSONObject(0) ?: return@withContext null
      fun JSONObject.safeStr(key: String): String =
        if (isNull(key)) "" else optString(key, "").trim()
      AppConfigUpdateInfo(
        latestVersion = obj.safeStr("latest_version"),
        latestVersionCode = if (obj.isNull("latest_version_code")) 0 else obj.optInt("latest_version_code", 0),
        apkUrl = obj.safeStr("apk_url"),
        latestBetaTag = obj.safeStr("latest_beta_tag"),
        latestBetaCode = if (obj.isNull("latest_beta_code")) 0 else obj.optInt("latest_beta_code", 0),
        latestBetaUrl = obj.safeStr("latest_beta_url"),
        minVersionCode = if (obj.isNull("min_version_code")) 0 else obj.optInt("min_version_code", 0),
      )
    } catch (_: Exception) {
      null
    } finally {
      conn?.disconnect()
    }
  }

  suspend fun checkForUpdates(
    installedVersionName: String,
    installedVersionCode: Int,
    betaEnabled: Boolean,
  ): ReleaseCheckResult = withContext(Dispatchers.IO) {
    val cfg = fetchAppConfig()
    if (cfg != null) {
      val eval = evaluateUpdate(cfg, installedVersionCode, betaEnabled)
      return@withContext ReleaseCheckResult(
        latestVersion = eval.targetVersionLabel.removePrefix("v"),
        latestVersionCode = eval.targetVersionCode,
        releaseUrl = eval.downloadUrl,
        isNewer = eval.hasUpdate,
        isBeta = eval.isBeta,
        isRequired = eval.isRequired,
      )
    }
    checkLatestGithubRelease(installedVersionName, installedVersionCode)
  }

  private fun checkLatestGithubRelease(currentVersion: String, installedCode: Int): ReleaseCheckResult {
    val cleanCurrent = currentVersion.removePrefix("v").trim()
    val webConn = (URL("https://github.com/OrimReed/echoes-of-choice-app/releases/latest")
      .openConnection() as HttpURLConnection).apply {
      instanceFollowRedirects = false
      requestMethod = "HEAD"
      connectTimeout = 8000
      readTimeout = 8000
      setRequestProperty("User-Agent", "EchoesOfChoice-Android")
    }
    try {
      val webCode = webConn.responseCode
      val location = webConn.getHeaderField("Location").orEmpty().trim()
      if (webCode in 300..399 && location.contains("/releases/tag/")) {
        val tag = location.substringAfterLast("/releases/tag/").substringBefore("?").trim()
        val cleanLatest = tag.removePrefix("v").trim()
        if (cleanLatest.isNotBlank()) {
          val isNewer = isVersionNameNewer(cleanLatest, cleanCurrent)
          return ReleaseCheckResult(
            latestVersion = cleanLatest,
            latestVersionCode = if (isNewer) installedCode + 1 else installedCode,
            releaseUrl = "https://github.com/OrimReed/echoes-of-choice-app/releases/download/$tag/Echoes-of-Choice.apk",
            isNewer = isNewer,
          )
        }
      }
    } catch (_: Exception) {
      // Fall through to GitHub REST fallback
    } finally {
      webConn.disconnect()
    }

    val conn = (URL("https://api.github.com/repos/OrimReed/echoes-of-choice-app/releases/latest")
      .openConnection() as HttpURLConnection).apply {
      connectTimeout = 8000
      readTimeout = 8000
      setRequestProperty("Accept", "application/vnd.github+json")
      setRequestProperty("User-Agent", "EchoesOfChoice-Android")
    }
    try {
      if (conn.responseCode != 200) error("Update check failed (${conn.responseCode})")
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val json = JSONObject(body)
      val tag = json.optString("tag_name", "").trim()
      val cleanLatest = tag.removePrefix("v").trim()
      val exactUrl = "https://github.com/OrimReed/echoes-of-choice-app/releases/download/$tag/Echoes-of-Choice.apk"
      val isNewer = isVersionNameNewer(cleanLatest, cleanCurrent)
      return ReleaseCheckResult(
        latestVersion = cleanLatest,
        latestVersionCode = if (isNewer) installedCode + 1 else installedCode,
        releaseUrl = exactUrl,
        isNewer = isNewer,
      )
    } finally {
      conn.disconnect()
    }
  }

  /**
   * Fallback SemVer comparison (handles pre-release suffixes: 9.1.0-beta.1 < 9.1.0-beta.2 < 9.1.0).
   */
  internal fun isVersionNameNewer(candidate: String, current: String): Boolean {
    val cClean = candidate.trim().removePrefix("v").removePrefix("V")
    val curClean = current.trim().removePrefix("v").removePrefix("V")
    val cBase = cClean.substringBefore("-").split('.').map { it.toIntOrNull() ?: return false }
    val curBase = curClean.substringBefore("-").split('.').map { it.toIntOrNull() ?: return false }
    val maxLen = maxOf(cBase.size, curBase.size)
    for (i in 0 until maxLen) {
      val a = cBase.getOrElse(i) { 0 }
      val b = curBase.getOrElse(i) { 0 }
      if (a > b) return true
      if (a < b) return false
    }
    val cPre = cClean.substringAfter("-", "")
    val curPre = curClean.substringAfter("-", "")
    if (cPre.isEmpty() && curPre.isNotEmpty()) return true
    if (cPre.isNotEmpty() && curPre.isEmpty()) return false
    if (cPre.isEmpty() && curPre.isEmpty()) return false
    val cNum = Regex("""\d+$""").find(cPre)?.value?.toIntOrNull() ?: 0
    val curNum = Regex("""\d+$""").find(curPre)?.value?.toIntOrNull() ?: 0
    return cNum > curNum
  }
}
