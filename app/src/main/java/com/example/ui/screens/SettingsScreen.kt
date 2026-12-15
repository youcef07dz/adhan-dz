package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MuezzinCatalog
import com.example.data.model.AudioMode
import com.example.data.model.DarkModeOption
import com.example.data.model.DataSourceMode
import com.example.data.model.MuezzinVoice
import com.example.data.model.ThemeStyle
import com.example.ui.MainUiState
import com.example.ui.components.CookedPrimaryButton
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  state: MainUiState,
  onSelectSource: (DataSourceMode) -> Unit,
  onSyncOnline: () -> Unit,
  onToggleNotifications: (Boolean) -> Unit,
  onSelectAudioMode: (AudioMode) -> Unit,
  onSelectOrDownloadMuezzin: (MuezzinVoice) -> Unit,
  onDeleteMuezzin: (String) -> Unit,
  onPickCustomAudio: (Uri, String) -> Unit,
  onPickFajrAudio: (Uri, String) -> Unit,
  onClearFajrAudio: () -> Unit,
  onTestAudio: () -> Unit,
  onTestFajrAudio: () -> Unit,
  onStopAudio: () -> Unit,
  onSelectThemeStyle: (ThemeStyle) -> Unit,
  onSelectDarkMode: (DarkModeOption) -> Unit,
  onRequestBatteryExemption: () -> Unit,
  onRequestExactAlarm: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isEmerald = state.settings.themeStyle == ThemeStyle.EMERALD_GOLD
  var showMuezzinLibrary by remember(state.settings.audioMode) {
    mutableStateOf(state.settings.audioMode == AudioMode.MUEZZIN_LIBRARY)
  }

  val audioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri ->
      if (uri != null) {
        val label = queryDisplayName(context, uri) ?: "ملف أذان مخصص"
        onPickCustomAudio(uri, label)
      }
    }
  )
  val fajrAudioPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.OpenDocument(),
    onResult = { uri ->
      if (uri != null) {
        val label = queryDisplayName(context, uri) ?: "أذان الفجر المخصص"
        onPickFajrAudio(uri, label)
      }
    }
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // 1. Prayer Time Sources
    item(key = "section_sources") {
      SettingsSectionCard(title = "مصدر مواقيت الصلاة") {
        DataSourceMode.entries.forEach { source ->
          if (source == DataSourceMode.OCR_IMPORTED && !state.hasOcrSaved) {
            return@forEach
          }
          val selected = state.settings.dataSource == source
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectSource(source) }
              .padding(vertical = 6.dp)
              .testTag("source_option_${source.name}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selected,
              onClick = { onSelectSource(source) },
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(text = source.labelAr, style = MaterialTheme.typography.titleMedium)
              Text(
                text = source.subtitleAr,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        FilledTonalButton(
          onClick = onSyncOnline,
          enabled = !state.isSyncingOnline,
          modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("sync_online_button"),
        ) {
          if (state.isSyncingOnline) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
          } else {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
          }
          Spacer(modifier = Modifier.width(6.dp))
          Text("تحديث مواقيت الشهر عبر الإنترنت", maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        state.settings.lastOnlineSyncText?.let { syncedAt ->
          Text(
            text = "آخر تحديث محفوظ محلياً: $syncedAt",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp),
          )
        }
      }
    }

    // 2. Muezzin Audio & Notifications
    item(key = "section_audio") {
      SettingsSectionCard(title = "صوت المؤذن والتنبيهات") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("تنبيهات الأذان التلقائية", style = MaterialTheme.typography.titleMedium)
            Text(
              "تشغيل الأذان في الخلفية عند دخول الوقت",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = state.settings.adhanNotificationsEnabled,
            onCheckedChange = onToggleNotifications,
            modifier = Modifier.testTag("switch_adhan_notifications"),
          )
        }

        AudioMode.entries.forEach { mode ->
          val selected = state.settings.audioMode == mode
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable {
                onSelectAudioMode(mode)
                if (mode == AudioMode.MUEZZIN_LIBRARY) showMuezzinLibrary = true
              }
              .padding(vertical = 4.dp)
              .testTag("audio_mode_${mode.name}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selected,
              onClick = {
                onSelectAudioMode(mode)
                if (mode == AudioMode.MUEZZIN_LIBRARY) showMuezzinLibrary = true
              },
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(text = mode.labelAr, style = MaterialTheme.typography.titleMedium)
              if (mode == AudioMode.CUSTOM_URI) {
                Text(
                  text = state.settings.customAudioLabel ?: "لم يتم اختيار ملف صوتي بعد",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              } else if (mode == AudioMode.MUEZZIN_LIBRARY) {
                val activeVoice = MuezzinCatalog.findById(state.settings.selectedMuezzinId)
                Text(
                  text = activeVoice?.let { "${it.nameAr} (${it.regionAr})" }
                    ?: "اختر وحمّل صوت مؤذن من المكتبة",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        TextButton(
          onClick = { showMuezzinLibrary = !showMuezzinLibrary },
          contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
        ) {
          Text(
            text = if (showMuezzinLibrary) "إخفاء مكتبة المؤذنين"
            else "عرض مكتبة المؤذنين (${MuezzinCatalog.all.size} أصوات للتحميل)",
            style = MaterialTheme.typography.labelLarge,
          )
        }

        if (showMuezzinLibrary) {
          Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(vertical = 4.dp),
          ) {
            MuezzinCatalog.all.forEach { voice ->
              val isDownloaded = voice.id in state.downloadedMuezzinIds
              val isDownloading = state.downloadingMuezzinId == voice.id
              val isActive = state.settings.audioMode == AudioMode.MUEZZIN_LIBRARY &&
                state.settings.selectedMuezzinId == voice.id

              Card(
                colors = CardDefaults.cardColors(
                  containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .clickable(enabled = !isDownloading) { onSelectOrDownloadMuezzin(voice) }
                  .testTag("muezzin_item_${voice.id}"),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = voice.nameAr,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                    )
                    Text(
                      text = "${voice.regionAr} • ${voice.durationText}",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }

                  Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isDownloading) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp,
                      )
                    } else if (isDownloaded) {
                      if (isActive) {
                        Icon(
                          imageVector = Icons.Filled.CheckCircle,
                          contentDescription = "مُفعّل",
                          tint = MaterialTheme.colorScheme.primary,
                        )
                      } else {
                        Text(
                          text = "محفوظ",
                          style = MaterialTheme.typography.labelMedium,
                          color = StatusSuccess,
                          maxLines = 1,
                          softWrap = false,
                        )
                      }
                      IconButton(
                        onClick = { onDeleteMuezzin(voice.id) },
                        modifier = Modifier.size(48.dp),
                      ) {
                        Icon(
                          imageVector = Icons.Filled.Delete,
                          contentDescription = "حذف الملف المحفوظ",
                          tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    } else {
                      IconButton(
                        onClick = { onSelectOrDownloadMuezzin(voice) },
                        modifier = Modifier.size(48.dp),
                      ) {
                        Icon(
                          painter = painterResource(id = R.drawable.ic_download),
                          contentDescription = "تحميل ${voice.nameAr}",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(22.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("pick_custom_audio_button"),
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_audio),
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("ملف صوتي", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
          }

          CookedPrimaryButton(
            text = if (state.isTestingAudio) "إيقاف" else "تجربة الصوت",
            iconRes = if (state.isTestingAudio) R.drawable.ic_stop else R.drawable.ic_adhan_on,
            isEmerald = isEmerald,
            onClick = { if (state.isTestingAudio) onStopAudio() else onTestAudio() },
            modifier = Modifier
              .weight(1f)
              .defaultMinSize(minHeight = 48.dp)
              .testTag("settings_test_audio_button"),
          )
        }

        Card(
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
          ),
          shape = RoundedCornerShape(12.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("أذان الفجر (الصلاة خير من النوم)", style = MaterialTheme.typography.titleMedium)
                Text(
                  text = state.settings.fajrCustomAudioLabel
                    ?: if (state.settings.audioMode == AudioMode.BUILT_IN) {
                      "المُدمج: أذان الفجر الحقيقي"
                    } else {
                      "يستخدم صوت المؤذن المختار (أو المُدمج عند التجربة)"
                    },
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (state.settings.fajrCustomAudioUri != null) {
                IconButton(
                  onClick = onClearFajrAudio,
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(Icons.Filled.Delete, contentDescription = "إعادة للوضع الافتراضي")
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { fajrAudioPickerLauncher.launch(arrayOf("audio/*")) },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("pick_fajr_audio_button"),
              ) {
                Text("ملف للفجر", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
              }

              FilledTonalButton(
                onClick = { if (state.isTestingAudio) onStopAudio() else onTestFajrAudio() },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                modifier = Modifier
                  .weight(1f)
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("settings_test_fajr_audio_button"),
              ) {
                Icon(
                  painter = painterResource(
                    id = if (state.isTestingAudio) R.drawable.ic_stop else R.drawable.ic_adhan_on
                  ),
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = if (state.isTestingAudio) "إيقاف" else "تجربة الفجر",
                  maxLines = 1,
                  softWrap = false,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    }

    // 3. Visual Theme & Dark Mode
    item(key = "section_theme") {
      SettingsSectionCard(title = "المظهر والتصميم") {
        ThemeStyle.entries.forEach { style ->
          val selected = state.settings.themeStyle == style
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clickable { onSelectThemeStyle(style) }
              .padding(vertical = 4.dp)
              .testTag("theme_style_${style.name}"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            RadioButton(
              selected = selected,
              onClick = { onSelectThemeStyle(style) },
            )
            Icon(
              imageVector = Icons.Filled.Edit,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier
                .padding(end = 8.dp)
                .size(20.dp),
            )
            Text(
              text = style.labelAr,
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
          }
        }

        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          DarkModeOption.entries.forEach { option ->
            FilterChip(
              selected = state.settings.darkMode == option,
              onClick = { onSelectDarkMode(option) },
              label = { Text(option.labelAr, maxLines = 1, softWrap = false) },
              modifier = Modifier.testTag("dark_mode_${option.name}"),
            )
          }
        }
      }
    }

    // 4. Background Execution & Battery Optimization
    item(key = "section_background") {
      SettingsSectionCard(title = "العمل في الخلفية والبطارية") {
        val health = state.systemHealth
        SystemStatusRow(
          title = "استثناء حفظ البطارية",
          subtitle = if (health.ignoringBatteryOptimizations)
            "مفعّل — لن يتوقف التطبيق في الخلفية"
          else "غير مستثنى — اضغط لإضافته للاستثناء",
          isHealthy = health.ignoringBatteryOptimizations,
          actionLabel = "ضبط",
          testTag = "battery_exemption_button",
          onAction = onRequestBatteryExemption,
        )

        SystemStatusRow(
          title = "المنبّهات الدقيقة للأذان",
          subtitle = if (health.exactAlarmGranted)
            "مفعّل — يعمل الأذان في الوقت المحدد"
          else "يتطلب تفعيل إذن المنبّهات الدقيقة",
          isHealthy = health.exactAlarmGranted,
          actionLabel = "تفعيل",
          testTag = "exact_alarm_button",
          onAction = onRequestExactAlarm,
        )

        SystemStatusRow(
          title = "إذن الإشعارات",
          subtitle = if (health.notificationsGranted)
            "مسموح — تظهر إشعارات الأذان وزر الإيقاف"
          else "مطلوب لعرض تنبيه الأذان في الشريط",
          isHealthy = health.notificationsGranted,
          actionLabel = "سماح",
          testTag = "notification_permission_button",
          onAction = onRequestNotificationPermission,
        )
      }
    }

    item(key = "settings_bottom_spacer") {
      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

@Composable
private fun SettingsSectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(16.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
      content()
    }
  }
}

@Composable
private fun SystemStatusRow(
  title: String,
  subtitle: String,
  isHealthy: Boolean,
  actionLabel: String,
  testTag: String,
  onAction: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (isHealthy) {
      Icon(
        imageVector = Icons.Filled.CheckCircle,
        contentDescription = null,
        tint = StatusSuccess,
        modifier = Modifier.size(22.dp),
      )
    } else if (testTag == "battery_exemption_button") {
      Icon(
        painter = painterResource(id = R.drawable.ic_battery),
        contentDescription = null,
        tint = StatusWarning,
        modifier = Modifier.size(22.dp),
      )
    } else {
      Icon(
        imageVector = Icons.Filled.Warning,
        contentDescription = null,
        tint = StatusWarning,
        modifier = Modifier.size(22.dp),
      )
    }
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (!isHealthy || testTag == "battery_exemption_button") {
      FilledTonalButton(
        onClick = onAction,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        modifier = Modifier.testTag(testTag),
      ) {
        Text(
          text = if (isHealthy) "مراجعة" else actionLabel,
          maxLines = 1,
          softWrap = false,
        )
      }
    }
  }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
  return runCatching {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          cursor.getString(0)
        } else null
      }
  }.getOrNull()
}
