package com.example.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adhan.AdhanAlarmScheduler
import com.example.adhan.AdhanPlaybackService
import com.example.adhan.AdhanPlaybackState
import com.example.adhan.AdhkarReminderScheduler
import com.example.adhan.SpecialDaysReminderScheduler
import com.example.data.AdhkarStore
import com.example.data.AlgeriaPrayerEngine
import com.example.data.MuezzinAudioStore
import com.example.data.PrayerRepository
import com.example.data.PrayerScheduleExporter
import com.example.data.UpdateChecker
import com.example.data.UpdateInfo
import com.example.data.PrefsStorage
import com.example.data.model.AppSettings
import com.example.data.model.TasbihState
import com.example.data.model.AudioMode
import com.example.data.model.DarkModeOption
import com.example.data.model.DataSourceMode
import com.example.data.model.MuezzinVoice
import com.example.data.model.OcrParsedTable
import com.example.data.model.PrayerEntry
import com.example.data.model.PrayerSchedule
import com.example.data.model.PrayerType
import com.example.data.model.SystemHealthStatus
import com.example.data.model.ThemeStyle
import com.example.ocr.PrayerTableOcrParser
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

enum class AppTab(val titleAr: String) {
  PRAYERS("المواقيت"),
  ADHKAR("الأذكار"),
  SCANNER("الماسح"),
  WILAYAS("ولايات"),
  SETTINGS("الإعدادات"),
}

@Immutable
data class CountdownInfo(
  val nextPrayer: PrayerType,
  val nextPrayerTime: String,
  val remainingText: String,
  val progress: Float,
)

sealed interface ScanState {
  data object Idle : ScanState
  data object Scanning : ScanState
  data class Review(
    val result: OcrParsedTable,
    val editableTimes: Map<PrayerType, String>,
  ) : ScanState
}

