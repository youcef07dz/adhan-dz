package com.example.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.data.PrefsStorage
import com.example.data.model.PrayerType

class AdhanAlarmReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val prayerKey = intent.getStringExtra(EXTRA_PRAYER_KEY)
    val prayerType = PrayerType.entries.firstOrNull { it.key == prayerKey }
    val settings = PrefsStorage(context).loadSettings()

    if (settings.adhanNotificationsEnabled &&
      prayerType != null &&
      (settings.adhanEnabled[prayerType] == true)
    ) {
      val serviceIntent = Intent(context, AdhanPlaybackService::class.java).apply {
        action = AdhanPlaybackService.ACTION_PLAY
        putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, prayerType.labelAr)
        putExtra(AdhanPlaybackService.EXTRA_IS_TEST, false)
        putExtra(AdhanPlaybackService.EXTRA_IS_FAJR, prayerType == PrayerType.FAJR)
      }
      ContextCompat.startForegroundService(context, serviceIntent)
    }

    // Always schedule the next prayer alarm cleanly
    AdhanAlarmScheduler.scheduleNextAdhan(context)
  }

  companion object {
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
  }
}
