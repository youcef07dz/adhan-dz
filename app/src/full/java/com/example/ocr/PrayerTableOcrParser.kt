package com.example.ocr

import android.content.Context
import android.graphics.Rect
import android.net.Uri
import com.example.data.AlgeriaPrayerEngine
import com.example.data.model.OcrParsedTable
import com.example.data.model.OcrTableRow
import com.example.data.model.PrayerEntry
import com.example.data.model.PrayerType
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Offline on-device OCR parser powered by ML Kit Latin Text Recognition.
 * Designed specifically for Algerian mosque & Ministry prayer schedules:
 * - Handles both single-day cards and full 28–31 day monthly RTL/LTR tables.
 * - Clusters recognized lines horizontally into rows, extracts HH:MM times,
 *   sorts each row chronologically (Fajr -> Sunrise -> Dhuhr -> Asr -> Maghrib -> Isha),
 *   and detects day numbers to highlight today's row automatically.
 */
object PrayerTableOcrParser {

  // Prayer times move ~1-2 minutes per day in Algeria; anything further is likely OCR noise.
  private const val MAX_ROW_DEVIATION_MINUTES = 6

  private data class PositionedToken(
    val text: String,
    val box: Rect,
  )

  suspend fun scanImageUri(context: Context, uri: Uri): Result<OcrParsedTable> =
    withContext(Dispatchers.Default) {
      runCatching {
        val inputImage = InputImage.fromFilePath(context, uri)
        val visionText = recognizeText(inputImage)
        parseVisionText(visionText)
      }
    }

  private suspend fun recognizeText(image: InputImage): Text =
    suspendCancellableCoroutine { cont ->
      val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
      cont.invokeOnCancellation { runCatching { recognizer.close() } }
      runCatching { recognizer.process(image) } // catch sync ML Kit NPEs (e.g. null internal getClass)
        .onSuccess { task ->
          task.addOnSuccessListener { result ->
            runCatching { recognizer.close() }
            if (cont.isActive) {
              if (result != null) cont.resume(result) else cont.resumeWithException(IllegalStateException("OCR returned no result"))
            }
          }.addOnFailureListener { error ->
            runCatching { recognizer.close() }
            if (cont.isActive) cont.resumeWithException(error)
          }
        }
        .onFailure { e ->
          runCatching { recognizer.close() }
          if (cont.isActive) cont.resumeWithException(e)
        }
    }

  fun parseVisionText(visionText: Text): OcrParsedTable {
    val blocks = visionText.textBlocks ?: emptyList()
    val lines = blocks.flatMap { it.lines ?: emptyList() }
    val tokens = lines.mapNotNull { line ->
      val box = line.boundingBox ?: return@mapNotNull null
      PositionedToken(text = normalizeDigits(line.text.orEmpty()), box = box)
    }
    return parseTokens(tokens, visionText.text.orEmpty())
  }

  /**
   * Pure parsing helper (also testable in JVM unit tests).
   */
  fun parseRawTextFallback(rawText: String): OcrParsedTable {
    val normalized = normalizeDigits(rawText)
    val rows = mutableListOf<OcrTableRow>()
    normalized.lines().forEachIndexed { idx, line ->
      val times = extractTimesFromString(line).sorted().distinct()
      if (times.size >= 5) {
        val mapped = mapChronologicalTimes(times)
        val day = extractCandidateDay(line)
        rows += OcrTableRow(
          dayNumber = day,
          label = day?.let { "اليوم $it" } ?: "صف ${idx + 1}",
          timesMinutes = mapped
        )
      }
    }
    if (rows.isEmpty()) {
      val allTimes = extractTimesFromString(normalized).sorted().distinct()
      if (allTimes.size >= 5) {
        val mapped = mapChronologicalTimes(allTimes.take(6))
        rows += OcrTableRow(dayNumber = null, label = "جدول مستخرج", timesMinutes = mapped)
      }
    }
    return buildResult(normalized, rows)
  }

