package com.example.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action == Intent.ACTION_BOOT_COMPLETED ||
      action == Intent.ACTION_TIME_CHANGED ||
      action == Intent.ACTION_TIMEZONE_CHANGED ||
      action == Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      AdhanAlarmScheduler.scheduleNextAdhan(context)
      AdhkarReminderScheduler.schedule(context)
      SpecialDaysReminderScheduler.schedule(context)
    }
  }
}
