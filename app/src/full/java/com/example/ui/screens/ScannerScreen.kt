package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.PrayerType
import com.example.data.model.ThemeStyle
import com.example.ui.MainUiState
import com.example.ui.components.CookedPrimaryButton
import java.io.File

@Composable
fun ScannerScreen(
  state: MainUiState,
  onImageReady: (Uri) -> Unit,
  onSelectRow: (Int) -> Unit,
  onAdjustEditableTime: (PrayerType, Int) -> Unit,
  onEditTimeText: (PrayerType, String) -> Unit,
  onApplySingleDay: () -> Unit,
  onApplyFullMonth: () -> Unit,
  onClearScan: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val isEmerald = state.settings.themeStyle == ThemeStyle.EMERALD_GOLD
  var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

  val photoPickerLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.PickVisualMedia(),
    onResult = { uri ->
      if (uri != null) onImageReady(uri)
    }
  )

  val cameraLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.TakePicture(),
    onResult = { success ->
      val uri = pendingCameraUri
      if (success && uri != null) {
        onImageReady(uri)
      }
    }
  )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "scanner_header") {
      Card(
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        shape = RoundedCornerShape(18.dp),
      ) {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_scanner),
              contentDescription = "ماسح جدول المواقيت",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "قراءة جدول المواقيت من صورة",
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text = "تعرف سريع على الأرقام لتعبئة المواقيت تلقائياً",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
              )
            }
          }

          Text(
            text = "التقط صورة لورقة مواقيت المسجد أو الجدول الشهري أو اخترها من المعرض.",
            style = MaterialTheme.typography.bodyMedium,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CookedPrimaryButton(
              text = "الكاميرا",
              iconRes = R.drawable.ic_camera,
              isEmerald = isEmerald,
              onClick = {
                val scansDir = File(context.cacheDir, "scans").apply { mkdirs() }
                val file = File(scansDir, "prayer_table_${System.currentTimeMillis()}.jpg")
                val uri = FileProvider.getUriForFile(
                  context,
                  "${context.packageName}.fileprovider",
                  file
                )
                pendingCameraUri = uri
                cameraLauncher.launch(uri)
              },
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("scan_camera_button"),
            )

            FilledTonalButton(
              onClick = {
                photoPickerLauncher.launch(
                  PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
              },
              modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .testTag("scan_gallery_button"),
            ) {
              Icon(
                painter = painterResource(id = R.drawable.ic_gallery),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("المعرض", maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
            }
          }
        }
      }
    }

    val review = state.scanState as? com.example.ui.ScanState.Review
    val isScanning = state.scanState is com.example.ui.ScanState.Scanning

    if (isScanning) {
      item(key = "scanning_progress") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(26.dp))
            Text(
              text = "جاري تحليل جدول المواقيت...",
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    if (review != null) {
      val ocr = review.result
      item(key = "ocr_review_header") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
          shape = RoundedCornerShape(18.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "مراجعة الأوقات المستخرجة",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = onClearScan,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("clear_scan_button"),
              ) {
                Icon(Icons.Filled.Close, contentDescription = "مسح النتيجة")
              }
            }

            Text(
              text = ocr.confidenceNote,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.primary,
            )

            if (ocr.rows.size > 1) {
              Text(
                text = "اختر صفاً للمعاينة أو استورد الجدول الشهري:",
                style = MaterialTheme.typography.labelLarge,
              )
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(ocr.rows) { idx, row ->
                  FilterChip(
                    selected = idx == ocr.selectedRowIndex,
                    onClick = { onSelectRow(idx) },
                    label = { Text(row.label, maxLines = 1, softWrap = false) },
                    modifier = Modifier.testTag("ocr_row_chip_$idx"),
                  )
                }
              }
            }

            PrayerType.entries.forEach { type ->
              val currentVal = review.editableTimes[type] ?: ""
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = type.labelAr,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.weight(1f),
                )

                IconButton(
                  onClick = { onAdjustEditableTime(type, -1) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    painter = painterResource(id = R.drawable.ic_minus),
                    contentDescription = "إنقاص دقيقة",
                    modifier = Modifier.size(18.dp),
                  )
                }
                OutlinedTextField(
                  value = currentVal,
                  onValueChange = { onEditTimeText(type, it) },
                  singleLine = true,
                  modifier = Modifier
                    .width(88.dp)
                    .testTag("ocr_input_${type.key}"),
                )
                IconButton(
                  onClick = { onAdjustEditableTime(type, 1) },
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = "إضافة دقيقة")
                }
              }
            }

            if (ocr.rows.size > 1) {
              CookedPrimaryButton(
                text = "استيراد الجدول (${ocr.rows.size} صفاً)",
                iconVector = Icons.Filled.CheckCircle,
                isEmerald = isEmerald,
                onClick = onApplyFullMonth,
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("apply_ocr_full_month_button"),
              )
              OutlinedButton(
                onClick = onApplySingleDay,
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("apply_ocr_single_day_button"),
              ) {
                Text("تطبيق الصف المحدد فقط", maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            } else {
              CookedPrimaryButton(
                text = "تعبئة التطبيق بهذه المواقيت",
                iconVector = Icons.Filled.CheckCircle,
                isEmerald = isEmerald,
                onClick = onApplySingleDay,
                modifier = Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("apply_ocr_single_day_button"),
              )
            }
          }
        }
      }
    } else if (!isScanning) {
      item(key = "scanner_tips") {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
          shape = RoundedCornerShape(16.dp),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "نصائح لأفضل قراءة للجدول:",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = "• صوّر الجدول بشكل مستقيم وفي إضاءة واضحة دون ظلال قوية.\n" +
                "• يدعم الماسح الجداول الشهرية كاملة (29 أو 30 يوماً) وبطاقات اليوم الواحد.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
