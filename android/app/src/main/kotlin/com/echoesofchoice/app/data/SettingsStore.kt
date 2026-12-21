package com.echoesofchoice.app.data

import android.content.Context
import android.content.SharedPreferences
import com.echoesofchoice.app.domain.StoryIntensity
import com.echoesofchoice.app.notifications.ReadingReminderScheduler
import com.echoesofchoice.app.ui.AppSettings
import com.echoesofchoice.app.ui.NumberVisibility
import com.echoesofchoice.app.ui.theme.ReadingTheme

class SettingsStore(private val context: Context) {
  val prefs: SharedPreferences = context.getSharedPreferences("echoes_prefs", Context.MODE_PRIVATE)

  fun loadSettings(): AppSettings {
    val theme = runCatching { ReadingTheme.valueOf(prefs.getString("theme", ReadingTheme.MIDNIGHT.name)!!) }
      .getOrDefault(ReadingTheme.MIDNIGHT)
    val proseSize = prefs.getFloat("prose_size_sp", 17f)
    val streamLive = prefs.getBoolean("stream_live", true)
    val intensity = runCatching { StoryIntensity.valueOf(prefs.getString("intensity", StoryIntensity.STANDARD.name)!!) }
      .getOrDefault(StoryIntensity.STANDARD)
    val numVis = runCatching { NumberVisibility.valueOf(prefs.getString("number_visibility", NumberVisibility.STORY_DEFAULT.name)!!) }
      .getOrDefault(NumberVisibility.STORY_DEFAULT)
    val haptics = prefs.getBoolean("haptics", true)
    val reminders = prefs.getBoolean("reading_reminders", false)
    val pagedReader = prefs.getBoolean("book_reader_paged", false)
    ReadingReminderScheduler.sync(context, reminders)
    return AppSettings(theme, proseSize, streamLive, intensity, numVis, haptics, reminders, pagedReader)
  }

  fun saveSettings(updated: AppSettings) {
    prefs.edit()
      .putString("theme", updated.theme.name)
      .putFloat("prose_size_sp", updated.proseSizeSp)
      .putBoolean("stream_live", updated.streamLive)
      .putString("intensity", updated.intensity.name)
      .putString("number_visibility", updated.numberVisibility.name)
      .putBoolean("haptics", updated.hapticsEnabled)
      .putBoolean("reading_reminders", updated.readingRemindersEnabled)
      .putBoolean("book_reader_paged", updated.bookReaderPagedMode)
      .apply()
    ReadingReminderScheduler.sync(context, updated.readingRemindersEnabled)
  }

  fun getLastPlayerName(): String = prefs.getString("last_player_name", "") ?: ""

  fun getLastPronouns(): String = prefs.getString("last_pronouns", "") ?: ""

  fun saveIdentity(name: String, pronouns: String? = null) {
    val trimmed = name.trim()
    val editor = prefs.edit()
    if (trimmed.isNotBlank()) {
      editor.putString("last_player_name", trimmed)
    }
    if (!pronouns.isNullOrBlank()) {
      editor.putString("last_pronouns", pronouns)
    }
    editor.apply()
  }

  fun isOrimGuideDone(): Boolean = prefs.getBoolean("orim_guide_done", false)

  fun markOrimGuideDone() {
    prefs.edit().putBoolean("orim_guide_done", true).apply()
  }

  fun getLastUpdateCheckMs(): Long = prefs.getLong("last_update_check_ms", 0L)

  fun setLastUpdateCheckMs(ms: Long) {
    prefs.edit().putLong("last_update_check_ms", ms).apply()
  }

  // Device-scoped update/beta preferences (intentionally preserved across sign-out)
  fun isBetaChannelEnabled(): Boolean = prefs.getBoolean("beta_channel_enabled", false)

  fun setBetaChannelEnabled(enabled: Boolean) {
    prefs.edit().putBoolean("beta_channel_enabled", enabled).apply()
  }

  fun getLastNotifiedVersionCode(): Int = prefs.getInt("last_notified_version_code", 0)

  fun setLastNotifiedVersionCode(code: Int) {
    prefs.edit().putInt("last_notified_version_code", code).apply()
  }

  fun getDismissedUpdateVersionCode(): Int = prefs.getInt("dismissed_update_version_code", 0)

  fun setDismissedUpdateVersionCode(code: Int) {
    prefs.edit().putInt("dismissed_update_version_code", code).apply()
  }

  fun getLastBookTitle(): String = prefs.getString("last_book_title", "") ?: ""

  fun setLastBookTitle(title: String) {
    val trimmed = title.trim()
    if (trimmed.isNotBlank()) {
      prefs.edit().putString("last_book_title", trimmed).apply()
    }
  }

  fun getAgeTier(): String = prefs.getString("age_tier", "") ?: ""

  fun getPreferredGenres(): List<String> {
    val raw = prefs.getString("preferred_genres", "") ?: ""
    return raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
  }

  fun isOnboardingCompleted(): Boolean = prefs.getBoolean("onboarding_completed", false)

  fun saveReaderPreferences(
    ageTier: String,
    preferredGenres: List<String>,
    defaultPlayerName: String,
    defaultPronouns: String,
    onboardingCompleted: Boolean,
  ) {
    val editor = prefs.edit()
      .putString("age_tier", ageTier.trim().uppercase())
      .putString("preferred_genres", preferredGenres.joinToString(",") { it.trim() })
      .putBoolean("onboarding_completed", onboardingCompleted)
    if (defaultPlayerName.trim().isNotBlank()) {
      editor.putString("last_player_name", defaultPlayerName.trim())
    }
    if (defaultPronouns.trim().isNotBlank()) {
      editor.putString("last_pronouns", defaultPronouns.trim())
    }
    editor.apply()
  }

  fun getDismissedGlobalNotice(): String = prefs.getString("dismissed_global_notice", "") ?: ""

  fun setDismissedGlobalNotice(message: String) {
    prefs.edit().putString("dismissed_global_notice", message.trim()).apply()
  }

  fun getLastUserId(): String = prefs.getString("last_user_id", "") ?: ""

  fun setLastUserId(userId: String) {
    prefs.edit().putString("last_user_id", userId).apply()
  }

  fun getInkwellBadge(userId: String): String {
    if (userId.isBlank()) return ""
    val savedUid = prefs.getString("inkwell_badge_uid", "") ?: ""
    if (savedUid != userId) return ""
    return prefs.getString("inkwell_badge_label", "") ?: ""
  }

  fun saveInkwellBadge(userId: String, badgeLabel: String) {
    if (userId.isBlank()) return
    prefs.edit()
      .putString("inkwell_badge_uid", userId)
      .putString("inkwell_badge_label", badgeLabel.trim())
      .apply()
  }

  fun clearUserScopedData() {
    prefs.edit()
      .remove("last_player_name")
      .remove("last_pronouns")
      .remove("last_book_title")
      .remove("last_user_id")
      .remove("age_tier")
      .remove("preferred_genres")
      .remove("onboarding_completed")
      .remove("inkwell_badge_uid")
      .remove("inkwell_badge_label")
      .apply()
  }
}
