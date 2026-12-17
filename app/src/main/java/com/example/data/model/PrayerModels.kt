package com.example.data.model

import androidx.compose.runtime.Immutable

enum class PrayerType(
  val key: String,
  val labelAr: String,
  val isAdhanPrayer: Boolean,
) {
  FAJR("fajr", "الفجر", true),
  SUNRISE("sunrise", "الشروق", false),
  DHUHR("dhuhr", "الظهر", true),
  ASR("asr", "العصر", true),
  MAGHRIB("maghrib", "المغرب", true),
  ISHA("isha", "العشاء", true),
}

enum class DataSourceMode(val labelAr: String, val subtitleAr: String) {
  OFFLINE_DB(
    "قاعدة بيانات الجزائر (دون إنترنت)",
    "جداول الولايات الـ 69 المعايرة مع وزارة الشؤون الدينية"
  ),
  ONLINE_API(
    "التحديث عبر الإنترنت + حفظ محلي",
    "جلب مواقيت الوزارة وحفظ الشهر كاملاً للعمل دون اتصال"
  ),
  ASTRONOMICAL(
    "الحساب الفلكي المحلي (الوزارة)",
    "حساب فلكي دقيق بزوايا الوزارة (الفجر 18°، العشاء 17°)"
  ),
  OCR_IMPORTED(
    "جدول ممسوح من صورة",
    "المواقيت المستخرجة عبر الكاميرا أو المعرض"
  ),
}

enum class ThemeStyle(val labelAr: String) {
  EMERALD_GOLD("التصميم الإسلامي (الزمرد والذهب)"),
  MINIMAL("التصميم البسيط الخفيف"),
}

enum class DarkModeOption(val labelAr: String) {
  SYSTEM("تلقائي حسب النظام"),
  LIGHT("الوضع النهاري"),
  DARK("الوضع الليلي"),
}

enum class AudioMode(val labelAr: String) {
  BUILT_IN("الأذان الجزائري المدمج (رابح بن دراح)"),
  MUEZZIN_LIBRARY("مكتبة أصوات المؤذنين (تحميل محلي)"),
  CUSTOM_URI("ملف صوتي من الجهاز"),
}

@Immutable
data class MuezzinVoice(
  val id: String,
  val nameAr: String,
  val regionAr: String,
  val durationText: String,
  val mp3Url: String,
)

@Immutable
data class Wilaya(
  val code: String,
  val nameAr: String,
  val nameFr: String,
  val lat: Double,
  val lon: Double,
  val fajrTweak: Int = 0,
  val dhuhrTweak: Int = 2,
  val asrTweak: Int = 0,
  val maghribTweak: Int = 3,
  val ishaTweak: Int = 0,
)

@Immutable
data class PrayerEntry(
  val type: PrayerType,
  val baseMinutes: Int, // Minutes since 00:00
  val adjustedMinutes: Int, // After global + per-prayer offsets
  val perPrayerOffset: Int,
  val adhanEnabled: Boolean,
) {
  val formattedTime: String
    get() = formatMinutes(adjustedMinutes)

  val formattedBaseTime: String
    get() = formatMinutes(baseMinutes)

  companion object {
    fun formatMinutes(totalMinutes: Int): String {
      val normalized = ((totalMinutes % 1440) + 1440) % 1440
      val h = normalized / 60
      val m = normalized % 60
      return "%02d:%02d".format(java.util.Locale.US, h, m)
    }
  }
}

@Immutable
data class PrayerSchedule(
  val dateKey: String,
  val wilaya: Wilaya,
  val sourceUsed: DataSourceMode,
  val gregorianDateAr: String,
  val hijriDateAr: String,
  val entries: List<PrayerEntry>,
  val isCachedFallback: Boolean = false,
)

@Immutable
data class AppSettings(
  val wilayaCode: String = "16",
  val dataSource: DataSourceMode = DataSourceMode.OFFLINE_DB,
  val globalOffsetMinutes: Int = 0,
  val perPrayerOffsets: Map<PrayerType, Int> = PrayerType.entries.associateWith { 0 },
  val adhanEnabled: Map<PrayerType, Boolean> = PrayerType.entries.associateWith { it.isAdhanPrayer },
  val audioMode: AudioMode = AudioMode.BUILT_IN,
  val selectedMuezzinId: String? = null,
  val customAudioUri: String? = null,
  val customAudioLabel: String? = null,
  val fajrCustomAudioUri: String? = null,
  val fajrCustomAudioLabel: String? = null,
  val themeStyle: ThemeStyle = ThemeStyle.EMERALD_GOLD,
  val darkMode: DarkModeOption = DarkModeOption.SYSTEM,
  val adhanNotificationsEnabled: Boolean = true,
  val adhanVolumePercent: Int = 100,
  val gentleAdhanRamp: Boolean = true,
  val preAdhanMinutes: Int = 5,
  val stopAdhanByGesture: Boolean = true,
  val silentReminderWhenAdhanOff: Boolean = true,
  val followSystemSoundProfile: Boolean = true,
  val specialDaysRemindersEnabled: Boolean = false,
  val elderlyMode: Boolean = false,
  val lastOnlineSyncText: String? = null,
)

@Immutable
data class OcrTableRow(
  val dayNumber: Int?,
  val label: String,
  val timesMinutes: Map<PrayerType, Int>,
  val isEstimated: Boolean = false,
)

@Immutable
data class OcrParsedTable(
  val rawText: String,
  val rows: List<OcrTableRow>,
  val selectedRowIndex: Int,
  val detectedTimes: Map<PrayerType, String>,
  val confidenceNote: String,
)

@Immutable
data class SystemHealthStatus(
  val notificationsGranted: Boolean,
  val exactAlarmGranted: Boolean,
  val ignoringBatteryOptimizations: Boolean,
)
