package com.example.data

import android.content.Context
import com.example.data.model.MuezzinVoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object MuezzinCatalog {
  val all: List<MuezzinVoice> = listOf(
    MuezzinVoice(
      id = "dz_rabah",
      nameAr = "الشيخ رابح بن دراح الجزائري",
      regionAr = "الجزائر",
      durationText = "2:53",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/0bf83c80b583.mp3",
    ),
    MuezzinVoice(
      id = "dz_walid",
      nameAr = "الشيخ وليد مهساس",
      regionAr = "الجزائر",
      durationText = "3:51",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/c2f99053fed8.mp3",
    ),
    MuezzinVoice(
      id = "dz_riad",
      nameAr = "الشيخ رياض الجزائري",
      regionAr = "الجزائر",
      durationText = "3:00",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/c1e523eb696f.mp3",
    ),
    MuezzinVoice(
      id = "dz_sulaiman",
      nameAr = "الحاج سليمان مختار",
      regionAr = "الجزائر",
      durationText = "3:14",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/251cb703bcad.mp3",
    ),
    MuezzinVoice(
      id = "dz_classic",
      nameAr = "أذان الجزائر الكلاسيكي",
      regionAr = "الجزائر",
      durationText = "2:57",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/5e35645d76b2.mp3",
    ),
    MuezzinVoice(
      id = "makkah_ali_mulla",
      nameAr = "الشيخ علي بن أحمد ملا",
      regionAr = "الحرم المكي",
      durationText = "2:38",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/77873f64ead9.mp3",
    ),
    MuezzinVoice(
      id = "madinah_issam",
      nameAr = "الشيخ عصام بخاري",
      regionAr = "الحرم المدني",
      durationText = "4:41",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/7487fa449eeb.mp3",
    ),
    MuezzinVoice(
      id = "aqsa_naji",
      nameAr = "الشيخ ناجي قزاز",
      regionAr = "المسجد الأقصى",
      durationText = "3:46",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/c888cbd50d15.mp3",
    ),
    MuezzinVoice(
      id = "egypt_dahabi",
      nameAr = "الشيخ عبد الله الذهبي",
      regionAr = "مصر",
      durationText = "4:31",
      mp3Url = "https://media.assabile.com/assabile/adhan_3435370/c2f802f38c47.mp3",
    ),
  )

  fun findById(id: String?): MuezzinVoice? = all.firstOrNull { it.id == id }
}

object MuezzinAudioStore {
  private fun dir(context: Context): File = File(context.filesDir, "adhans").apply { mkdirs() }

  fun fileFor(context: Context, id: String): File = File(dir(context), "$id.mp3")

  fun downloadedIds(context: Context): Set<String> =
    dir(context).listFiles()
      ?.filter { it.isFile && it.length() > 1024L && it.name.endsWith(".mp3") }
      ?.map { it.name.removeSuffix(".mp3") }
      ?.toSet()
      ?: emptySet()

  fun delete(context: Context, id: String) {
    fileFor(context, id).delete()
  }

  suspend fun download(context: Context, voice: MuezzinVoice): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val target = fileFor(context, voice.id)
        val tmp = File(dir(context), "${voice.id}.tmp")
        val conn = (URL(voice.mp3Url).openConnection() as HttpURLConnection).apply {
          requestMethod = "GET"
          connectTimeout = 12000
          readTimeout = 20000
          setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
          if (conn.responseCode !in 200..299) {
            error("HTTP ${conn.responseCode}")
          }
          conn.inputStream.use { input ->
            tmp.outputStream().use { output ->
              input.copyTo(output)
            }
          }
          if (tmp.length() < 4096L) {
            tmp.delete()
            error("Invalid audio file")
          }
          if (target.exists()) target.delete()
          check(tmp.renameTo(target)) { "Failed saving audio file" }
          target
        } finally {
          conn.disconnect()
        }
      }
    }
}
