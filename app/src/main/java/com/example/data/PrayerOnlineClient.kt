package com.example.data

import com.example.data.model.PrayerType
import com.example.data.model.Wilaya
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight zero-library HTTP client (HttpURLConnection + org.json) fetching official
 * Algerian Ministry of Religious Affairs (Method 19) monthly prayer schedules.
 */
object PrayerOnlineClient {
  suspend fun fetchMonthSchedule(
    wilaya: Wilaya,
    year: Int,
    month: Int, // 1..12
  ): Result<Map<String, Map<PrayerType, Int>>> = withContext(Dispatchers.IO) {
    runCatching {
      val endpoint =
        "https://api.aladhan.com/v1/calendar/$year/$month" +
          "?latitude=${wilaya.lat}&longitude=${wilaya.lon}&method=19"
      val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 8000
        readTimeout = 8000
        setRequestProperty("Accept", "application/json")
      }
      try {
        val code = conn.responseCode
        if (code !in 200..299) {
          error("HTTP $code")
        }
        val body = conn.inputStream.bufferedReader().use { it.readText() }
        parseCalendarResponse(body)
      } finally {
        conn.disconnect()
      }
    }
  }

  private fun parseCalendarResponse(rawJson: String): Map<String, Map<PrayerType, Int>> {
    val root = JSONObject(rawJson)
    val dataArray = root.getJSONArray("data")
    val result = mutableMapOf<String, Map<PrayerType, Int>>()

    for (i in 0 until dataArray.length()) {
      val dayObj = dataArray.getJSONObject(i)
      val timings = dayObj.getJSONObject("timings")
      val dateObj = dayObj.getJSONObject("date").getJSONObject("gregorian")
      val rawDate = dateObj.getString("date") // DD-MM-YYYY
      val parts = rawDate.split("-")
      val dateKey = if (parts.size == 3) "${parts[2]}-${parts[1]}-${parts[0]}" else rawDate

      val dayTimes = mapOf(
        PrayerType.FAJR to parseMinutes(timings.getString("Fajr")),
        PrayerType.SUNRISE to parseMinutes(timings.getString("Sunrise")),
        PrayerType.DHUHR to parseMinutes(timings.getString("Dhuhr")),
        PrayerType.ASR to parseMinutes(timings.getString("Asr")),
        PrayerType.MAGHRIB to parseMinutes(timings.getString("Maghrib")),
        PrayerType.ISHA to parseMinutes(timings.getString("Isha")),
      )
      result[dateKey] = dayTimes
    }
    return result
  }

  private fun parseMinutes(raw: String): Int {
    val hhmm = raw.trim().substringBefore(" ")
    val parts = hhmm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return (h.coerceIn(0, 23) * 60) + m.coerceIn(0, 59)
  }
}
