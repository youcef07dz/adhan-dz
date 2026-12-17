package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.adhan.AdhanAlarmScheduler
import com.example.ui.AppTab
import com.example.ui.PrayerViewModel
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.HomePrayersScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.ScannerScreen
import com.example.BuildConfig
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WilayasScreen
import com.example.ui.theme.AdhanAlgeriaTheme

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val viewModel: PrayerViewModel = viewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()

      val baseDensity = LocalDensity.current
      val fontScale = if (state.settings.elderlyMode) baseDensity.fontScale * 1.25f else baseDensity.fontScale
      CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalDensity provides Density(baseDensity.density, fontScale),
      ) {
        AdhanAlgeriaTheme(
          themeStyle = state.settings.themeStyle,
          darkMode = state.settings.darkMode,
        ) {
          AdhanAlgeriaAppShell(viewModel = viewModel)
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdhanAlgeriaAppShell(viewModel: PrayerViewModel) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val snackbarHostState = remember { SnackbarHostState() }
  var showQibla by rememberSaveable { mutableStateOf(false) }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
    onResult = { viewModel.refreshSystemHealth() }
  )

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshSystemHealth()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      !state.systemHealth.notificationsGranted
    ) {
      notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
  }

  LaunchedEffect(state.statusMessage) {
    val msg = state.statusMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearMessage()
  }

  val update = state.updateAvailable
  if (update != null) {
    AlertDialog(
      onDismissRequest = viewModel::dismissUpdate,
      title = { Text("تحديث جديد متوفر (${update.versionName})") },
      text = { Text(if (update.notes.isBlank()) "يوجد إصدار أحدث من التطبيق. اضغط تحميل لتثبيت النسخة المناسبة لهاتفك." else update.notes) },
      confirmButton = { TextButton(onClick = { viewModel.openUpdate(); viewModel.dismissUpdate() }) { Text("تحميل التحديث") } },
      dismissButton = { TextButton(onClick = viewModel::dismissUpdate) { Text("لاحقًا") } }
    )
  }

  val tabs = AppTab.entries.filter { BuildConfig.HAS_OCR || it != AppTab.SCANNER }

  BackHandler(enabled = showQibla || state.currentTab != AppTab.PRAYERS) {
    if (showQibla) showQibla = false else viewModel.selectTab(AppTab.PRAYERS)
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 700.dp

    Scaffold(
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      topBar = {
        CenterAlignedTopAppBar(
          title = {
            Text(
              text = if (showQibla) "اتجاه القبلة" else when (state.currentTab) {
                AppTab.PRAYERS -> "أذان الجزائر"
                AppTab.ADHKAR -> "الأذكار والأدعية"
                AppTab.SCANNER -> "ماسح جدول المواقيت"
                AppTab.WILAYAS -> "الولايات الجزائرية الـ 69"
                AppTab.SETTINGS -> "الإعدادات والخلفية"
              },
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              softWrap = false,
              overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
          },
          colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
        )
      },
      bottomBar = {
        if (!isExpanded && !showQibla) {
          NavigationBar {
            tabs.forEach { tab ->
              val selected = state.currentTab == tab
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = { TabIcon(tab) },
                label = {
                  Text(
                    text = tab.titleAr,
                    maxLines = 1,
                    softWrap = false,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                  )
                },
                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding),
      ) {
        if (isExpanded && !showQibla) {
          NavigationRail {
            tabs.forEach { tab ->
              val selected = state.currentTab == tab
              NavigationRailItem(
                selected = selected,
                onClick = { viewModel.selectTab(tab) },
                icon = { TabIcon(tab) },
                label = { Text(tab.titleAr) },
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
              )
            }
          }
        }

        Box(
          modifier = Modifier.fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          val contentMod = Modifier.widthIn(max = 680.dp)
          if (showQibla) {
            QiblaScreen(
              wilayaCode = state.settings.wilayaCode,
              onBack = { showQibla = false },
              modifier = contentMod,
            )
          } else when (state.currentTab) {
            AppTab.PRAYERS -> HomePrayersScreen(
              state = state,
              countdownFlow = viewModel.countdownFlow,
              onOpenWilayas = { viewModel.selectTab(AppTab.WILAYAS) },
              onOpenQibla = { showQibla = true },
              onOpenBatterySettings = { AdhanAlarmScheduler.openBatteryOptimizationExemption(context) },
              onAdjustGlobalOffset = viewModel::adjustGlobalOffset,
              onAdjustPrayerOffset = viewModel::adjustPrayerOffset,
              onTogglePrayerAdhan = viewModel::togglePrayerAdhan,
              onResetOffsets = viewModel::resetAllOffsets,
              onTestAudio = { viewModel.testAdhanAudio(isFajr = false) },
              onStopAudio = viewModel::stopAdhanAudio,
              modifier = contentMod,
            )

            AppTab.ADHKAR -> AdhkarScreen(
              state = state,
              onToggleFavorite = viewModel::toggleAdhkarFavorite,
              onIncrementTasbih = viewModel::incrementTasbih,
              onResetTasbih = viewModel::resetTasbih,
              onSetTasbihGoal = viewModel::setTasbihGoal,
              onSetReminderEnabled = viewModel::setAdhkarReminderEnabled,
              modifier = contentMod,
            )

            AppTab.SCANNER -> if (BuildConfig.HAS_OCR) {
              ScannerScreen(
                state = state,
                onImageReady = viewModel::scanTableImage,
                onSelectRow = viewModel::selectOcrRow,
                onAdjustEditableTime = viewModel::adjustOcrEditableTime,
                onEditTimeText = viewModel::setOcrEditableTimeText,
                onApplySingleDay = viewModel::applyOcrSingleDay,
                onApplyFullMonth = viewModel::applyOcrFullMonth,
                onClearScan = viewModel::clearOcrResult,
                modifier = contentMod,
              )
            }

            AppTab.WILAYAS -> WilayasScreen(
              selectedWilayaCode = state.settings.wilayaCode,
              onSelectWilaya = { code ->
                viewModel.selectWilaya(code)
                viewModel.selectTab(AppTab.PRAYERS)
              },
              modifier = contentMod,
            )

            AppTab.SETTINGS -> SettingsScreen(
              state = state,
              onSelectSource = viewModel::selectDataSource,
              onSyncOnline = viewModel::syncOnlineMonth,
              onExportSchedule = viewModel::exportMonthlySchedule,
              onCheckForUpdates = viewModel::checkForUpdatesManually,
              onSetSpecialDaysReminders = viewModel::setSpecialDaysReminders,
              onToggleNotifications = viewModel::toggleAdhanNotifications,
              onSetVolume = viewModel::setAdhanVolumePercent,
              onToggleGentleRamp = viewModel::setGentleAdhanRamp,
              onSetPreAdhanMinutes = viewModel::setPreAdhanMinutes,
              onSetStopAdhanByGesture = viewModel::setStopAdhanByGesture,
              onSetSilentReminderWhenAdhanOff = viewModel::setSilentReminderWhenAdhanOff,
              onSetFollowSystemSoundProfile = viewModel::setFollowSystemSoundProfile,
              onSelectAudioMode = viewModel::setAudioMode,
              onSelectOrDownloadMuezzin = viewModel::selectOrDownloadMuezzin,
              onDeleteMuezzin = viewModel::deleteDownloadedMuezzin,
              onPickCustomAudio = viewModel::setCustomAudio,
              onPickFajrAudio = viewModel::setFajrCustomAudio,
              onClearFajrAudio = viewModel::clearFajrCustomAudio,
              onTestAudio = { viewModel.testAdhanAudio(isFajr = false) },
              onTestFajrAudio = { viewModel.testAdhanAudio(isFajr = true) },
              onStopAudio = viewModel::stopAdhanAudio,
              onSelectThemeStyle = viewModel::setThemeStyle,
              onSelectDarkMode = viewModel::setDarkMode,
              onSetElderlyMode = viewModel::setElderlyMode,
              onRequestBatteryExemption = {
                AdhanAlarmScheduler.openBatteryOptimizationExemption(context)
              },
              onRequestExactAlarm = {
                AdhanAlarmScheduler.openExactAlarmSettings(context)
              },
              onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                  AdhanAlarmScheduler.openNotificationSettings(context)
                }
              },
              modifier = contentMod,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TabIcon(tab: AppTab) {
  when (tab) {
    AppTab.PRAYERS -> Icon(
      painter = painterResource(id = R.drawable.ic_clock),
      contentDescription = tab.titleAr,
      modifier = Modifier.size(24.dp),
    )
    AppTab.ADHKAR -> Icon(
      imageVector = Icons.Filled.Star,
      contentDescription = tab.titleAr,
    )
    AppTab.SCANNER -> Icon(
      painter = painterResource(id = R.drawable.ic_scanner),
      contentDescription = tab.titleAr,
      modifier = Modifier.size(24.dp),
    )
    AppTab.WILAYAS -> Icon(
      imageVector = Icons.Filled.LocationOn,
      contentDescription = tab.titleAr,
    )
    AppTab.SETTINGS -> Icon(
      imageVector = Icons.Filled.Settings,
      contentDescription = tab.titleAr,
    )
  }
}
