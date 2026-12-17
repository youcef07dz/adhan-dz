package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
  val versionName: String,
  val notes: String,
  val url: String,
  val sha256: String,
)

object UpdateChecker {
  private const val UPDATE_URL = "https://raw.githubusercontent.com/youcef07dz/adhan-dz/main/update.json"

  fun fetchIfDue(context: Context): UpdateInfo? {
    if (!PrefsStorage(context).shouldCheckForUpdate()) return null
    return checkNow(context).getOrNull()
  }

  fun checkNow(context: Context): Result<UpdateInfo?> =
    runCatching { fetch(context) }.onSuccess { PrefsStorage(context).markUpdateCheckedNow() }

  private fun fetch(context: Context): UpdateInfo? {
    val conn = (URL(UPDATE_URL).openConnection() as HttpURLConnection).apply {
      connectTimeout = 10000
      readTimeout = 10000
    }
    val body = try {
      if (conn.responseCode !in 200..299) return null
      conn.inputStream.bufferedReader().use { it.readText() }
    } finally {
      conn.disconnect()
    }
    val json = JSONObject(body)
    val latest = json.optString("versionName", "")
    val current = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "" }.getOrDefault("")
    if (latest.isBlank() || latest == current.substringBefore("-")) return null

    val abi = pickAbi()
    val flavor = if (BuildConfig.HAS_OCR) "full" else "lite"
    val apks = json.optJSONObject(flavor) ?: json.optJSONObject("apks") ?: return null
    val entry = apks.optJSONObject(abi) ?: apks.optJSONObject("universal") ?: return null
    val url = entry.optString("url", "")
    if (url.isBlank()) return null
    return UpdateInfo(latest, json.optString("notes", ""), url, entry.optString("sha256", ""))
  }

  fun pickAbi(): String {
    val abis = Build.SUPPORTED_ABIS?.toList().orEmpty()
    return when {
      abis.any { it.contains("arm64") } -> "arm64-v8a"
      abis.any { it.contains("armeabi") } -> "armeabi-v7a"
      abis.any { it.contains("x86_64") } -> "x86_64"
      abis.any { it.contains("x86") } -> "x86"
      else -> "universal"
    }
  }

  fun openDownload(context: Context, url: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
  }
}
