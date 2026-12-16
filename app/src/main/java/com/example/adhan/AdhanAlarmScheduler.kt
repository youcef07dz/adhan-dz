package com.example.adhan

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.data.AlgeriaPrayerEngine
import com.example.data.PrayerRepository
import com.example.data.PrefsStorage
import com.example.data.model.PrayerType
import com.example.data.model.SystemHealthStatus
import java.util.Calendar

object AdhanAlarmScheduler {
  private const val REQUEST_CODE_NEXT_ADHAN = 1901
  private const val REQUEST_CODE_PRE_ADHAN = 1903

  data class Trigger(val prayer: PrayerType, val millis: Long)

  fun scheduleNextAdhan(context: Context) {
    val storage = PrefsStorage(context)
    val repo = PrayerRepository(storage)
    val settings = repo.loadSettings()
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    cancelScheduled(context, alarmManager, REQUEST_CODE_NEXT_ADHAN)
    cancelScheduled(context, alarmManager, REQUEST_CODE_PRE_ADHAN)
    if (!settings.adhanNotificationsEnabled) return

    val now = AlgeriaPrayerEngine.algeriaCalendarToday()
    val next = findNextPrayerTrigger(repo, settings, now) ?: return

    // Pre-adhan warning notification (user can cancel before adhan starts)
    val preMin = settings.preAdhanMinutes.coerceIn(0, 30)
    if (preMin > 0) {
      val preMillis = next.millis - preMin * 60_000L
      if (preMillis > now.timeInMillis + 2_000L) {
        val preIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
          action = AdhanAlarmReceiver.ACTION_PRE_ADHAN
          putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_KEY, next.prayer.key)
          putExtra(AdhanAlarmReceiver.EXTRA_TRIGGER_AT, next.millis)
        }
        val prePending = PendingIntent.getBroadcast(context, REQUEST_CODE_PRE_ADHAN, preIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        setAlarm(alarmManager, context, preMillis, prePending, false)
      }
    }

    val receiverIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
      action = AdhanAlarmReceiver.ACTION_ADHAN
      putExtra(AdhanAlarmReceiver.EXTRA_PRAYER_KEY, next.prayer.key)
      putExtra(AdhanAlarmReceiver.EXTRA_TRIGGER_AT, next.millis)
    }
    val pending = PendingIntent.getBroadcast(context, REQUEST_CODE_NEXT_ADHAN, receiverIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    setAlarm(alarmManager, context, next.millis, pending, true)
  }

  private fun setAlarm(alarmManager: AlarmManager, context: Context, triggerMillis: Long, pending: PendingIntent, showClock: Boolean) {
    val canExact = canScheduleExactAlarms(context)
    if (canExact && showClock) {
      val showIntent = PendingIntent.getActivity(context, 1902, Intent(context, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
      alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(triggerMillis, showIntent), pending)
    } else if (canExact) {
      alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
    } else {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pending)
    }
  }

  private fun findNextPrayerTrigger(repo: PrayerRepository, settings: com.example.data.model.AppSettings, now: Calendar): Trigger? {
    val nowMillis = now.timeInMillis
    for (dayOffset in 0..1) {
      val targetDay = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayOffset) }
      val schedule = repo.getScheduleForDate(targetDay, settings)
      for (entry in schedule.entries) {
        if (!entry.type.isAdhanPrayer || !entry.adhanEnabled) continue
        val cal = (targetDay.clone() as Calendar).apply {
          val normalized = ((entry.adjustedMinutes % 1440) + 1440) % 1440
          set(Calendar.HOUR_OF_DAY, normalized / 60)
          set(Calendar.MINUTE, normalized % 60)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis > nowMillis + 2000L) return Trigger(entry.type, cal.timeInMillis)
      }
    }
    return null
  }

  private fun cancelScheduled(context: Context, alarmManager: AlarmManager, requestCode: Int) {
    val intent = Intent(context, AdhanAlarmReceiver::class.java)
    val existing = PendingIntent.getBroadcast(context, requestCode, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
    if (existing != null) { alarmManager.cancel(existing); existing.cancel() }
  }

  fun canScheduleExactAlarms(context: Context): Boolean {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) alarmManager.canScheduleExactAlarms() else true
  }

  fun checkSystemHealth(context: Context): SystemHealthStatus {
    val notificationsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
      NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    return SystemHealthStatus(
      notificationsGranted = notificationsGranted,
      exactAlarmGranted = canScheduleExactAlarms(context),
      ignoringBatteryOptimizations = powerManager.isIgnoringBatteryOptimizations(context.packageName),
    )
  }

  fun openBatteryOptimizationExemption(context: Context) {
    val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    runCatching { context.startActivity(direct) }.onFailure { runCatching { context.startActivity(fallback) } }
  }

  fun openExactAlarmSettings(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      runCatching { context.startActivity(intent) }
    }
  }

  fun openNotificationSettings(context: Context) {
    val intent = Intent().apply {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
      } else {
        action = Settings.ACTION_APPLICATION_DETAILS_SETTINGS
        data = Uri.parse("package:${context.packageName}")
      }
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
  }
}
