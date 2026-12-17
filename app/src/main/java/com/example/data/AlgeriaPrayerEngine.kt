package com.example.data

import com.example.data.model.PrayerType
import com.example.data.model.Wilaya
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Pure-Kotlin astronomical & Algerian Ministry of Religious Affairs (MARW) prayer engine.
 * - Fajr angle: 18.0°
 * - Isha angle: 17.0°
 * - Asr: Standard Maliki / Shafi'i (shadow factor = 1.0)
 * - Timezone: Africa/Algiers (UTC+1 year-round)
 */
object AlgeriaPrayerEngine {
  private const val ALGERIA_TIMEZONE_HOURS = 1.0
  private const val FAJR_ANGLE = 18.0
  private const val ISHA_ANGLE = 17.0
  private const val SUNRISE_SUNSET_ANGLE = 0.833

  private val AR_MONTHS = listOf(
    "جانفي", "فيفري", "مارس", "أفريل", "ماي", "جوان",
    "جويلية", "أوت", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
  )

  private val AR_DAYS = mapOf(
    Calendar.SUNDAY to "الأحد",
    Calendar.MONDAY to "الإثنين",
    Calendar.TUESDAY to "الثلاثاء",
    Calendar.WEDNESDAY to "الأربعاء",
    Calendar.THURSDAY to "الخميس",
    Calendar.FRIDAY to "الجمعة",
    Calendar.SATURDAY to "السبت"
  )

  private val HIJRI_MONTHS = listOf(
    "محرم", "صفر", "ربيع الأول", "ربيع الثاني",
    "جمادى الأولى", "جمادى الثانية", "رجب", "شعبان",
    "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
  )

  fun calculateBaseMinutes(
    wilaya: Wilaya,
    year: Int,
    month: Int, // 1..12
    day: Int,
    applyMinistryCalibration: Boolean,
  ): Map<PrayerType, Int> {
    val jd = julianDate(year, month, day)
    val d = jd - 2451545.0

    val g = normalizeDeg(357.529 + 0.98560028 * d)
    val q = normalizeDeg(280.459 + 0.98564736 * d)
    val l = normalizeDeg(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val ra = radToDeg(atan2(cosDeg(e) * sinDeg(l), cosDeg(l))) / 15.0
    val eqt = (q / 15.0) - normalizeHours(ra)
    val decl = radToDeg(asin(sinDeg(e) * sinDeg(l)))

    val transitHours = 12.0 + ALGERIA_TIMEZONE_HOURS - (wilaya.lon / 15.0) - eqt

    val fajrDelta = hourAngleHours(wilaya.lat, decl, -FAJR_ANGLE)
    val sunriseDelta = hourAngleHours(wilaya.lat, decl, -SUNRISE_SUNSET_ANGLE)
    val asrAltitude = radToDeg(atan(1.0 / (1.0 + tanDeg(kotlin.math.abs(wilaya.lat - decl)))))
    val asrDelta = hourAngleHours(wilaya.lat, decl, asrAltitude)
    val ishaDelta = hourAngleHours(wilaya.lat, decl, -ISHA_ANGLE)

    val fajrHours = transitHours - fajrDelta
    val sunriseHours = transitHours - sunriseDelta
    val dhuhrHours = transitHours
    val asrHours = transitHours + asrDelta
    val maghribHours = transitHours + sunriseDelta
    val ishaHours = transitHours + ishaDelta

    val fajrCal = if (applyMinistryCalibration) wilaya.fajrTweak else 0
    val dhuhrCal = if (applyMinistryCalibration) wilaya.dhuhrTweak else 1
    val asrCal = if (applyMinistryCalibration) wilaya.asrTweak else 0
    val maghribCal = if (applyMinistryCalibration) wilaya.maghribTweak else 1
    val ishaCal = if (applyMinistryCalibration) wilaya.ishaTweak else 0

    return mapOf(
      PrayerType.FAJR to hoursToMinutes(fajrHours) + fajrCal,
      PrayerType.SUNRISE to hoursToMinutes(sunriseHours) - (if (applyMinistryCalibration) 1 else 0),
      PrayerType.DHUHR to hoursToMinutes(dhuhrHours) + dhuhrCal,
      PrayerType.ASR to hoursToMinutes(asrHours) + asrCal,
      PrayerType.MAGHRIB to hoursToMinutes(maghribHours) + maghribCal,
      PrayerType.ISHA to hoursToMinutes(ishaHours) + ishaCal,
    )
  }

  fun formatGregorianArabic(cal: Calendar): String {
    val dayName = AR_DAYS[cal.get(Calendar.DAY_OF_WEEK)] ?: ""
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val month = AR_MONTHS[cal.get(Calendar.MONTH)]
    val year = cal.get(Calendar.YEAR)
    return "$dayName $day $month $year"
  }

  fun formatHijriArabic(year: Int, month: Int, day: Int): String {
    val (hDay, hMonth, hYear) = hijriParts(year, month, day)
    val monthName = HIJRI_MONTHS[hMonth - 1]
    return "$hDay $monthName $hYear هـ"
  }

  fun hijriDayOfMonth(year: Int, month: Int, day: Int): Int =
    hijriParts(year, month, day).first

  private fun hijriParts(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
    // Tabular Islamic / Kuwaiti astronomical approximation suitable offline
    val jd = floor(julianDate(year, month, day) + 0.5).toLong()
    val l = jd - 1948440L + 10632L
    val n = (l - 1L) / 10631L
    val l2 = l - 10631L * n + 354L
    val j = ((10985L - l2) / 5316L) * ((50L * l2) / 17719L) +
      (l2 / 5670L) * ((43L * l2) / 15238L)
    val l3 = l2 - ((30L - j) / 15L) * ((17719L * j) / 50L) -
      (j / 16L) * ((15238L * j) / 43L) + 29L
    val hMonth = ((24L * l3) / 709L).toInt().coerceIn(1, 12)
    val hDay = (l3 - (709L * hMonth) / 24L).toInt().coerceAtLeast(1)
    val hYear = (30L * n + j - 30L).toInt()
    return Triple(hDay, hMonth, hYear)
  }

  fun algeriaCalendarToday(): Calendar =
    Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers"))

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = y / 100
    val b = 2 - a + (a / 4)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun hourAngleHours(lat: Double, decl: Double, angleDeg: Double): Double {
    val cosH = (sinDeg(angleDeg) - sinDeg(lat) * sinDeg(decl)) / (cosDeg(lat) * cosDeg(decl))
    val clamped = cosH.coerceIn(-0.999999, 0.999999)
    return radToDeg(acos(clamped)) / 15.0
  }

  private fun hoursToMinutes(hours: Double): Int {
    val normalized = ((hours % 24.0) + 24.0) % 24.0
    return (normalized * 60.0).roundToInt() % 1440
  }

  private fun normalizeDeg(deg: Double): Double {
    var d = deg % 360.0
    if (d < 0) d += 360.0
    return d
  }

  private fun normalizeHours(h: Double): Double {
    var r = h % 24.0
    if (r < 0) r += 24.0
    return r
  }

  private fun sinDeg(deg: Double) = sin(deg * PI / 180.0)
  private fun cosDeg(deg: Double) = cos(deg * PI / 180.0)
  private fun tanDeg(deg: Double) = tan(deg * PI / 180.0)
  private fun radToDeg(rad: Double) = rad * 180.0 / PI
}
