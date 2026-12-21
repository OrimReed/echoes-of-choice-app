package com.echoesofchoice.app.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.echoesofchoice.app.MainActivity
import com.echoesofchoice.app.R
import com.echoesofchoice.app.data.ExportAndUpdateHelper
import com.echoesofchoice.app.data.SettingsStore
import java.util.concurrent.TimeUnit

class UpdateCheckWorker(
  appContext: Context,
  workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

  override suspend fun doWork(): Result {
    return runCatching {
      val settings = SettingsStore(applicationContext)
      val installedCode = ExportAndUpdateHelper.getInstalledVersionCode(applicationContext)
      val config = ExportAndUpdateHelper.fetchAppConfig() ?: return Result.success()
      val eval = ExportAndUpdateHelper.evaluateUpdate(
        config = config,
        installedVersionCode = installedCode,
        betaEnabled = settings.isBetaChannelEnabled(),
      )
      if (!eval.hasUpdate || eval.targetVersionCode <= installedCode) {
        return Result.success()
      }
      if (eval.targetVersionCode <= settings.getLastNotifiedVersionCode()) {
        return Result.success()
      }
      if (!ExportAndUpdateHelper.isAllowedReleaseUrl(eval.downloadUrl)) {
        return Result.success()
      }
      if (eval.hasUpdate && eval.targetVersionCode > installedCode && ExportAndUpdateHelper.isAllowedReleaseUrl(eval.downloadUrl)) {
        val notified = postUpdateNotification(
          context = applicationContext,
          versionLabel = eval.targetVersionLabel,
          versionCode = eval.targetVersionCode,
          downloadUrl = eval.downloadUrl,
          isBeta = eval.isBeta,
        )
        if (notified) {
          settings.setLastNotifiedVersionCode(eval.targetVersionCode)
        }
      }
      Result.success()
    }.getOrDefault(Result.success())
  }

  private fun postUpdateNotification(
    context: Context,
    versionLabel: String,
    versionCode: Int,
    downloadUrl: String,
    isBeta: Boolean,
  ): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return false
    }
    ensureChannel(context)
    val tapIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_UPDATE_APK_URL, downloadUrl)
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      REQUEST_CODE,
      tapIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val title = if (isBeta) "Echoes $versionLabel (Beta) is out" else "Echoes $versionLabel is out"
    val body = if (isBeta) {
      "Tap to install the latest early-access build."
    } else {
      "Tap to download the latest edition."
    }
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_echoes)
      .setContentTitle(title)
      .setContentText(body)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()
    NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_BASE + (versionCode % 100), notification)
    return true
  }

  companion object {
    const val CHANNEL_ID = "app_updates"
    const val EXTRA_UPDATE_APK_URL = "extra_update_apk_url"
    private const val UNIQUE_WORK_NAME = "echoes_update_check"
    private const val REQUEST_CODE = 5101
    private const val NOTIFICATION_ID_BASE = 5200

    fun schedule(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()
      val request = PeriodicWorkRequestBuilder<UpdateCheckWorker>(24, TimeUnit.HOURS)
        .setConstraints(constraints)
        .build()
      WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
        UNIQUE_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        request,
      )
    }

    private fun ensureChannel(context: Context) {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
          val channel = NotificationChannel(
            CHANNEL_ID,
            "App Updates",
            NotificationManager.IMPORTANCE_LOW,
          ).apply {
            description = "Quiet alerts when a new Echoes of Choice release is out."
          }
          manager.createNotificationChannel(channel)
        }
      }
    }
  }
}