  private fun parseTokens(tokens: List<PositionedToken>, rawText: String): OcrParsedTable {
    if (tokens.isEmpty()) return parseRawTextFallback(rawText)

    val medianHeight = tokens.map { it.box.height().coerceAtLeast(10) }.sorted()
      .let { it[it.size / 2] }
    val yTolerance = (medianHeight * 0.65).toInt().coerceAtLeast(14)

    val sortedByY = tokens.sortedBy { it.box.centerY() }
    val clusteredRows = mutableListOf<MutableList<PositionedToken>>()
    for (token in sortedByY) {
      val cy = token.box.centerY()
      val targetRow = clusteredRows.lastOrNull { row ->
        val rowAvgY = row.map { it.box.centerY() }.average()
        abs(cy - rowAvgY) <= yTolerance
      }
      if (targetRow != null) {
        targetRow.add(token)
      } else {
        clusteredRows.add(mutableListOf(token))
      }
    }

    val parsedRows = mutableListOf<OcrTableRow>()
    clusteredRows.forEachIndexed { idx, rowTokens ->
      val ordered = rowTokens.sortedBy { it.box.centerX() }
      val rowText = ordered.joinToString(" ") { it.text }
      val rowTimes = extractTimesFromString(rowText).sorted().distinct()
      if (rowTimes.size in 5..7) {
        val mapped = mapChronologicalTimes(rowTimes)
        val candidateDay = extractCandidateDay(rowText)
        val label = if (candidateDay != null) {
          "اليوم ${candidateDay.toString().padStart(2, '0')}"
        } else {
          "الصف ${parsedRows.size + 1}"
        }
        parsedRows += OcrTableRow(
          dayNumber = candidateDay,
          label = label,
          timesMinutes = mapped
        )
      }
    }

    return if (parsedRows.isNotEmpty()) {
      buildResult(rawText, parsedRows)
    } else {
      parseRawTextFallback(rawText)
    }
  }

  private fun buildResult(rawText: String, rows: List<OcrParsedTableRowAlias>): OcrParsedTable {
    val repairedRows = repairRowsWithNeighbors(rows)
    val estimatedCount = repairedRows.count { it.isEstimated }
    val todayDay = AlgeriaPrayerEngine.algeriaCalendarToday().get(Calendar.DAY_OF_MONTH)
    val selectedIdx = repairedRows.indexOfFirst { it.dayNumber == todayDay }.takeIf { it >= 0 } ?: 0
    val activeMap = repairedRows.getOrNull(selectedIdx)?.timesMinutes ?: emptyMap()
    val formatted = activeMap.mapValues { (_, mins) -> PrayerEntry.formatMinutes(mins) }

    val note = when {
      repairedRows.size > 1 && estimatedCount > 0 ->
        "تم التعرف على جدول شهري (${repairedRows.size} صفاً)، وتم تقدير $estimatedCount صف/قيم من الصفوف المجاورة لتحسين قراءة الصفوف الداكنة"
      repairedRows.size > 1 -> "تم التعرف على جدول شهري (${repairedRows.size} صفاً) وتحديد مواقيت اليوم تلقائياً"
      repairedRows.size == 1 && formatted.size >= 5 -> "تم استخراج مواقيت الصلاة بنجاح، يرجى المراجعة قبل الحفظ"
      else -> "تعذر مطابقة جدول كامل؛ يمكنك إدخال أو تعديل المواقيت يدوياً أدناه"
    }

    return OcrParsedTable(
      rawText = rawText,
      rows = repairedRows,
      selectedRowIndex = selectedIdx,
      detectedTimes = formatted,
      confidenceNote = note,
    )
  }

  /**
   * Dark/shaded table rows often produce missing or noisy times. Since prayer times change
   * slowly day to day, fill a missing middle row and repair suspicious values using the
   * average of the previous and next rows.
   */
  internal fun repairRowsWithNeighbors(rows: List<OcrTableRow>): List<OcrTableRow> {
    val filled = fillSingleDayGaps(rows)
    if (filled.size < 3) return filled
    val result = filled.toMutableList()
    for (i in 1 until result.size - 1) {
      val prev = result[i - 1]
      val next = result[i + 1]
      val current = result[i]
      val prevDay = prev.dayNumber
      val currentDay = current.dayNumber
      val nextDay = next.dayNumber
      val allDaysKnown = prevDay != null && currentDay != null && nextDay != null
      val daysInOrder = allDaysKnown &&
        ((prevDay < currentDay && currentDay < nextDay) || (prevDay > currentDay && currentDay > nextDay))
      // Misread day numbers mean we cannot trust neighbor order; leave the row untouched.
      if (allDaysKnown && !daysInOrder) continue
      val dayGap = if (daysInOrder) abs(nextDay - prevDay) else 2
      val tolerance = maxOf(MAX_ROW_DEVIATION_MINUTES, dayGap)
      val repaired = current.timesMinutes.toMutableMap()
      var changed = false
      PrayerType.entries.forEach { type ->
        val before = prev.timesMinutes[type] ?: return@forEach
        val after = next.timesMinutes[type] ?: return@forEach
        val expected = if (daysInOrder) {
          before + ((after - before) * (currentDay - prevDay).toFloat() / dayGap).roundToInt()
        } else {
          (before + after) / 2
        }
        val actual = current.timesMinutes[type]
        if (actual == null || abs(actual - expected) > tolerance) {
          repaired[type] = expected
          changed = true
        }
      }
      if (changed) {
        result[i] = current.copy(
          label = "${current.label} (مقدّر من المجاورين)",
          timesMinutes = repaired,
          isEstimated = true,
        )
      }
    }
    return result
  }

