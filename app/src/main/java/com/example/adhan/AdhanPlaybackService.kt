package com.example.adhan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.MuezzinAudioStore
import com.example.data.PrefsStorage
import com.example.data.model.AppSettings
import com.example.data.model.AudioMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs

object AdhanPlaybackState {
  private val _isPlaying = MutableStateFlow(false)
  val isPlaying: StateFlow<Boolean> = _isPlaying
  internal fun setPlaying(value: Boolean) { _isPlaying.value = value }
}

class AdhanPlaybackService : Service() {
  private var mediaPlayer: MediaPlayer? = null
  private val handler = Handler(Looper.getMainLooper())
  private var rampRunnable: Runnable? = null
  private var sensorManager: SensorManager? = null
  private var accelerometerListener: SensorEventListener? = null
  private var screenOffReceiver: BroadcastReceiver? = null
  private var volumeObserver: ContentObserver? = null
  private var flipTriggered = false

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val action = intent?.action
    if (action == ACTION_STOP) {
      stopPlaybackAndSelf()
      return START_NOT_STICKY
    }
    if (action == ACTION_SET_VOLUME) {
      val vol = (intent.getIntExtra(EXTRA_VOLUME, 100).coerceIn(10, 100) / 100f)
      rampRunnable?.let { handler.removeCallbacks(it) }; rampRunnable = null
      runCatching { mediaPlayer?.setVolume(vol, vol) }
      return START_NOT_STICKY
    }
    val prayerName = intent?.getStringExtra(EXTRA_PRAYER_NAME) ?: "الصلاة"
    val isTest = intent?.getBooleanExtra(EXTRA_IS_TEST, false) ?: false
    val isFajr = intent?.getBooleanExtra(EXTRA_IS_FAJR, false) ?: false

