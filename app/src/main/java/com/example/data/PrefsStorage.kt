package com.example.data

import android.content.Context
import com.example.data.model.AppSettings
import com.example.data.model.AudioMode
import com.example.data.model.DarkModeOption
import com.example.data.model.DataSourceMode
import com.example.data.model.PrayerType
import com.example.data.model.ThemeStyle
import org.json.JSONObject

class PrefsStorage(context: Context) {
  private val prefs = context.getSharedPreferences("adhan_algeria_prefs", Context.MODE_PRIVATE)

  fun loadSettings(): AppSettings {
    val wilaya = prefs.getString(KEY_WILAYA, "16") ?: "16"
    val source = runCatching {
      DataSourceMode.valueOf(prefs.getString(KEY_SOURCE, DataSourceMode.OFFLINE_DB.name)!!)
    }.getOrDefault(DataSourceMode.OFFLINE_DB)
    val globalOffset = prefs.getInt(KEY_GLOBAL_OFFSET, 0)

    val perPrayerOffsets = PrayerType.entries.associateWith { type ->
      prefs.getInt("${KEY_OFFSET_PREFIX}${type.key}", 0)
    }
    val adhanEnabled = PrayerType.entries.associateWith { type ->
      prefs.getBoolean("${KEY_ENABLED_PREFIX}${type.key}", type.isAdhanPrayer)
    }
    val audioMode = runCatching {
      AudioMode.valueOf(prefs.getString(KEY_AUDIO_MODE, AudioMode.BUILT_IN.name)!!)
    }.getOrDefault(AudioMode.BUILT_IN)
    val themeStyle = runCatching {
      ThemeStyle.valueOf(prefs.getString(KEY_THEME_STYLE, ThemeStyle.EMERALD_GOLD.name)!!)
    }.getOrDefault(ThemeStyle.EMERALD_GOLD)
    val darkMode = runCatching {
      DarkModeOption.valueOf(prefs.getString(KEY_DARK_MODE, DarkModeOption.SYSTEM.name)!!)
    }.getOrDefault(DarkModeOption.SYSTEM)

    return AppSettings(
      wilayaCode = wilaya,
      dataSource = source,
      globalOffsetMinutes = globalOffset,
      perPrayerOffsets = perPrayerOffsets,
      adhanEnabled = adhanEnabled,
      audioMode = audioMode,
      selectedMuezzinId = prefs.getString(KEY_MUEZZIN_ID, null),
      customAudioUri = prefs.getString(KEY_CUSTOM_AUDIO_URI, null),
      customAudioLabel = prefs.getString(KEY_CUSTOM_AUDIO_LABEL, null),
      fajrCustomAudioUri = prefs.getString(KEY_FAJR_AUDIO_URI, null),
      fajrCustomAudioLabel = prefs.getString(KEY_FAJR_AUDIO_LABEL, null),
      themeStyle = themeStyle,
      darkMode = darkMode,
      adhanNotificationsEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, true),
      adhanVolumePercent = prefs.getInt(KEY_ADHAN_VOLUME, 100).coerceIn(10, 100),
      gentleAdhanRamp = prefs.getBoolean(KEY_GENTLE_RAMP, true),
      preAdhanMinutes = prefs.getInt(KEY_PRE_ADHAN_MIN, 5).coerceIn(0, 30),
      stopAdhanByGesture = prefs.getBoolean(KEY_STOP_GESTURE, true),
      silentReminderWhenAdhanOff = prefs.getBoolean(KEY_SILENT_REMINDER, true),
      followSystemSoundProfile = prefs.getBoolean(KEY_FOLLOW_SYSTEM_SOUND, true),
      specialDaysRemindersEnabled = prefs.getBoolean(KEY_SPECIAL_DAYS, false),
      elderlyMode = prefs.getBoolean(KEY_ELDERLY_MODE, false),
      lastOnlineSyncText = prefs.getString(KEY_LAST_SYNC_TEXT, null),
    )
  }

  fun saveSettings(settings: AppSettings) {
    prefs.edit().apply {
      putString(KEY_WILAYA, settings.wilayaCode)
      putString(KEY_SOURCE, settings.dataSource.name)
      putInt(KEY_GLOBAL_OFFSET, settings.globalOffsetMinutes)
      settings.perPrayerOffsets.forEach { (type, value) ->
        putInt("${KEY_OFFSET_PREFIX}${type.key}", value)
      }
      settings.adhanEnabled.forEach { (type, enabled) ->
        putBoolean("${KEY_ENABLED_PREFIX}${type.key}", enabled)
      }
      putString(KEY_AUDIO_MODE, settings.audioMode.name)
      putString(KEY_MUEZZIN_ID, settings.selectedMuezzinId)
      putString(KEY_CUSTOM_AUDIO_URI, settings.customAudioUri)
      putString(KEY_CUSTOM_AUDIO_LABEL, settings.customAudioLabel)
      putString(KEY_FAJR_AUDIO_URI, settings.fajrCustomAudioUri)
      putString(KEY_FAJR_AUDIO_LABEL, settings.fajrCustomAudioLabel)
      putString(KEY_THEME_STYLE, settings.themeStyle.name)
      putString(KEY_DARK_MODE, settings.darkMode.name)
      putBoolean(KEY_NOTIF_ENABLED, settings.adhanNotificationsEnabled)
      putInt(KEY_ADHAN_VOLUME, settings.adhanVolumePercent.coerceIn(10, 100))
      putBoolean(KEY_GENTLE_RAMP, settings.gentleAdhanRamp)
      putInt(KEY_PRE_ADHAN_MIN, settings.preAdhanMinutes.coerceIn(0, 30))
      putBoolean(KEY_STOP_GESTURE, settings.stopAdhanByGesture)
      putBoolean(KEY_SILENT_REMINDER, settings.silentReminderWhenAdhanOff)
      putBoolean(KEY_FOLLOW_SYSTEM_SOUND, settings.followSystemSoundProfile)
      putBoolean(KEY_SPECIAL_DAYS, settings.specialDaysRemindersEnabled)
      putBoolean(KEY_ELDERLY_MODE, settings.elderlyMode)
      putString(KEY_LAST_SYNC_TEXT, settings.lastOnlineSyncText)
    }.apply()
  }

  fun saveOnlineMonthCache(wilayaCode: String, yearMonth: String, monthMap: Map<String, Map<PrayerType, Int>>) {
    val root = JSONObject()
    monthMap.forEach { (dateKey, times) ->
      val dayObj = JSONObject()
      times.forEach { (type, min) -> dayObj.put(type.key, min) }
      root.put(dateKey, dayObj)
    }
    prefs.edit()
      .putString("${KEY_ONLINE_CACHE_PREFIX}${wilayaCode}_$yearMonth", root.toString())
      .apply()
  }

  fun loadOnlineDayCache(wilayaCode: String, dateKey: String): Map<PrayerType, Int>? {
    val yearMonth = dateKey.take(7) // YYYY-MM
    val raw = prefs.getString("${KEY_ONLINE_CACHE_PREFIX}${wilayaCode}_$yearMonth", null) ?: return null
    return runCatching {
      val root = JSONObject(raw)
      if (!root.has(dateKey)) return null
      val dayObj = root.getJSONObject(dateKey)
      PrayerType.entries.associateWith { type -> dayObj.getInt(type.key) }
    }.getOrNull()
  }

  fun saveOcrImportedSchedule(times: Map<PrayerType, Int>) {
    val obj = JSONObject()
    times.forEach { (type, mins) -> obj.put(type.key, mins) }
    prefs.edit()
      .putString(KEY_OCR_SCHEDULE, obj.toString())
      .remove(KEY_OCR_MONTHLY_SCHEDULE)
      .apply()
  }

  fun saveOcrMonthlySchedule(daysMap: Map<Int, Map<PrayerType, Int>>) {
    val root = JSONObject()
    daysMap.forEach { (day, times) ->
      val obj = JSONObject()
      times.forEach { (type, mins) -> obj.put(type.key, mins) }
      root.put(day.toString(), obj)
    }
    prefs.edit().putString(KEY_OCR_MONTHLY_SCHEDULE, root.toString()).apply()
  }

  fun loadOcrImportedSchedule(dayOfMonth: Int? = null): Map<PrayerType, Int>? {
    if (dayOfMonth != null) {
      val monthlyRaw = prefs.getString(KEY_OCR_MONTHLY_SCHEDULE, null)
      if (monthlyRaw != null) {
        val fromMonth = runCatching {
          val root = JSONObject(monthlyRaw)
          if (root.has(dayOfMonth.toString())) {
            val obj = root.getJSONObject(dayOfMonth.toString())
            PrayerType.entries.associateWith { type -> obj.getInt(type.key) }
          } else null
        }.getOrNull()
        if (fromMonth != null) return fromMonth
      }
    }
    val raw = prefs.getString(KEY_OCR_SCHEDULE, null) ?: return null
    return runCatching {
      val obj = JSONObject(raw)
      PrayerType.entries.associateWith { type -> obj.getInt(type.key) }
    }.getOrNull()
  }

  fun markUpdateCheckedNow() {
    val now = System.currentTimeMillis()
    prefs.edit().putLong(KEY_LAST_UPDATE_CHECK, now).apply()
    if (prefs.getLong(KEY_FIRST_RUN_AT, 0L) == 0L) prefs.edit().putLong(KEY_FIRST_RUN_AT, now).apply()
  }

  fun shouldCheckForUpdate(now: Long = System.currentTimeMillis(), intervalMs: Long = 30L * 24 * 60 * 60 * 1000): Boolean {
    val firstRun = prefs.getLong(KEY_FIRST_RUN_AT, 0L)
    if (firstRun == 0L) { // first run: record, don't check
      prefs.edit().putLong(KEY_FIRST_RUN_AT, now).apply()
      return false
    }
    val last = prefs.getLong(KEY_LAST_UPDATE_CHECK, 0L)
    return now - (if (last == 0L) firstRun else last) >= intervalMs
  }

  private companion object {
    const val KEY_WILAYA = "wilaya_code"
    const val KEY_SOURCE = "data_source"
    const val KEY_GLOBAL_OFFSET = "global_offset"
    const val KEY_OFFSET_PREFIX = "offset_"
    const val KEY_ENABLED_PREFIX = "enabled_"
    const val KEY_AUDIO_MODE = "audio_mode"
    const val KEY_MUEZZIN_ID = "selected_muezzin_id"
    const val KEY_CUSTOM_AUDIO_URI = "custom_audio_uri"
    const val KEY_CUSTOM_AUDIO_LABEL = "custom_audio_label"
    const val KEY_FAJR_AUDIO_URI = "fajr_audio_uri"
    const val KEY_FAJR_AUDIO_LABEL = "fajr_audio_label"
    const val KEY_THEME_STYLE = "theme_style"
    const val KEY_DARK_MODE = "dark_mode"
    const val KEY_NOTIF_ENABLED = "notif_enabled"
    const val KEY_LAST_SYNC_TEXT = "last_sync_text"
    const val KEY_ONLINE_CACHE_PREFIX = "online_cache_"
    const val KEY_OCR_SCHEDULE = "ocr_imported_schedule"
    const val KEY_OCR_MONTHLY_SCHEDULE = "ocr_monthly_schedule"
    const val KEY_ADHAN_VOLUME = "adhan_volume_percent"
    const val KEY_GENTLE_RAMP = "gentle_adhan_ramp"
    const val KEY_PRE_ADHAN_MIN = "pre_adhan_minutes"
    const val KEY_STOP_GESTURE = "stop_adhan_by_gesture"
    const val KEY_SILENT_REMINDER = "silent_reminder_when_adhan_off"
    const val KEY_FOLLOW_SYSTEM_SOUND = "follow_system_sound_profile"
    const val KEY_SPECIAL_DAYS = "special_days_reminders_enabled"
    const val KEY_ELDERLY_MODE = "elderly_mode"
    const val KEY_LAST_UPDATE_CHECK = "last_update_check"
    const val KEY_FIRST_RUN_AT = "first_run_at"
  }
}