@Immutable
data class MainUiState(
  val currentTab: AppTab = AppTab.PRAYERS,
  val settings: AppSettings = AppSettings(),
  val todaySchedule: PrayerSchedule? = null,
  val systemHealth: SystemHealthStatus = SystemHealthStatus(
    notificationsGranted = true,
    exactAlarmGranted = true,
    ignoringBatteryOptimizations = false,
  ),
  val isSyncingOnline: Boolean = false,
  val isCheckingUpdate: Boolean = false,
  val scanState: ScanState = ScanState.Idle,
  val hasOcrSaved: Boolean = false,
  val statusMessage: String? = null,
  val isAdhanPlaying: Boolean = false,
  val downloadedMuezzinIds: Set<String> = emptySet(),
  val downloadingMuezzinId: String? = null,
  val updateAvailable: com.example.data.UpdateInfo? = null,
  val favoriteAdhkarIds: Set<String> = emptySet(),
  val tasbih: TasbihState = TasbihState(),
  val adhkarReminderEnabled: Boolean = false,
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
  private val appContext = application.applicationContext
  private val repository = PrayerRepository(PrefsStorage(appContext))
  private val adhkarStore = AdhkarStore(appContext)

  private val _uiState = MutableStateFlow(MainUiState())
  val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

  private val _countdown = MutableStateFlow<CountdownInfo?>(null)
  val countdownFlow: StateFlow<CountdownInfo?> = _countdown.asStateFlow()

  init {
    val initialSettings = repository.loadSettings()
    val todaySchedule = repository.getScheduleForDate(
      AlgeriaPrayerEngine.algeriaCalendarToday(),
      initialSettings
    )
    _uiState.value = MainUiState(
      settings = initialSettings,
      todaySchedule = todaySchedule,
      systemHealth = AdhanAlarmScheduler.checkSystemHealth(appContext),
      hasOcrSaved = repository.hasOcrSchedule(),
      downloadedMuezzinIds = MuezzinAudioStore.downloadedIds(appContext),
      favoriteAdhkarIds = adhkarStore.loadFavorites(),
      tasbih = adhkarStore.loadTasbih(),
      adhkarReminderEnabled = adhkarStore.isReminderEnabled(),
    )
    _countdown.value = computeCountdown(todaySchedule)
    AdhanAlarmScheduler.scheduleNextAdhan(appContext)
    AdhkarReminderScheduler.schedule(appContext)
    SpecialDaysReminderScheduler.schedule(appContext)
    startTicker()
    observePlaybackState()
    checkForUpdate()
  }

  private fun checkForUpdate() {
    viewModelScope.launch {
      val info = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { UpdateChecker.fetchIfDue(appContext) }
      if (info != null) _uiState.update { it.copy(updateAvailable = info) }
    }
  }

  fun checkForUpdatesManually() {
    if (_uiState.value.isCheckingUpdate) return
    _uiState.update { it.copy(isCheckingUpdate = true) }
    viewModelScope.launch {
      val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { UpdateChecker.checkNow(appContext) }
      _uiState.update { state ->
        result.fold(
          onSuccess = { info ->
            state.copy(
              isCheckingUpdate = false,
              updateAvailable = info ?: state.updateAvailable,
              statusMessage = if (info == null) "أنت تستخدم أحدث إصدار" else null,
            )
          },
          onFailure = { state.copy(isCheckingUpdate = false, statusMessage = "تعذر الاتصال بالإنترنت للتحقق من التحديث") },
        )
      }
    }
  }

  fun dismissUpdate() { _uiState.update { it.copy(updateAvailable = null) } }
  fun openUpdate() { _uiState.value.updateAvailable?.let { UpdateChecker.openDownload(appContext, it.url) } }

  private fun observePlaybackState() {
    viewModelScope.launch {
      AdhanPlaybackState.isPlaying.collect { playing ->
        _uiState.update { it.copy(isAdhanPlaying = playing) }
      }
    }
  }

  private fun startTicker() {
    viewModelScope.launch {
      while (isActive) {
        val currentState = _uiState.value
        val nowCal = AlgeriaPrayerEngine.algeriaCalendarToday()
        val year = nowCal.get(Calendar.YEAR)
        val month = nowCal.get(Calendar.MONTH) + 1
        val day = nowCal.get(Calendar.DAY_OF_MONTH)
        val expectedKey = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

        val schedule = if (currentState.todaySchedule?.dateKey == expectedKey) {
          currentState.todaySchedule
        } else {
          val refreshed = repository.getScheduleForDate(nowCal, currentState.settings)
          _uiState.update { it.copy(todaySchedule = refreshed, tasbih = adhkarStore.loadTasbih()) }
          AdhkarReminderScheduler.schedule(appContext)
          refreshed
        }

        _countdown.value = computeCountdown(schedule)
        delay(1000L)
      }
    }
  }

  fun selectTab(tab: AppTab) {
    _uiState.update { it.copy(currentTab = tab) }
  }

  fun clearMessage() {
    _uiState.update { it.copy(statusMessage = null) }
  }

  fun refreshSystemHealth() {
    _uiState.update {
      it.copy(systemHealth = AdhanAlarmScheduler.checkSystemHealth(appContext))
    }
  }

  fun selectWilaya(wilayaCode: String) {
    val updated = _uiState.value.settings.copy(wilayaCode = wilayaCode)
    applyAndPersistSettings(updated, message = "تم اختيار الولاية وتحديث المواقيت")
    if (updated.dataSource == DataSourceMode.ONLINE_API) {
      syncOnlineMonth()
    }
  }

  fun selectDataSource(source: DataSourceMode) {
    val updated = _uiState.value.settings.copy(dataSource = source)
    applyAndPersistSettings(updated, message = "تم تغيير مصدر المواقيت")
    if (source == DataSourceMode.ONLINE_API) {
      syncOnlineMonth()
    }
  }

  fun syncOnlineMonth() {
    if (_uiState.value.isSyncingOnline) return
    viewModelScope.launch {
      _uiState.update { it.copy(isSyncingOnline = true, statusMessage = null) }
      val result = repository.syncCurrentMonthOnline(_uiState.value.settings)
      result.onSuccess { updated ->
        applyAndPersistSettings(updated, message = "تم جلب مواقيت الشهر وحفظها للعمل دون إنترنت")
      }.onFailure {
        _uiState.update {
          it.copy(
            isSyncingOnline = false,
            statusMessage = "تعذر الاتصال بالإنترنت؛ تم الاعتماد على البيانات المحلية"
          )
        }
      }
      _uiState.update { it.copy(isSyncingOnline = false) }
    }
  }

  fun adjustGlobalOffset(delta: Int) {
    val current = _uiState.value.settings
    val nextOffset = (current.globalOffsetMinutes + delta).coerceIn(-60, 60)
    applyAndPersistSettings(current.copy(globalOffsetMinutes = nextOffset))
  }

  fun adjustPrayerOffset(prayerType: PrayerType, delta: Int) {
    val current = _uiState.value.settings
    val nextMap = current.perPrayerOffsets.toMutableMap()
    val updatedVal = ((nextMap[prayerType] ?: 0) + delta).coerceIn(-60, 60)
    nextMap[prayerType] = updatedVal
    applyAndPersistSettings(current.copy(perPrayerOffsets = nextMap))
  }

  fun resetAllOffsets() {
    val current = _uiState.value.settings
    val resetMap = PrayerType.entries.associateWith { 0 }
    applyAndPersistSettings(
      current.copy(globalOffsetMinutes = 0, perPrayerOffsets = resetMap),
      message = "تمت إعادة ضبط جميع الدقائق إلى 0"
    )
  }

  fun togglePrayerAdhan(prayerType: PrayerType) {
    val current = _uiState.value.settings
    val nextMap = current.adhanEnabled.toMutableMap()
    val currentVal = nextMap[prayerType] ?: prayerType.isAdhanPrayer
    nextMap[prayerType] = !currentVal
    applyAndPersistSettings(current.copy(adhanEnabled = nextMap))
  }

  fun toggleAdhanNotifications(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(adhanNotificationsEnabled = enabled))
  }

  fun setAdhanVolumePercent(value: Int) {
    val v = value.coerceIn(10, 100)
    val current = _uiState.value.settings
    val updated = current.copy(adhanVolumePercent = v)
    _uiState.update { it.copy(settings = updated) }
    repository.saveSettings(updated)
    if (AdhanPlaybackState.isPlaying.value) AdhanPlaybackService.setVolume(appContext, v)
  }

  fun setGentleAdhanRamp(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(gentleAdhanRamp = enabled))
  }

  fun setPreAdhanMinutes(minutes: Int) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(preAdhanMinutes = minutes.coerceIn(0, 30)), message = if (minutes == 0) "تم إيقاف التنبيه قبل الأذان" else "سيصلك تنبيه قبل الأذان بـ $minutes دقائق")
  }

  fun setStopAdhanByGesture(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(stopAdhanByGesture = enabled))
  }

  fun setSilentReminderWhenAdhanOff(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(silentReminderWhenAdhanOff = enabled))
  }

  fun setFollowSystemSoundProfile(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(followSystemSoundProfile = enabled))
  }

  fun setElderlyMode(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(elderlyMode = enabled), message = if (enabled) "تم تفعيل وضع كبار السن بخط كبير" else "تم إيقاف وضع كبار السن")
  }

  fun setSpecialDaysReminders(enabled: Boolean) {
    val current = _uiState.value.settings
    applyAndPersistSettings(
      current.copy(specialDaysRemindersEnabled = enabled),
      message = if (enabled) "تم تفعيل تذكيرات الجمعة والأيام البيض وصيام الاثنين والخميس" else "تم إيقاف تذكيرات المناسبات",
    )
  }

  fun exportMonthlySchedule() {
    val settings = _uiState.value.settings
    val now = AlgeriaPrayerEngine.algeriaCalendarToday()
    val year = now.get(Calendar.YEAR)
    val month = now.get(Calendar.MONTH) + 1
    val schedules = mutableListOf<PrayerSchedule>()
    val cursor = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
    while (cursor.get(Calendar.MONTH) == month - 1) {
      schedules += repository.getScheduleForDate(cursor, settings)
      cursor.add(Calendar.DAY_OF_MONTH, 1)
    }
    val csv = PrayerScheduleExporter.buildCsv(schedules)
    val send = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_SUBJECT, "جدول الصلاة ${String.format(Locale.US, "%02d/%04d", month, year)}")
      putExtra(Intent.EXTRA_TEXT, csv)
    }
    val chooser = Intent.createChooser(send, "تصدير جدول الصلاة").apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { appContext.startActivity(chooser) }
      .onFailure { _uiState.update { it.copy(statusMessage = "تعذر فتح خيارات المشاركة لتصدير الجدول") } }
  }

  fun setAudioMode(mode: AudioMode) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(audioMode = mode))
  }

  fun selectOrDownloadMuezzin(voice: MuezzinVoice) {
    val downloaded = MuezzinAudioStore.downloadedIds(appContext)
    if (voice.id in downloaded) {
      val updated = _uiState.value.settings.copy(
        audioMode = AudioMode.MUEZZIN_LIBRARY,
        selectedMuezzinId = voice.id,
      )
      applyAndPersistSettings(updated, message = "تم اختيار صوت ${voice.nameAr}")
      return
    }
    if (_uiState.value.downloadingMuezzinId != null) return
    viewModelScope.launch {
      _uiState.update { it.copy(downloadingMuezzinId = voice.id, statusMessage = null) }
      val result = MuezzinAudioStore.download(appContext, voice)
      result.onSuccess {
        val nextDownloaded = MuezzinAudioStore.downloadedIds(appContext)
        val updated = _uiState.value.settings.copy(
          audioMode = AudioMode.MUEZZIN_LIBRARY,
          selectedMuezzinId = voice.id,
        )
        _uiState.update {
          it.copy(
            downloadingMuezzinId = null,
            downloadedMuezzinIds = nextDownloaded,
          )
        }
        applyAndPersistSettings(updated, message = "تم تحميل وحفظ صوت ${voice.nameAr} للعمل دون إنترنت")
      }.onFailure {
        _uiState.update {
          it.copy(
            downloadingMuezzinId = null,
            statusMessage = "تعذر تحميل ملف الأذان؛ تأكد من اتصالك بالإنترنت"
          )
        }
      }
    }
  }

  fun deleteDownloadedMuezzin(voiceId: String) {
    MuezzinAudioStore.delete(appContext, voiceId)
    val nextDownloaded = MuezzinAudioStore.downloadedIds(appContext)
    val current = _uiState.value.settings
    val updated = if (current.selectedMuezzinId == voiceId) {
      current.copy(audioMode = AudioMode.BUILT_IN, selectedMuezzinId = null)
    } else current
    _uiState.update { it.copy(downloadedMuezzinIds = nextDownloaded) }
    applyAndPersistSettings(updated, message = "تم حذف ملف الأذان المحفوظ")
  }

  fun setCustomAudio(uri: Uri, displayLabel: String) {
    runCatching {
      appContext.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION
      )
    }
    val current = _uiState.value.settings
    applyAndPersistSettings(
      current.copy(
        audioMode = AudioMode.CUSTOM_URI,
        customAudioUri = uri.toString(),
        customAudioLabel = displayLabel,
      ),
      message = "تم تعيين صوت المؤذن المخصص"
    )
  }

  fun setFajrCustomAudio(uri: Uri, displayLabel: String) {
    runCatching {
      appContext.contentResolver.takePersistableUriPermission(
        uri,
        Intent.FLAG_GRANT_READ_URI_PERMISSION
      )
    }
    val current = _uiState.value.settings
    applyAndPersistSettings(
      current.copy(
        fajrCustomAudioUri = uri.toString(),
        fajrCustomAudioLabel = displayLabel,
      ),
      message = "تم تخصيص صوت أذان الفجر بنجاح"
    )
  }

  fun clearFajrCustomAudio() {
    val current = _uiState.value.settings
    applyAndPersistSettings(
      current.copy(fajrCustomAudioUri = null, fajrCustomAudioLabel = null),
      message = "تمت إعادة صوت الفجر إلى الأذان الافتراضي"
    )
  }

  fun testAdhanAudio(isFajr: Boolean = false) {
    val intent = Intent(appContext, AdhanPlaybackService::class.java).apply {
      action = AdhanPlaybackService.ACTION_PLAY
      putExtra(AdhanPlaybackService.EXTRA_PRAYER_NAME, if (isFajr) "الفجر (تجربة)" else "تجربة")
      putExtra(AdhanPlaybackService.EXTRA_IS_TEST, true)
      putExtra(AdhanPlaybackService.EXTRA_IS_FAJR, isFajr)
    }
    ContextCompat.startForegroundService(appContext, intent)
  }

  fun stopAdhanAudio() {
    AdhanPlaybackService.stop(appContext)
  }

  fun setThemeStyle(style: ThemeStyle) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(themeStyle = style))
  }

  fun setDarkMode(option: DarkModeOption) {
    val current = _uiState.value.settings
    applyAndPersistSettings(current.copy(darkMode = option))
  }

  fun toggleAdhkarFavorite(id: String) {
    val favorites = adhkarStore.toggleFavorite(id)
    _uiState.update { it.copy(favoriteAdhkarIds = favorites) }
  }

  fun incrementTasbih() {
    val current = adhkarStore.loadTasbih()
    val updated = current.copy(todayCount = current.todayCount + 1)
    adhkarStore.saveTasbih(updated)
    _uiState.update { it.copy(tasbih = updated) }
  }

  fun resetTasbih() {
    val updated = adhkarStore.loadTasbih().copy(todayCount = 0)
    adhkarStore.saveTasbih(updated)
    _uiState.update { it.copy(tasbih = updated) }
  }

  fun setTasbihGoal(goal: Int) {
    val updated = adhkarStore.loadTasbih().copy(dailyGoal = goal.coerceAtLeast(1))
    adhkarStore.saveTasbih(updated)
    _uiState.update { it.copy(tasbih = updated) }
  }

  fun setAdhkarReminderEnabled(enabled: Boolean) {
    adhkarStore.setReminderEnabled(enabled)
    _uiState.update { it.copy(adhkarReminderEnabled = enabled) }
    AdhkarReminderScheduler.schedule(appContext)
  }

  fun scanTableImage(uri: Uri) {
    viewModelScope.launch {
      _uiState.update { it.copy(scanState = ScanState.Scanning, statusMessage = null) }
      val result = PrayerTableOcrParser.scanImageUri(appContext, uri)
      result.onSuccess { parsed ->
        val editable = parsed.detectedTimes.ifEmpty {
          _uiState.value.todaySchedule?.entries?.associate { it.type to it.formattedTime }
            ?: emptyMap()
        }
        _uiState.update {
          it.copy(
            scanState = ScanState.Review(result = parsed, editableTimes = editable),
            statusMessage = parsed.confidenceNote
          )
        }
      }.onFailure { err ->
        _uiState.update {
          it.copy(
            scanState = ScanState.Idle,
            statusMessage = "فشل قراءة الصورة: ${err.localizedMessage ?: "خطأ غير معروف"}"
          )
        }
      }
    }
  }

  fun selectOcrRow(index: Int) {
    val review = _uiState.value.scanState as? ScanState.Review ?: return
    val row = review.result.rows.getOrNull(index) ?: return
    val formatted = row.timesMinutes.mapValues { (_, mins) -> PrayerEntry.formatMinutes(mins) }
    _uiState.update {
      it.copy(
        scanState = ScanState.Review(
          result = review.result.copy(selectedRowIndex = index, detectedTimes = formatted),
          editableTimes = formatted,
        )
      )
    }
  }

  fun adjustOcrEditableTime(prayerType: PrayerType, deltaMinutes: Int) {
    val review = _uiState.value.scanState as? ScanState.Review ?: return
    val currentStr = review.editableTimes[prayerType] ?: "05:00"
    val mins = parseHhMmToMinutes(currentStr) ?: 300
    val updated = PrayerEntry.formatMinutes(mins + deltaMinutes)
    val nextMap = review.editableTimes.toMutableMap()
    nextMap[prayerType] = updated
    _uiState.update { it.copy(scanState = ScanState.Review(review.result, nextMap)) }
  }

  fun setOcrEditableTimeText(prayerType: PrayerType, value: String) {
    val review = _uiState.value.scanState as? ScanState.Review ?: return
    val nextMap = review.editableTimes.toMutableMap()
    nextMap[prayerType] = value
    _uiState.update { it.copy(scanState = ScanState.Review(review.result, nextMap)) }
  }

  fun applyOcrSingleDay() {
    val parsedMap = parseEditableTimesMap() ?: return
    val updated = repository.saveOcrSchedule(parsedMap, _uiState.value.settings)
    _uiState.update { it.copy(hasOcrSaved = true) }
    applyAndPersistSettings(
      updated,
      message = "تم حفظ جدول اليوم وتطبيق المواقيت بنجاح"
    )
    selectTab(AppTab.PRAYERS)
  }

  fun applyOcrFullMonth() {
    val review = _uiState.value.scanState as? ScanState.Review ?: return
    val fallback = parseEditableTimesMap() ?: return
    val daysMap = mutableMapOf<Int, Map<PrayerType, Int>>()
    review.result.rows.forEachIndexed { idx, row ->
      val dayKey = row.dayNumber ?: (idx + 1)
      if (row.timesMinutes.size >= 5) {
        daysMap[dayKey] = row.timesMinutes
      }
    }
    if (daysMap.isEmpty()) {
      applyOcrSingleDay()
      return
    }
    val updated = repository.saveOcrMonthlySchedule(daysMap, fallback, _uiState.value.settings)
    _uiState.update { it.copy(hasOcrSaved = true) }
    applyAndPersistSettings(
      updated,
      message = "تم حفظ جدول الشهر (${daysMap.size} يوما) وتطبيق المواقيت"
    )
    selectTab(AppTab.PRAYERS)
  }

  fun clearOcrResult() {
    _uiState.update { it.copy(scanState = ScanState.Idle) }
  }

  private fun parseEditableTimesMap(): Map<PrayerType, Int>? {
    val review = _uiState.value.scanState as? ScanState.Review ?: return null
    val parsed = mutableMapOf<PrayerType, Int>()
    for (type in PrayerType.entries) {
      val mins = review.editableTimes[type]?.let { parseHhMmToMinutes(it) }
      if (mins == null) {
        _uiState.update {
          it.copy(statusMessage = "أدخل وقتا صحيحا لصلاة ${type.labelAr} (مثال: 05:15)")
        }
        return null
      }
      parsed[type] = mins
    }
    return parsed
  }

  private fun parseHhMmToMinutes(text: String): Int? {
    val clean = PrayerTableOcrParser.normalizeDigits(text).trim()
    val parts = clean.split(":", ".")
    if (parts.size != 2) return null
    val h = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    if (h !in 0..23 || m !in 0..59) return null
    return h * 60 + m
  }

  private fun applyAndPersistSettings(updated: AppSettings, message: String? = null) {
    repository.saveSettings(updated)
    val schedule = repository.getScheduleForDate(AlgeriaPrayerEngine.algeriaCalendarToday(), updated)
    _uiState.update {
      it.copy(
        settings = updated,
        todaySchedule = schedule,
        statusMessage = message ?: it.statusMessage,
      )
    }
    _countdown.value = computeCountdown(schedule)
    AdhanAlarmScheduler.scheduleNextAdhan(appContext)
    AdhkarReminderScheduler.schedule(appContext)
    SpecialDaysReminderScheduler.schedule(appContext)
  }

  private fun computeCountdown(schedule: PrayerSchedule): CountdownInfo {
    val now = AlgeriaPrayerEngine.algeriaCalendarToday()
    val nowSec = now.get(Calendar.HOUR_OF_DAY) * 3600 +
      now.get(Calendar.MINUTE) * 60 +
      now.get(Calendar.SECOND)

    val entries = schedule.entries
    var nextEntry = entries.firstOrNull { it.adjustedMinutes * 60 > nowSec }
    val prevEntry: PrayerEntry?
    val diffSec: Int

    if (nextEntry != null) {
      val nextIdx = entries.indexOf(nextEntry)
      prevEntry = if (nextIdx > 0) entries[nextIdx - 1] else entries.last()
      diffSec = (nextEntry.adjustedMinutes * 60) - nowSec
    } else {
      nextEntry = entries.first()
      prevEntry = entries.last()
      diffSec = (24 * 3600 - nowSec) + (nextEntry.adjustedMinutes * 60)
    }

    val spanSec = if (nextEntry.adjustedMinutes > prevEntry.adjustedMinutes) {
      (nextEntry.adjustedMinutes - prevEntry.adjustedMinutes) * 60
    } else {
      ((24 * 60 - prevEntry.adjustedMinutes) + nextEntry.adjustedMinutes) * 60
    }.coerceAtLeast(1)

    val elapsed = (spanSec - diffSec).coerceIn(0, spanSec)
    val progress = (elapsed.toFloat() / spanSec.toFloat()).coerceIn(0f, 1f)

    val h = diffSec / 3600
    val m = (diffSec % 3600) / 60
    val s = diffSec % 60
    val remainingText = String.format(Locale.US, "%02d:%02d:%02d", h, m, s)

    return CountdownInfo(
      nextPrayer = nextEntry.type,
      nextPrayerTime = nextEntry.formattedTime,
      remainingText = remainingText,
      progress = progress,
    )
  }
}
