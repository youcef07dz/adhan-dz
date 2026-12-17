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
import com.example.data.AlgeriaPrayerEngine
import com.example.data.PrefsStorage
import com.example.data.SpecialDaysReminder
import java.util.Calendar

class SpecialDaysReminderReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    if (intent.action != SpecialDaysReminderScheduler.ACTION) return
    val settings = PrefsStorage(context).loadSettings()
    if (settings.specialDaysRemindersEnabled) {
      val cal = AlgeriaPrayerEngine.algeriaCalendarToday()
      val hijriDay = AlgeriaPrayerEngine.hijriDayOfMonth(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
      val messages = SpecialDaysReminder.messagesFor(cal.get(Calendar.DAY_OF_WEEK), hijriDay)
      if (messages.isNotEmpty()) showNotification(context, messages)
    }
    SpecialDaysReminderScheduler.schedule(context)
  }

  private fun showNotification(context: Context, messages: List<String>) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
      nm.createNotificationChannel(
        NotificationChannel(CHANNEL_ID, "تذكيرات المناسبات والصيام", NotificationManager.IMPORTANCE_DEFAULT).apply {
          description = "تذكير الجمعة والأيام البيض وصيام الاثنين والخميس"
        }
      )
    }
    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val openPending = PendingIntent.getActivity(context, 22, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    val notif = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_adhan_on)
      .setContentTitle("تذكير اليوم")
      .setContentText(messages.first())
      .setStyle(NotificationCompat.BigTextStyle().bigText(messages.joinToString("\n")))
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setAutoCancel(true)
      .setContentIntent(openPending)
      .build()
    runCatching { nm.notify(NOTIF_ID, notif) }
  }

  companion object {
    private const val CHANNEL_ID = "special_days_channel"
    private const val NOTIF_ID = 4821
  }
}
