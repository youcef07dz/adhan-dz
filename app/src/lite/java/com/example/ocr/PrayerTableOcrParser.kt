package com.example.ocr

import android.content.Context
import android.net.Uri
import com.example.data.model.OcrParsedTable

object PrayerTableOcrParser {
  suspend fun scanImageUri(context: Context, uri: Uri): Result<OcrParsedTable> =
    Result.failure(UnsupportedOperationException("OCR not available in lite build"))

  fun normalizeDigits(input: String): String = input
    .replace('?', '0').replace('?', '1').replace('?', '2').replace('?', '3').replace('?', '4')
    .replace('?', '5').replace('?', '6').replace('?', '7').replace('?', '8').replace('?', '9')
    .replace('?', '0').replace('?', '1').replace('?', '2').replace('?', '3').replace('?', '4')
    .replace('?', '5').replace('?', '6').replace('?', '7').replace('?', '8').replace('?', '9')
}
