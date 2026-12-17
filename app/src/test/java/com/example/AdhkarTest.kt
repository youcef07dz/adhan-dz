package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AdhkarCatalog
import com.example.data.AdhkarStore
import com.example.data.model.AdhkarCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class AdhkarCatalogTest {
  @Test
  fun catalog_idsAreUniqueAndEveryCategoryHasItems() {
    val ids = AdhkarCatalog.all.map { it.id }
    assertEquals(ids.size, ids.toSet().size)
    assertTrue(AdhkarCatalog.all.size >= 40)
    AdhkarCategory.entries.forEach { category ->
      assertTrue("missing items for ${category.id}", AdhkarCatalog.byCategory(category).isNotEmpty())
    }
  }

  @Test
  fun catalog_everyItemHasTextAndSourceOrRulingTitle() {
    AdhkarCatalog.all.forEach { item ->
      assertTrue(item.textAr.isNotBlank())
      assertTrue(item.repeat >= 1)
      if (item.category == AdhkarCategory.RULINGS) {
        assertTrue(item.titleAr?.isNotBlank() == true)
      } else {
        assertTrue("missing source for ${item.id}", item.sourceAr.isNotBlank())
      }
    }
  }
}

class QiblaCalculatorTest {
  @Test
  fun qibla_algiersPointsEastSoutheastAndAllWilayasAreValid() {
    val algiers = com.example.data.QiblaCalculator.bearingDegrees(36.7538, 3.0588)
    assertTrue("Algiers bearing was $algiers", algiers in 104.0..107.0)
    assertTrue(com.example.data.QiblaCalculator.distanceKm(36.7538, 3.0588) in 3800.0..4300.0)
    com.example.data.WilayaCatalog.all.forEach { w ->
      val b = com.example.data.QiblaCalculator.bearingDegrees(w.lat, w.lon)
      assertTrue("bad bearing for ${w.code}: $b", b >= 0.0 && b < 360.0)
    }
  }
}

class ExportAndSpecialDaysTest {
  @Test
  fun exporter_buildsCsvHeaderAndRows() {
    val wilaya = com.example.data.WilayaCatalog.findByCode("16")
    val times = mapOf(
      com.example.data.model.PrayerType.FAJR to 360,
      com.example.data.model.PrayerType.SUNRISE to 420,
      com.example.data.model.PrayerType.DHUHR to 750,
      com.example.data.model.PrayerType.ASR to 1020,
      com.example.data.model.PrayerType.MAGHRIB to 1080,
      com.example.data.model.PrayerType.ISHA to 1140,
    )
    val schedule = com.example.data.model.PrayerSchedule(
      dateKey = "2026-12-17",
      wilaya = wilaya,
      sourceUsed = com.example.data.model.DataSourceMode.OFFLINE_DB,
      gregorianDateAr = "الخميس 17 ديسمبر 2026",
      hijriDateAr = "",
      entries = times.map { (type, min) ->
        com.example.data.model.PrayerEntry(type, min, min, 0, type.isAdhanPrayer)
      },
    )
    val csv = com.example.data.PrayerScheduleExporter.buildCsv(listOf(schedule))
    val lines = csv.trim().split("\n")
    assertEquals(2, lines.size)
    assertEquals("2026-12-17,06:00,07:00,12:30,17:00,18:00,19:00", lines[1])
  }

  @Test
  fun specialDays_fridayAndWhiteDaysAndMondayThursday() {
    assertTrue(com.example.data.SpecialDaysReminder.messagesFor(java.util.Calendar.FRIDAY, 5).any { it.contains("الجمعة") })
    assertTrue(com.example.data.SpecialDaysReminder.messagesFor(java.util.Calendar.MONDAY, 5).any { it.contains("الاثنين") })
    assertTrue(com.example.data.SpecialDaysReminder.messagesFor(java.util.Calendar.THURSDAY, 14).any { it.contains("البيض") })
    assertTrue(com.example.data.SpecialDaysReminder.messagesFor(java.util.Calendar.SATURDAY, 20).isEmpty())
    assertTrue(com.example.data.AlgeriaPrayerEngine.hijriDayOfMonth(2026, 12, 17) in 1..30)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhkarStoreTest {
  private fun newStore(context: Context): AdhkarStore {
    context.getSharedPreferences("adhan_algeria_adhkar", Context.MODE_PRIVATE).edit().clear().commit()
    return AdhkarStore(context)
  }

  @Test
  fun favorites_toggleOnAndOff() {
    val store = newStore(ApplicationProvider.getApplicationContext())
    assertTrue(store.loadFavorites().isEmpty())
    assertEquals(setOf("morning_1"), store.toggleFavorite("morning_1"))
    assertEquals(setOf("morning_1", "sleep_1"), store.toggleFavorite("sleep_1"))
    assertEquals(setOf("sleep_1"), store.toggleFavorite("morning_1"))
    assertEquals(setOf("sleep_1"), store.loadFavorites())
  }

  @Test
  fun tasbih_resetsOnNewDayAndKeepsGoal() {
    val store = newStore(ApplicationProvider.getApplicationContext())
    store.saveTasbih(com.example.data.model.TasbihState(todayCount = 42, dailyGoal = 300), todayKey = "2026-12-17")
    val sameDay = store.loadTasbih("2026-12-17")
    assertEquals(42, sameDay.todayCount)
    assertEquals(300, sameDay.dailyGoal)
    val nextDay = store.loadTasbih("2026-12-18")
    assertEquals(0, nextDay.todayCount)
    assertEquals(300, nextDay.dailyGoal)
  }

  @Test
  fun reminder_isOffByDefaultAndPersists() {
    val store = newStore(ApplicationProvider.getApplicationContext())
    assertFalse(store.isReminderEnabled())
    store.setReminderEnabled(true)
    assertTrue(store.isReminderEnabled())
  }
}
