package com.example

import com.example.data.AlgeriaPrayerEngine
import com.example.data.WilayaCatalog
import com.example.data.model.PrayerEntry
import com.example.data.model.PrayerType
import com.example.ocr.PrayerTableOcrParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerLogicTest {

  @Test
  fun wilayaCatalog_containsAll69Wilayas() {
    assertEquals(69, WilayaCatalog.all.size)
    assertEquals("الجزائر", WilayaCatalog.findByCode("16").nameAr)
    assertEquals("بسكرة", WilayaCatalog.findByCode("07").nameAr)
    assertEquals("المنيعة", WilayaCatalog.findByCode("58").nameAr)
    assertEquals("أفلو", WilayaCatalog.findByCode("59").nameAr)
    assertEquals("الأبيض سيدي الشيخ", WilayaCatalog.findByCode("69").nameAr)
  }

  @Test
  fun astronomicalEngine_producesChronologicalTimes() {
    val biskra = WilayaCatalog.findByCode("07")
    val times = AlgeriaPrayerEngine.calculateBaseMinutes(biskra, 2026, 12, 15, true)
    assertTrue(times[PrayerType.FAJR]!! < times[PrayerType.SUNRISE]!!)
    assertTrue(times[PrayerType.SUNRISE]!! < times[PrayerType.DHUHR]!!)
    assertTrue(times[PrayerType.DHUHR]!! < times[PrayerType.ASR]!!)
    assertTrue(times[PrayerType.ASR]!! < times[PrayerType.MAGHRIB]!!)
    assertTrue(times[PrayerType.MAGHRIB]!! < times[PrayerType.ISHA]!!)
  }

  private fun ocrRow(day: Int, fajr: Int): com.example.data.model.OcrTableRow =
    com.example.data.model.OcrTableRow(
      dayNumber = day,
      label = "اليوم $day",
      timesMinutes = mapOf(
        PrayerType.FAJR to fajr,
        PrayerType.SUNRISE to fajr + 60,
        PrayerType.DHUHR to 720,
        PrayerType.ASR to 960,
        PrayerType.MAGHRIB to 1080,
        PrayerType.ISHA to 1140,
      ),
    )

  @Test
  fun ocrRepair_fixesDarkRowValueAndFillsMissingMiddleRow() {
    val rows = listOf(ocrRow(13, 360), ocrRow(14, 480), ocrRow(15, 364))
    val repaired = PrayerTableOcrParser.repairRowsWithNeighbors(rows)
    assertEquals(362, repaired[1].timesMinutes[PrayerType.FAJR])
    assertTrue(repaired[1].isEstimated)
    assertEquals(360, repaired[0].timesMinutes[PrayerType.FAJR])

    val filled = PrayerTableOcrParser.repairRowsWithNeighbors(listOf(ocrRow(13, 360), ocrRow(15, 364)))
    assertEquals(3, filled.size)
    assertEquals(14, filled[1].dayNumber)
    assertEquals(362, filled[1].timesMinutes[PrayerType.FAJR])
    assertTrue(filled[1].isEstimated)
  }

  @Test
  fun ocrRepair_keepsNormalMiddleRowUnchanged() {
    val rows = listOf(ocrRow(13, 360), ocrRow(14, 362), ocrRow(15, 364))
    val repaired = PrayerTableOcrParser.repairRowsWithNeighbors(rows)
    assertEquals(rows, repaired)
  }

  @Test
  fun ocrParser_extractsMonthlyTableRowsFromRtlBiskraSample() {
    val sampleTable = """
      18:45 17:30 15:09 12:32 07:35 06:05 11 01
      18:46 17:31 15:10 12:34 07:38 06:08 15 05
      19:01 17:46 15:25 12:45 07:46 06:17 08 29
    """.trimIndent()

    val parsed = PrayerTableOcrParser.parseRawTextFallback(sampleTable)
    assertEquals(3, parsed.rows.size)
    val row15 = parsed.rows[1]
    assertEquals(15, row15.dayNumber)
    assertEquals("06:08", PrayerEntry.formatMinutes(row15.timesMinutes[PrayerType.FAJR]!!))
    assertEquals("07:38", PrayerEntry.formatMinutes(row15.timesMinutes[PrayerType.SUNRISE]!!))
    assertEquals("12:34", PrayerEntry.formatMinutes(row15.timesMinutes[PrayerType.DHUHR]!!))
    assertEquals("15:10", PrayerEntry.formatMinutes(row15.timesMinutes[PrayerType.ASR]!!))
    assertEquals("17:31", PrayerEntry.formatMinutes(row15.timesMinutes[PrayerType.MAGHRIB]!!))
    assertEquals("18:46", PrayerEntry.formatMinutes(row15.timesMinutes[PrayerType.ISHA]!!))
  }
}
