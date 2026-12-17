package com.example.adhan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.PrefsStorage
import com.example.data.model.PrayerType

class AdhanAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val settings = PrefsStorage(context).loadSettings()
    val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY)
    val prayerType = PrayerType.entries.firstOrNull { it.key == prayerKey }
    val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, -1L)

    when (intent.action) {
      ACTION_PRE_ADHAN -> {
        if (prayerType == null || !settings.adhanNotificationsEnabled) return
        showPreAdhanNotification(context, prayerType, triggerAt)
      }
      ACTION_CANCEL_UPCOMING -> {
        if (prayerKey != null && triggerAt > 0) {
          context.getSharedPreferences(SKIP_PREFS, Context.MODE_PRIVATE).edit()
            .putLong(skipKey(prayerKey, triggerAt), triggerAt).apply()
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(PRE_NOTIF_ID)
      }
      else -> { // ACTION_ADHAN or legacy
        // consume skip marker
        val skip = if (prayerKey != null && triggerAt > 0) {
          val p = context.getSharedPreferences(SKIP_PREFS, Context.MODE_PRIVATE)
          val k = skipKey(prayerKey, triggerAt)
          val skipped = p.contains(k)
          if (skipped) p.edit().remove(k).apply()
          skipped
        } else false

        if (!skip && settings.adhanNotificationsEnabled && prayerType != null) {
          if (settings.adhanEnabled[prayerType] == true) {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val systemSilentOrVibrate = audioManager != null && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL
            if (settings.followSystemSoundProfile && systemSilentOrVibrate) {
              showSilentPrayerNotification(context, prayerType, "وضع الصوت صامت أو اهتزاز — اضغط للدخول إلى التطبيق")
            } else {
              val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
                action = AdhanPlaybackService.ACTION_PLAY
                putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerType.labelAr)
                putExtra(AdhanPlaybackService.EXTRA_IS_TEST, false)
                putExtra(AdhanPlaybackService.EXTRA_IS_FAJR, prayerType == PrayerType.FAJR)
              }
              ContextCompat.startForegroundService(context, serviceIntent)
            }
          } else if (settings.silentReminderWhenAdhanOff) {
            showSilentPrayerNotification(context, prayerType)
          }
        }
        // clear pre notification and schedule next
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(PRE_NOTIF_ID)
        AdhanAlarmScheduler.scheduleNextAdhan(context)
      }
    }
  }

  private fun showPreAdhanNotification(context: Context, prayerType: PrayerType, triggerAt: Long) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      if (nm.getNotificationChannel(PRE_CHANNEL_ID) == null) {
        nm.createNotificationChannel(NotificationChannel(PRE_CHANNEL_ID, "تنبيه قبل الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
          description = "إشعار قبل وقت الأذان لتستطيع إلغاءه"
        })
      }
    }
    val cancelIntent = Intent(context, AdhanAlarmReceiver::class.java).apply {
      action = ACTION_CANCEL_UPCOMING
      putExtra(EXTRA_PRAYER_KEY, prayerType.key)
      putExtra(EXTRA_TRIGGER_AT, triggerAt)
    }
    val cancelPending = PendingIntent.getBroadcast(context, 1910, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val mins = PrefsStorage(context).loadSettings().preAdhanMinutes
    val notif = NotificationCompat.Builder(context, PRE_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_adhan_on)
      .setContentTitle("يقترب وقت أذان ${prayerType.labelAr}")
      .setContentText("سيؤذن بعد $mins دقائق. يمكنك إلغاء أذان هذه الصلاة.")
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setAutoCancel(true)
      .addAction(0, "إلغاء أذان هذه الصلاة", cancelPending)
      .build()
    nm.notify(PRE_NOTIF_ID, notif)
  }

  private fun showSilentPrayerNotification(
    context: Context,
    prayerType: PrayerType,
    reasonText: String = "صوت الأذان مغلق لهذه الصلاة — اضغط للدخول إلى التطبيق",
  ) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(SILENT_CHANNEL_ID) == null) {
      nm.createNotificationChannel(
        NotificationChannel(SILENT_CHANNEL_ID, "تنبيه وقت الصلاة (صامت)", NotificationManager.IMPORTANCE_HIGH).apply {
          description = "إشعار واهتزاز عند دخول وقت الصلاة إذا كان صوت الأذان مغلقا"
          setSound(null, null)
          enableVibration(true)
        }
      )
    }
    val openIntent = Intent(context, com.example.MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(context, 21, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val notif = NotificationCompat.Builder(context, SILENT_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_adhan_on)
      .setContentTitle("حان الآن وقت صلاة ${prayerType.labelAr}")
      .setContentText(reasonText)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_REMINDER)
      .setVibrate(longArrayOf(0, 500))
      .setAutoCancel(true)
      .setContentIntent(openPending)
      .build()
    runCatching { nm.notify(SILENT_NOTIF_ID, notif) }
  }

  companion object {
    const val ACTION_ADHAN = "com.example.adhan.ACTION_ADHAN"
    const val ACTION_PRE_ADHAN = "com.example.adhan.ACTION_PRE_ADHAN"
    const val ACTION_CANCEL_UPCOMING = "com.example.adhan.ACTION_CANCEL_UPCOMING"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_TRIGGER_AT = "extra_trigger_at"
    private const val SKIP_PREFS = "adhan_skip"
    private const val PRE_CHANNEL_ID = "adhan_pre_alert"
    private const val PRE_NOTIF_ID = 4817
    private const val SILENT_CHANNEL_ID = "adhan_silent_prayer_time"
    private const val SILENT_NOTIF_ID = 4820
    private fun skipKey(prayerKey: String, triggerAt: Long) = "skip_${prayerKey}_$triggerAt"
  }
}
