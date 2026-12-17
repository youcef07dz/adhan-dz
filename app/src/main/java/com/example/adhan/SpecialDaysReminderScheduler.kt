package com.example.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.data.AlgeriaPrayerEngine
import com.example.data.PrefsStorage
import java.util.Calendar

/** Daily 09:00 check for Friday salawat, Monday/Thursday fasting, and white days. */
object SpecialDaysReminderScheduler {
  const val ACTION = "com.example.adhan.ACTION_SPECIAL_DAY"
  private const val REQUEST_CODE = 1913
  private const val HOUR = 9

  fun schedule(context: Context) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val cancelIntent = Intent(context, SpecialDaysReminderReceiver::class.java).apply { action = ACTION }
    val existing = PendingIntent.getBroadcast(context, REQUEST_CODE, cancelIntent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
    if (existing != null) { alarmManager.cancel(existing); existing.cancel() }
    if (!PrefsStorage(context).loadSettings().specialDaysRemindersEnabled) return

    val now = AlgeriaPrayerEngine.algeriaCalendarToday()
    val target = (now.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, HOUR)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    if (target.timeInMillis <= now.timeInMillis + 2000L) target.add(Calendar.DAY_OF_YEAR, 1)

    val pending = PendingIntent.getBroadcast(context, REQUEST_CODE, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    if (AdhanAlarmScheduler.canScheduleExactAlarms(context)) {
      alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pending)
    } else {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, target.timeInMillis, pending)
    }
  }
}
