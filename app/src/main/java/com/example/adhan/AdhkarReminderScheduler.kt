package com.example.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.AdhkarStore
import com.example.data.AlgeriaPrayerEngine
import com.example.data.PrayerRepository
import com.example.data.PrefsStorage
import com.example.data.model.AppSettings
import com.example.data.model.PrayerType
import java.util.Calendar

/** Schedules opt-in morning (after Fajr) and evening (after Asr) adhkar reminders. */
object AdhkarReminderScheduler {
  const val EXTRA_PERIOD = "extra_adhkar_period"
  const val PERIOD_MORNING = "morning"
  const val PERIOD_EVENING = "evening"
  private const val RC_MORNING = 1911
  private const val RC_EVENING = 1912
  private const val OFFSET_MINUTES = 30

  fun schedule(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    cancel(context, alarmManager, RC_MORNING)
    cancel(context, alarmManager, RC_EVENING)
    if (!AdhkarStore(context).isReminderEnabled()) return
    val storage = PrefsStorage(context)
    val repo = PrayerRepository(storage)
    val settings = repo.loadSettings()
    val now = AlgeriaPrayerEngine.algeriaCalendarToday()
    scheduleOne(context, alarmManager, RC_MORNING, PERIOD_MORNING, nextOccurrence(repo, settings, now, PrayerType.FAJR))
    scheduleOne(context, alarmManager, RC_EVENING, PERIOD_EVENING, nextOccurrence(repo, settings, now, PrayerType.ASR))
  }

  private fun nextOccurrence(
    repo: PrayerRepository,
    settings: AppSettings,
    now: Calendar,
    prayer: PrayerType,
  ): Long? {
    for (dayOffset in 0..1) {
      val day = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
      val schedule = repo.getScheduleForDate(day, settings)
      val entry = schedule.entries.firstOrNull { it.type == prayer } ?: continue
      val total = ((entry.adjustedMinutes + OFFSET_MINUTES) % 1440 + 1440) % 1440
      val target = (day.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, total / 60)
        set(Calendar.MINUTE, total % 60)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
      }
      if (target.timeInMillis > now.timeInMillis + 2000L) return target.timeInMillis
    }
    return null
  }

  private fun scheduleOne(context: Context, alarmManager: AlarmManager, requestCode: Int, period: String, triggerAt: Long?) {
    if (triggerAt == null) return
    val intent = Intent(context, AdhkarReminderReceiver::class.java).apply {
      action = AdhkarReminderReceiver.ACTION_ADHKAR_REMINDER
      putExtra(EXTRA_PERIOD, period)
    }
    val pending = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    if (AdhanAlarmScheduler.canScheduleExactAlarms(context)) {
      alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    } else {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
    }
  }

  private fun cancel(context: Context, alarmManager: AlarmManager, requestCode: Int) {
    val intent = Intent(context, AdhkarReminderReceiver::class.java).apply {
      action = AdhkarReminderReceiver.ACTION_ADHKAR_REMINDER
    }
    val existing = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
    if (existing != null) { alarmManager.cancel(existing); existing.cancel() }
  }
}