  private fun fillSingleDayGaps(rows: List<OcrTableRow>): List<OcrTableRow> {
    if (rows.size < 2) return rows
    val result = mutableListOf<OcrTableRow>()
    rows.forEachIndexed { index, row ->
      result += row
      val next = rows.getOrNull(index + 1) ?: return@forEachIndexed
      val day = row.dayNumber ?: return@forEachIndexed
      val nextDay = next.dayNumber ?: return@forEachIndexed
      if (nextDay - day != 2) return@forEachIndexed
      val times = PrayerType.entries.mapNotNull { type ->
        val a = row.timesMinutes[type]
        val b = next.timesMinutes[type]
        if (a != null && b != null) type to (a + b) / 2 else null
      }.toMap()
      if (times.size >= 5) {
        val missingDay = day + 1
        result += OcrTableRow(
          dayNumber = missingDay,
          label = "اليوم ${missingDay.toString().padStart(2, '0')} (تقديري)",
          timesMinutes = times,
          isEstimated = true,
        )
      }
    }
    return result
  }

  private fun mapChronologicalTimes(sortedTimes: List<Int>): Map<PrayerType, Int> {
    val valid = sortedTimes.filter { it in 180..1380 } // 03:00 .. 23:00
    val result = mutableMapOf<PrayerType, Int>()
    if (valid.size >= 6) {
      val six = valid.take(6)
      result[PrayerType.FAJR] = six[0]
      result[PrayerType.SUNRISE] = six[1]
      result[PrayerType.DHUHR] = six[2]
      result[PrayerType.ASR] = six[3]
      result[PrayerType.MAGHRIB] = six[4]
      result[PrayerType.ISHA] = six[5]
    } else if (valid.size == 5) {
      result[PrayerType.FAJR] = valid[0]
      // Estimate sunrise if missing from 5-prayer card
      result[PrayerType.SUNRISE] = valid[0] + 85
      result[PrayerType.DHUHR] = valid[1]
      result[PrayerType.ASR] = valid[2]
      result[PrayerType.MAGHRIB] = valid[3]
      result[PrayerType.ISHA] = valid[4]
    }
    return result
  }

  private fun extractTimesFromString(input: String): List<Int> {
    // Matches 06:08, 6:08, 06.08, 06;08, or space-broken 06 : 08
    val regex = Regex("""\b([01]?\d|2[0-3])\s*[:.;]\s*([0-5]\d)\b""")
    return regex.findAll(input).mapNotNull { match ->
      val h = match.groupValues[1].toIntOrNull() ?: return@mapNotNull null
      val m = match.groupValues[2].toIntOrNull() ?: return@mapNotNull null
      val total = h * 60 + m
      if (total in 180..1380) total else null
    }.toList()
  }

  private fun extractCandidateDay(rowText: String): Int? {
    // Strip timestamps first so hours/minutes are not mistaken for day numbers
    val withoutTimes = rowText.replace(Regex("""\b([01]?\d|2[0-3])\s*[:.;]\s*([0-5]\d)\b"""), " ")
    val nums = Regex("""\b(0?[1-9]|[12]\d|3[01])\b""").findAll(withoutTimes)
      .mapNotNull { it.groupValues[1].toIntOrNull() }
      .toList()
    return nums.firstOrNull()
  }

  fun normalizeDigits(input: String): String {
    val sb = StringBuilder(input.length)
    for (ch in input) {
      when (ch) {
        in '٠'..'٩' -> sb.append(('0'.code + (ch.code - '٠'.code)).toChar())
        in '۰'..'۹' -> sb.append(('0'.code + (ch.code - '۰'.code)).toChar())
        else -> sb.append(ch)
      }
    }
    return sb.toString()
  }
}

private typealias OcrParsedTableRowAlias = OcrTableRow
