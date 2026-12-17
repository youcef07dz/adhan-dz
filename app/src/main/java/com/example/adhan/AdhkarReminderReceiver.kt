package com.example.adhan

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AdhkarStore

class AdhkarReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != ACTION_ADHKAR_REMINDER) return
    val period = intent.getStringExtra(AdhkarReminderScheduler.EXTRA_PERIOD) ?: return
    if (AdhkarStore(context).isReminderEnabled()) {
      showNotification(context, period)
    }
    AdhkarReminderScheduler.schedule(context)
  }

  private fun showNotification(context: Context, period: String) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
      nm.createNotificationChannel(
        NotificationChannel(CHANNEL_ID, "تذكير الأذكار", NotificationManager.IMPORTANCE_DEFAULT).apply {
          description = "تذكير بأذكار الصباح والمساء"
        }
      )
    }
    val isMorning = period == AdhkarReminderScheduler.PERIOD_MORNING
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(context, 20, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val notif = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_adhan_on)
      .setContentTitle(if (isMorning) "أذكار الصباح" else "أذكار المساء")
      .setContentText(if (isMorning) "حان وقت أذكار الصباح — اقرأها الآن" else "حان وقت أذكار المساء — اقرأها الآن")
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(openPending)
      .build()
    nm.notify(if (isMorning) NOTIF_MORNING else NOTIF_EVENING, notif)
  }

  companion object {
    const val ACTION_ADHKAR_REMINDER = "com.example.adhan.ACTION_ADHKAR_REMINDER"
    private const val CHANNEL_ID = "adhkar_reminder_channel"
    private const val NOTIF_MORNING = 4818
    private const val NOTIF_EVENING = 4819
  }
}
