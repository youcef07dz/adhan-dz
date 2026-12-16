package com.example.data

import com.example.data.model.AppSettings
import com.example.data.model.DataSourceMode
import com.example.data.model.PrayerEntry
import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerType
import java.util.Calendar
import java.util.Locale

class PrayerRepository(private val storage: PrefsStorage) {

  fun loadSettings(): AppSettings = storage.loadSettings()

  fun saveSettings(settings: AppSettings) = storage.saveSettings(settings)

  fun getScheduleForDate(cal: Calendar, settings: AppSettings): PrayerSchedule {
    val wilaya = WilayaCatalog.findByCode(settings.wilayaCode)
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val dateKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    var resolvedSource = settings.dataSource
    var isCachedFallback = false

    // Source state machine (mode + cached availability): OFFLINE_DB / ASTRONOMICAL / ONLINE_API(cached|fallback) / OCR_IMPORTED(found|fallback)
    val baseTimes: Map<PrayerType, Int> = when (settings.dataSource) {
      DataSourceMode.OFFLINE_DB -> {
        AlgeriaPrayerEngine.calculateBaseMinutes(wilaya, year, month, day, applyMinistryCalibration = true)
      }
      DataSourceMode.ASTRONOMICAL -> {
        AlgeriaPrayerEngine.calculateBaseMinutes(wilaya, year, month, day, applyMinistryCalibration = false)
      }
      DataSourceMode.ONLINE_API -> {
        val cached = storage.loadOnlineDayCache(wilaya.code, dateKey)
        if (cached != null) {
          cached
        } else {
          isCachedFallback = true
          resolvedSource = DataSourceMode.OFFLINE_DB
          AlgeriaPrayerEngine.calculateBaseMinutes(wilaya, year, month, day, applyMinistryCalibration = true)
        }
      }
      DataSourceMode.OCR_IMPORTED -> {
        val imported = storage.loadOcrImportedSchedule(day)
        if (imported != null) {
          imported
        } else {
          isCachedFallback = true
          resolvedSource = DataSourceMode.OFFLINE_DB
          AlgeriaPrayerEngine.calculateBaseMinutes(wilaya, year, month, day, applyMinistryCalibration = true)
        }
      }
    }

    val entries = PrayerType.entries.map { type ->
      val base = baseTimes[type] ?: 0
      val prayerOffset = settings.perPrayerOffsets[type] ?: 0
      val totalAdjusted = base + settings.globalOffsetMinutes + prayerOffset
      PrayerEntry(
        type = type,
        baseMinutes = base,
        adjustedMinutes = totalAdjusted,
        perPrayerOffset = prayerOffset,
        adhanEnabled = settings.adhanEnabled[type] ?: type.isAdhanPrayer,
      )
    }

    return PrayerSchedule(
      dateKey = dateKey,
      wilaya = wilaya,
      sourceUsed = resolvedSource,
      gregorianDateAr = AlgeriaPrayerEngine.formatGregorianArabic(cal),
      hijriDateAr = AlgeriaPrayerEngine.formatHijriArabic(year, month, day),
      entries = entries,
      isCachedFallback = isCachedFallback,
    )
  }

  suspend fun syncCurrentMonthOnline(settings: AppSettings): Result<AppSettings> {
    val wilaya = WilayaCatalog.findByCode(settings.wilayaCode)
    val cal = AlgeriaPrayerEngine.algeriaCalendarToday()
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val yearMonth = String.format(Locale.US, "%04d-%02d", year, month)

    return PrayerOnlineClient.fetchMonthSchedule(wilaya, year, month).map { monthMap ->
      storage.saveOnlineMonthCache(wilaya.code, yearMonth, monthMap)
      val updated = settings.copy(
        dataSource = DataSourceMode.ONLINE_API,
        lastOnlineSyncText = String.format(Locale.US, "%02d/%02d/%04d", cal.get(Calendar.DAY_OF_MONTH), month, year)
      )
      storage.saveSettings(updated)
      updated
    }
  }

  fun saveOcrSchedule(times: Map<PrayerType, Int>, currentSettings: AppSettings): AppSettings {
    storage.saveOcrImportedSchedule(times)
    val updated = currentSettings.copy(dataSource = DataSourceMode.OCR_IMPORTED)
    storage.saveSettings(updated)
    return updated
  }

  fun saveOcrMonthlySchedule(
    daysMap: Map<Int, Map<PrayerType, Int>>,
    fallbackSingleDay: Map<PrayerType, Int>,
    currentSettings: AppSettings,
  ): AppSettings {
    storage.saveOcrImportedSchedule(fallbackSingleDay)
    storage.saveOcrMonthlySchedule(daysMap)
    val updated = currentSettings.copy(dataSource = DataSourceMode.OCR_IMPORTED)
    storage.saveSettings(updated)
    return updated
  }

  fun hasOcrSchedule(): Boolean = storage.loadOcrImportedSchedule(null) != null
}
