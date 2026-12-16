package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.data.model.PrayerType
import com.example.ui.MainUiState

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
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Text("OCR ??? ????? ?? ??? ??????")
  }
}
