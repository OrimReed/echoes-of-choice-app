package com.echoesofchoice.app.data

import android.content.Context
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject

data class QueuedCrashReport(
  val isFatal: Boolean,
  val appVersion: String,
  val androidVersion: String,
  val deviceModel: String,
  val screenName: String,
  val errorTitle: String,
  val stackTrace: String,
)

object CrashReporter {
  private const val PREFS_NAME = "echoes_crash_queue"
  private const val KEY_QUEUE = "pending_reports"
  private const val MAX_QUEUED = 10

  @Volatile
  private var installed = false

  @Volatile
  private var currentScreenProvider: () -> String = { "UNKNOWN" }

  fun updateScreenProvider(provider: () -> String) {
    currentScreenProvider = provider
  }

  fun install(context: Context) {
    if (installed) return
    installed = true
    val appContext = context.applicationContext
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      runCatching {
        val title = "${throwable::class.java.simpleName}: ${throwable.message.orEmpty()}".take(200)
        val trace = throwable.stackTraceToString().take(4000)
        enqueueSync(
          context = appContext,
          isFatal = true,
          screenName = runCatching { currentScreenProvider() }.getOrDefault("UNKNOWN"),
          errorTitle = title,
          stackTrace = trace,
        )
      }
      previousHandler?.uncaughtException(thread, throwable)
    }
  }

  fun queueNonFatal(
    context: Context,
    screenName: String,
    errorTitle: String,
    stackTrace: String = "",
  ) {
    runCatching {
      enqueueSync(
        context = context.applicationContext,
        isFatal = false,
        screenName = screenName,
        errorTitle = errorTitle.take(200),
        stackTrace = stackTrace.take(4000),
      )
    }
  }

  private fun enqueueSync(
    context: Context,
    isFatal: Boolean,
    screenName: String,
    errorTitle: String,
    stackTrace: String,
  ) {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val arr = runCatching { JSONArray(prefs.getString(KEY_QUEUE, "[]") ?: "[]") }.getOrElse { JSONArray() }
    val appVersion = runCatching {
      context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "7.2.0"
    }.getOrDefault("7.2.0")

    val item = JSONObject().apply {
      put("isFatal", isFatal)
      put("appVersion", appVersion)
      put("androidVersion", "Android ${Build.VERSION.RELEASE ?: Build.VERSION.SDK_INT}")
      put("deviceModel", "${Build.MANUFACTURER} ${Build.MODEL}".trim())
      put("screenName", screenName.take(60))
      put("errorTitle", errorTitle.take(200))
      put("stackTrace", stackTrace.take(4000))
    }
    arr.put(item)

    val trimmed = JSONArray()
    val start = (arr.length() - MAX_QUEUED).coerceAtLeast(0)
    for (i in start until arr.length()) {
      trimmed.put(arr.get(i))
    }
    prefs.edit().putString(KEY_QUEUE, trimmed.toString()).commit()
  }

  fun peekAll(context: Context): List<QueuedCrashReport> {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val arr = runCatching { JSONArray(prefs.getString(KEY_QUEUE, "[]") ?: "[]") }.getOrElse { JSONArray() }
    val out = mutableListOf<QueuedCrashReport>()
    for (i in 0 until arr.length()) {
      val o = arr.optJSONObject(i) ?: continue
      out.add(
        QueuedCrashReport(
          isFatal = o.optBoolean("isFatal", true),
          appVersion = o.optString("appVersion", ""),
          androidVersion = o.optString("androidVersion", ""),
          deviceModel = o.optString("deviceModel", ""),
          screenName = o.optString("screenName", ""),
          errorTitle = o.optString("errorTitle", ""),
          stackTrace = o.optString("stackTrace", ""),
        ),
      )
    }
    return out
  }

  fun clearAll(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .remove(KEY_QUEUE)
      .apply()
  }
}
