package com.echoesofchoice.app.data

import android.content.Context
import android.net.Uri
import com.echoesofchoice.app.domain.FullSaveSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseCheckResult(
  val latestVersion: String,
  val releaseUrl: String,
  val isNewer: Boolean,
)

/**
 * Handles story PDF/Markdown export and GitHub release update checks.
 */
object ExportAndUpdateHelper {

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

  fun exportStoryMarkdown(db: EchoesDatabaseHelper, snapshot: FullSaveSnapshot): String {
    val allTurns = db.getAllTurnsForRun(snapshot.run.id)
    val sb = StringBuilder()
    sb.appendLine("# ${snapshot.run.title}")
    sb.appendLine("*Played as ${snapshot.character.name}*")
    sb.appendLine()
    var lastAct = 0
    allTurns.forEach { t ->
      if (t.actNumber != lastAct) {
        lastAct = t.actNumber
        sb.appendLine("## Chapter $lastAct")
        sb.appendLine()
      }
      if (!t.playerInput.isNullOrBlank()) {
        sb.appendLine("> ${t.playerInput}")
        sb.appendLine()
      }
      sb.appendLine(t.proseText)
      sb.appendLine()
    }
    return sb.toString()
  }

  suspend fun checkLatestGithubRelease(currentVersion: String): ReleaseCheckResult = withContext(Dispatchers.IO) {
    val cleanCurrent = currentVersion.removePrefix("v").trim()
    val directApkUrl = "https://github.com/OrimReed/echoes-of-choice-app/releases/latest/download/Echoes-of-Choice.apk"

    // Check web redirect first (no 60/hr GitHub API rate limit)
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
          return@withContext ReleaseCheckResult(
            latestVersion = cleanLatest,
            releaseUrl = directApkUrl,
            isNewer = isVersionNewer(cleanLatest, cleanCurrent),
          )
        }
      }
    } catch (_: Exception) {
      // Fall through to GitHub REST API fallback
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
      val code = conn.responseCode
      if (code != 200) {
        error("Update check failed ($code)")
      }
      val body = conn.inputStream.bufferedReader().use { it.readText() }
      val json = JSONObject(body)
      val tag = json.optString("tag_name", "").trim()
      val cleanLatest = tag.removePrefix("v").trim()
      val assets = json.optJSONArray("assets")
      var apkDownloadUrl = ""
      if (assets != null) {
        for (i in 0 until assets.length()) {
          val asset = assets.optJSONObject(i) ?: continue
          val name = asset.optString("name", "")
          val dl = asset.optString("browser_download_url", "").trim()
          if (name.endsWith(".apk", ignoreCase = true) && dl.isNotBlank()) {
            apkDownloadUrl = dl
            break
          }
        }
      }
      val releaseUrl = apkDownloadUrl.ifBlank { directApkUrl }
      ReleaseCheckResult(
        latestVersion = cleanLatest,
        releaseUrl = releaseUrl,
        isNewer = isVersionNewer(cleanLatest, cleanCurrent),
      )
    } finally {
      conn.disconnect()
    }
  }

  private fun isVersionNewer(candidate: String, current: String): Boolean {
    val cParts = candidate.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
    val curParts = current.split('.').mapNotNull { it.takeWhile(Char::isDigit).toIntOrNull() }
    val maxLen = maxOf(cParts.size, curParts.size)
    for (i in 0 until maxLen) {
      val a = cParts.getOrElse(i) { 0 }
      val b = curParts.getOrElse(i) { 0 }
      if (a > b) return true
      if (a < b) return false
    }
    return false
  }
}