    ensureChannel()
    val notification = buildNotification(prayerName, isTest)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    AdhanPlaybackState.setPlaying(true)
    playAdhanAudio(isFajr = isFajr, isTest = isTest)
    return START_NOT_STICKY
  }

  private fun playAdhanAudio(isFajr: Boolean, isTest: Boolean) {
    releasePlayer()
    val settings = PrefsStorage(this).loadSettings()
    val targetVol = (settings.adhanVolumePercent.coerceIn(10, 100) / 100f)
    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_ALARM)
      .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
      .build()

    val customUriStr = settings.customAudioUri
    val fajrUriStr = settings.fajrCustomAudioUri
    val muezzinId = settings.selectedMuezzinId
    val libraryFile = if (settings.audioMode == AudioMode.MUEZZIN_LIBRARY && !muezzinId.isNullOrBlank()) {
      MuezzinAudioStore.fileFor(this, muezzinId).takeIf { it.exists() && it.length() > 1024L }
    } else null

    var player: MediaPlayer? = null
    if (isFajr && !fajrUriStr.isNullOrBlank()) {
      player = runCatching { MediaPlayer().apply { setAudioAttributes(audioAttrs); setDataSource(this@AdhanPlaybackService, Uri.parse(fajrUriStr)); prepare() } }.getOrNull()
    }
    if (player == null && !(isFajr && isTest) && libraryFile != null) {
      player = runCatching { MediaPlayer().apply { setAudioAttributes(audioAttrs); setDataSource(libraryFile.absolutePath); prepare() } }.getOrNull()
    } else if (player == null && !(isFajr && isTest) && settings.audioMode == AudioMode.CUSTOM_URI && !customUriStr.isNullOrBlank()) {
      player = runCatching { MediaPlayer().apply { setAudioAttributes(audioAttrs); setDataSource(this@AdhanPlaybackService, Uri.parse(customUriStr)); prepare() } }.getOrNull()
    }
    if (player == null) {
      val rawResId = if (isFajr) R.raw.adhan_fajr else R.raw.adhan_algeria
      player = runCatching {
        val afd = resources.openRawResourceFd(rawResId)
        MediaPlayer().apply { setAudioAttributes(audioAttrs); setDataSource(afd.fileDescriptor, afd.startOffset, afd.length); afd.close(); prepare() }
      }.getOrNull()
    }
    if (player == null) { stopPlaybackAndSelf(); return }

    mediaPlayer = player.apply {
      setOnCompletionListener { stopPlaybackAndSelf() }
      setOnErrorListener { _, _, _ -> stopPlaybackAndSelf(); true }
      val startVol = if (settings.gentleAdhanRamp) (targetVol * 0.1f).coerceAtLeast(0.02f) else targetVol
      setVolume(startVol, startVol)
      start()
      if (settings.gentleAdhanRamp && targetVol > startVol) rampVolumeTo(targetVol, startVol)
    }
    if (settings.stopAdhanByGesture) configureStopGestures()
  }

  // Stop adhan by flipping the phone face-down, pressing power (screen off), or volume keys.
  private fun configureStopGestures() {
    flipTriggered = false
    val sm = getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    if (sm != null && sensor != null) {
      var faceDownSince = 0L
      val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
          if (flipTriggered) return
          val x = event.values[0]
          val y = event.values[1]
          val z = event.values[2]
          val faceDown = z < -8.0f && abs(x) < 2.5f && abs(y) < 2.5f
          if (!faceDown) {
            faceDownSince = 0L
            return
          }
          val now = SystemClock.elapsedRealtime()
          if (faceDownSince == 0L) faceDownSince = now
          else if (now - faceDownSince >= 700L) {
            flipTriggered = true
            stopPlaybackAndSelf()
          }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
      }
      sensorManager = sm
      accelerometerListener = listener
      sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
    }

    val receiver = object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_SCREEN_OFF) stopPlaybackAndSelf()
      }
    }
    screenOffReceiver = receiver
    runCatching {
      ContextCompat.registerReceiver(this, receiver, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    val observer = object : ContentObserver(handler) {
      override fun onChange(selfChange: Boolean) {
        stopPlaybackAndSelf()
      }
    }
    volumeObserver = observer
    runCatching {
      contentResolver.registerContentObserver(Uri.parse("content://settings/system/volume_alarm"), true, observer)
    }
  }

  private fun clearStopGestures() {
    accelerometerListener?.let { sensorManager?.unregisterListener(it) }
    accelerometerListener = null
    sensorManager = null
    screenOffReceiver?.let { runCatching { unregisterReceiver(it) } }
    screenOffReceiver = null
    volumeObserver?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
    volumeObserver = null
  }

  // Gradually raise volume to target over ~30s.
  private fun rampVolumeTo(target: Float, from: Float) {
    rampRunnable?.let { handler.removeCallbacks(it) }
    val steps = 30
    val stepMs = 1000L
    var step = 0
    val r = object : Runnable {
      override fun run() {
        val p = mediaPlayer ?: return
        step++
        val v = (from + (target - from) * (step.toFloat() / steps)).coerceAtMost(target)
        runCatching { p.setVolume(v, v) }
        if (step < steps && AdhanPlaybackState.isPlaying.value) handler.postDelayed(this, stepMs)
      }
    }
    rampRunnable = r
    handler.postDelayed(r, stepMs)
  }

  private fun ensureChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
      if (manager.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(CHANNEL_ID, getString(R.string.adhan_channel_name), NotificationManager.IMPORTANCE_HIGH).apply {
          description = getString(R.string.adhan_channel_desc)
          setSound(null, null)
          enableVibration(true)
        }
        manager.createNotificationChannel(channel)
      }
    }
  }

  private fun buildNotification(prayerName: String, isTest: Boolean): Notification {
    val fullIntent = Intent(this, AdhanAlertActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      putExtra(EXTRA_PRAYER_NAME, prayerName)
      putExtra(EXTRA_IS_TEST, isTest)
    }
    val fullPending = PendingIntent.getActivity(this, 10, fullIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val stopIntent = Intent(this, AdhanPlaybackService::class.java).apply { action = ACTION_STOP }
    val stopPending = PendingIntent.getService(this, 1, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    val title = if (isTest) "تجربة صوت المؤذن" else getString(R.string.adhan_now, prayerName)
    val subtitle = if (isTest) "اضغط لإيقاف تجربة الأذان" else "اضغط لإيقاف الأذان"

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_adhan_on)
      .setContentTitle(title)
      .setContentText(subtitle)
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setCategory(NotificationCompat.CATEGORY_ALARM)
      .setOngoing(true)
      .setContentIntent(fullPending)
      .setFullScreenIntent(fullPending, true)
      .addAction(0, getString(R.string.stop_adhan), stopPending)
      .build()
  }

  private fun releasePlayer() {
    rampRunnable?.let { handler.removeCallbacks(it) }
    rampRunnable = null
    clearStopGestures()
    runCatching { mediaPlayer?.let { if (it.isPlaying) it.stop(); it.release() } }
    mediaPlayer = null
  }

  private fun stopPlaybackAndSelf() {
    releasePlayer()
    AdhanPlaybackState.setPlaying(false)
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  override fun onDestroy() { releasePlayer(); AdhanPlaybackState.setPlaying(false); super.onDestroy() }

  companion object {
    const val CHANNEL_ID = "adhan_algeria_alarm_channel"
    const val NOTIFICATION_ID = 4816
    const val ACTION_PLAY = "com.example.adhan.ACTION_PLAY"
    const val ACTION_STOP = "com.example.adhan.ACTION_STOP"
    const val ACTION_SET_VOLUME = "com.example.adhan.ACTION_SET_VOLUME"
    const val EXTRA_PRAYER_NAME = "extra_prayer_name"
    const val EXTRA_IS_TEST = "extra_is_test"
    const val EXTRA_IS_FAJR = "extra_is_fajr"
    const val EXTRA_VOLUME = "extra_volume"
    fun stop(context: Context) {
      context.startService(Intent(context, AdhanPlaybackService::class.java).apply { action = ACTION_STOP })
    }
    fun setVolume(context: Context, percent: Int) {
      context.startService(Intent(context, AdhanPlaybackService::class.java).apply { action = ACTION_SET_VOLUME; putExtra(EXTRA_VOLUME, percent) })
    }
  }
}
