package com.example.data

import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerType

/** Builds a shareable CSV of prayer times for a month. */
object PrayerScheduleExporter {
  fun buildCsv(schedules: List<PrayerSchedule>): String {
    val sb = StringBuilder("التاريخ,الفجر,الشروق,الظهر,العصر,المغرب,العشاء\n")
    schedules.forEach { schedule ->
      val byType = schedule.entries.associateBy { it.type }
      sb.append(schedule.dateKey)
      PrayerType.entries.forEach { type ->
        sb.append(',').append(byType[type]?.formattedTime ?: "")
      }
      sb.append('\n')
    }
    return sb.toString()
  }
}
