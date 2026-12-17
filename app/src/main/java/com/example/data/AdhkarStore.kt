package com.example.data

import android.content.Context
import com.example.data.model.TasbihState
import java.util.Calendar
import java.util.Locale

/** Offline storage for adhkar favorites and the daily tasbih counter. */
class AdhkarStore(context: Context) {
  private val prefs = context.getSharedPreferences("adhan_algeria_adhkar", Context.MODE_PRIVATE)

  fun loadFavorites(): Set<String> =
    prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()

  fun toggleFavorite(id: String): Set<String> {
    val next = loadFavorites().toMutableSet()
    if (!next.add(id)) next.remove(id)
    prefs.edit().putStringSet(KEY_FAVORITES, next).apply()
    return next
  }

  fun loadTasbih(todayKey: String = todayKey()): TasbihState {
    val storedDate = prefs.getString(KEY_TASBIH_DATE, null)
    val count = if (storedDate == todayKey) prefs.getInt(KEY_TASBIH_COUNT, 0) else 0
    val goal = prefs.getInt(KEY_TASBIH_GOAL, 100).coerceAtLeast(1)
    return TasbihState(todayCount = count, dailyGoal = goal)
  }

  fun saveTasbih(state: TasbihState, todayKey: String = todayKey()) {
    prefs.edit()
      .putString(KEY_TASBIH_DATE, todayKey)
      .putInt(KEY_TASBIH_COUNT, state.todayCount)
      .putInt(KEY_TASBIH_GOAL, state.dailyGoal.coerceAtLeast(1))
      .apply()
  }

  fun isReminderEnabled(): Boolean = prefs.getBoolean(KEY_REMINDER_ENABLED, false)

  fun setReminderEnabled(enabled: Boolean) {
    prefs.edit().putBoolean(KEY_REMINDER_ENABLED, enabled).apply()
  }

  companion object {
    fun todayKey(): String {
      val cal = AlgeriaPrayerEngine.algeriaCalendarToday()
      return String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH),
      )
    }

    private const val KEY_FAVORITES = "favorites"
    private const val KEY_TASBIH_COUNT = "tasbih_count"
    private const val KEY_TASBIH_GOAL = "tasbih_goal"
    private const val KEY_TASBIH_DATE = "tasbih_date"
    private const val KEY_REMINDER_ENABLED = "reminder_enabled"
  }
}
