package com.echoesofchoice.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.echoesofchoice.app.MainActivity
import com.echoesofchoice.app.R

object ReadingReminderScheduler {
  const val CHANNEL_ID = "reading_reminders"
  private const val REQUEST_CODE = 4201
  private const val NOTIFICATION_ID = 4202
  private const val REFILL_REQUEST_CODE = 4203
  private const val REFILL_NOTIFICATION_ID = 4204
  private const val ACTION_REMINDER = "com.echoesofchoice.app.ACTION_READING_REMINDER"
  private const val ACTION_INKWELL_REFILL = "com.echoesofchoice.app.ACTION_INKWELL_REFILL"
  private const val EXTRA_BOOK_TITLE = "extra_book_title"
  private const val THREE_DAYS_MS = 3L * 24L * 60L * 60L * 1000L

  fun sync(context: Context, enabled: Boolean, bookTitle: String? = null) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pendingIntent = reminderPendingIntent(context, bookTitle)
    if (!enabled) {
      alarmManager.cancel(pendingIntent)
      alarmManager.cancel(refillPendingIntent(context, bookTitle))
      return
    }
    ensureChannel(context)
    val triggerAt = System.currentTimeMillis() + THREE_DAYS_MS
    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
  }

  fun scheduleInkwellRefill(context: Context, retryAfterMinutes: Int, bookTitle: String? = null) {
    if (retryAfterMinutes <= 0) return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    ensureChannel(context)
    val delayMs = retryAfterMinutes.coerceIn(1, 24 * 60) * 60_000L
    val triggerAt = System.currentTimeMillis() + delayMs
    alarmManager.set(AlarmManager.RTC_WAKEUP, triggerAt, refillPendingIntent(context, bookTitle))
  }

  fun showReminderNotification(context: Context, bookTitle: String? = null) {
    val title = "Your story is waiting"
    val body = if (!bookTitle.isNullOrBlank()) {
      "Pick up where you left off in $bookTitle."
    } else {
      "Pick up where you left off in Echoes of Choice."
    }
    postNotification(context, NOTIFICATION_ID, REQUEST_CODE, title, body)
  }

  fun showInkwellRefillNotification(context: Context, bookTitle: String? = null) {
    val title = "Your Inkwell is ready again"
    val body = if (!bookTitle.isNullOrBlank()) {
      "Fresh ink is waiting to continue $bookTitle."
    } else {
      "Fresh ink is waiting in Echoes of Choice."
    }
    postNotification(context, REFILL_NOTIFICATION_ID, REFILL_REQUEST_CODE, title, body)
  }

  private fun postNotification(
    context: Context,
    notificationId: Int,
    requestCode: Int,
    title: String,
    body: String,
  ) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }
    ensureChannel(context)
    val launchIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val contentIntent = PendingIntent.getActivity(
      context,
      requestCode,
      launchIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_echoes)
      .setContentTitle(title)
      .setContentText(body)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(contentIntent)
      .build()
    NotificationManagerCompat.from(context).notify(notificationId, notification)
  }

  private fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Reading Reminders",
          NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
          description = "Gentle reminders when you step away from a story for a few days."
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  private fun reminderPendingIntent(context: Context, bookTitle: String?): PendingIntent {
    val intent = Intent(context, ReadingReminderReceiver::class.java).apply {
      action = ACTION_REMINDER
      if (!bookTitle.isNullOrBlank()) putExtra(EXTRA_BOOK_TITLE, bookTitle)
    }
    return PendingIntent.getBroadcast(
      context,
      REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun refillPendingIntent(context: Context, bookTitle: String?): PendingIntent {
    val intent = Intent(context, ReadingReminderReceiver::class.java).apply {
      action = ACTION_INKWELL_REFILL
      if (!bookTitle.isNullOrBlank()) putExtra(EXTRA_BOOK_TITLE, bookTitle)
    }
    return PendingIntent.getBroadcast(
      context,
      REFILL_REQUEST_CODE,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }
}

class ReadingReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val prefs = context.getSharedPreferences("echoes_prefs", Context.MODE_PRIVATE)
    if (!prefs.getBoolean("reading_reminders", false)) return
    val bookTitle = intent?.getStringExtra("extra_book_title")
      ?.takeIf { it.isNotBlank() }
      ?: prefs.getString("last_book_title", null)
    if (intent?.action == "com.echoesofchoice.app.ACTION_INKWELL_REFILL") {
      ReadingReminderScheduler.showInkwellRefillNotification(context, bookTitle)
    } else {
      ReadingReminderScheduler.showReminderNotification(context, bookTitle)
      ReadingReminderScheduler.sync(context, enabled = true, bookTitle = bookTitle)
    }
  }
}
