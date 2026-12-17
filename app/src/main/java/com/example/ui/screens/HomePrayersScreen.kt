package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.PrayerEntry
import com.example.data.model.PrayerType
import com.example.data.model.ThemeStyle
import com.example.ui.CountdownInfo
import com.example.ui.MainUiState
import com.example.ui.theme.GoldContainerLight
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.resolveIsDarkTheme
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun HomePrayersScreen(
  state: MainUiState,
  countdownFlow: StateFlow<CountdownInfo?>,
  onOpenWilayas: () -> Unit,
  onOpenQibla: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  onAdjustGlobalOffset: (Int) -> Unit,
  onAdjustPrayerOffset: (PrayerType, Int) -> Unit,
  onTogglePrayerAdhan: (PrayerType) -> Unit,
  onResetOffsets: () -> Unit,
  onTestAudio: () -> Unit,
  onStopAudio: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val schedule = state.todaySchedule
  val isEmerald = state.settings.themeStyle == ThemeStyle.EMERALD_GOLD
  val isDark = resolveIsDarkTheme(state.settings.darkMode)
  var expandedPrayer by remember { mutableStateOf<PrayerType?>(null) }

  // Only recomposes the list when the next prayer actually changes (6 times/day, not every second)
  val nextPrayer by remember(countdownFlow) {
    countdownFlow.map { it?.nextPrayer }.distinctUntilChanged()
  }.collectAsStateWithLifecycle(initialValue = countdownFlow.value?.nextPrayer)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (schedule != null) {
      item(key = "hero_card") {
        HeroCountdownCard(
          wilayaCode = schedule.wilaya.code,
          wilayaNameAr = schedule.wilaya.nameAr,
          gregorianDateAr = schedule.gregorianDateAr,
          hijriDateAr = schedule.hijriDateAr,
          sourceLabel = schedule.sourceUsed.labelAr,
          countdownFlow = countdownFlow,
          isEmerald = isEmerald,
          isAdhanPlaying = state.isAdhanPlaying,
          onOpenWilayas = onOpenWilayas,
          onOpenQibla = onOpenQibla,
          onTestAudio = onTestAudio,
          onStopAudio = onStopAudio,
        )
      }
    }

    if (!state.systemHealth.ignoringBatteryOptimizations) {
      item(key = "battery_warning") {
        BatteryOptimizationBanner(onFixClick = onOpenBatterySettings)
      }
    }

    item(key = "global_adjust_bar") {
      GlobalOffsetCard(
        globalOffset = state.settings.globalOffsetMinutes,
        hasAnyPerPrayerOffset = state.settings.perPrayerOffsets.values.any { it != 0 },
        onAdjust = onAdjustGlobalOffset,
        onReset = onResetOffsets,
      )
    }

    if (schedule != null) {
      items(schedule.entries, key = { it.type.key }) { entry ->
        val isNext = nextPrayer == entry.type
        val isExpanded = expandedPrayer == entry.type
        PrayerRowCard(
          entry = entry,
          isNext = isNext,
          isExpanded = isExpanded,
          isEmerald = isEmerald,
          isDark = isDark,
          globalOffset = state.settings.globalOffsetMinutes,
          onToggleExpand = {
            expandedPrayer = if (isExpanded) null else entry.type
          },
          onAdjustOffset = { delta -> onAdjustPrayerOffset(entry.type, delta) },
          onToggleAdhan = { onTogglePrayerAdhan(entry.type) },
        )
      }
    }

    item(key = "bottom_spacer") {
      Spacer(modifier = Modifier.height(10.dp))
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCountdownCard(
  wilayaCode: String,
  wilayaNameAr: String,
  gregorianDateAr: String,
  hijriDateAr: String,
  sourceLabel: String,
  countdownFlow: StateFlow<CountdownInfo?>,
  isEmerald: Boolean,
  isAdhanPlaying: Boolean,
  onOpenWilayas: () -> Unit,
  onOpenQibla: () -> Unit,
  onTestAudio: () -> Unit,
  onStopAudio: () -> Unit,
) {
  val heroBgRes = if (isEmerald) R.drawable.bg_hero_emerald else R.drawable.bg_hero_minimal
  val onHero = Color.White

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(22.dp))
  ) {
    Image(
      painter = painterResource(id = heroBgRes),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.matchParentSize(),
    )

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenWilayas)
            .testTag("select_wilaya_chip")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.LocationOn,
              contentDescription = "تغيير الولاية",
              tint = onHero,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "$wilayaCode - $wilayaNameAr",
              style = MaterialTheme.typography.labelLarge,
              color = onHero,
              maxLines = 1,
              softWrap = false,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Surface(
          color = Color.White.copy(alpha = 0.95f),
          shape = RoundedCornerShape(50),
          shadowElevation = 3.dp,
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenQibla)
            .testTag("quick_qibla_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
          ) {
            Icon(
              painter = painterResource(R.drawable.ic_compass),
              contentDescription = "اتجاه القبلة",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = "القبلة",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              maxLines = 1,
              softWrap = false,
            )
          }
        }

        Surface(
          color = Color.White.copy(alpha = 0.16f),
          shape = RoundedCornerShape(50),
          modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { if (isAdhanPlaying) onStopAudio() else onTestAudio() }
            .testTag("quick_test_adhan_button")
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              painter = painterResource(
                id = if (isAdhanPlaying) R.drawable.ic_stop else R.drawable.ic_adhan_on
              ),
              contentDescription = "صوت المؤذن",
              tint = onHero,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (isAdhanPlaying) "إيقاف الصوت" else "تجربة الأذان",
              style = MaterialTheme.typography.labelMedium,
              color = onHero,
              maxLines = 1,
              softWrap = false,
            )
          }
        }
      }

      Column {
        Text(
          text = hijriDateAr,
          style = MaterialTheme.typography.headlineMedium,
          color = onHero,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = gregorianDateAr,
          style = MaterialTheme.typography.bodyMedium,
          color = onHero.copy(alpha = 0.86f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      LiveCountdownSection(
        countdownFlow = countdownFlow,
        sourceLabel = sourceLabel,
        isEmerald = isEmerald,
        onHero = onHero,
      )
    }
  }
}

@Composable
private fun LiveCountdownSection(
  countdownFlow: StateFlow<CountdownInfo?>,
  sourceLabel: String,
  isEmerald: Boolean,
  onHero: Color,
) {
  val countdown by countdownFlow.collectAsStateWithLifecycle()
  val info = countdown ?: return

  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "الصلاة القادمة: ${info.nextPrayer.labelAr} (${info.nextPrayerTime})",
          style = MaterialTheme.typography.titleMedium,
          color = onHero.copy(alpha = 0.92f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = info.remainingText,
          style = MaterialTheme.typography.displayMedium,
          color = onHero,
          maxLines = 1,
          softWrap = false,
        )
      }

      Surface(
        color = Color.Black.copy(alpha = 0.20f),
        shape = RoundedCornerShape(10.dp),
      ) {
        Text(
          text = sourceLabel.substringBefore(" ("),
          style = MaterialTheme.typography.labelMedium,
          color = onHero,
          maxLines = 1,
          softWrap = false,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
        )
      }
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(6.dp)
        .clip(RoundedCornerShape(50))
        .background(Color.White.copy(alpha = 0.22f)),
      contentAlignment = Alignment.CenterStart,
    ) {
      Box(
        modifier = Modifier
          .fillMaxWidth(info.progress.coerceIn(0.02f, 1f))
          .fillMaxHeight()
          .clip(RoundedCornerShape(50))
          .background(if (isEmerald) GoldContainerLight else Color.White),
      )
    }
  }
}

@Composable
private fun BatteryOptimizationBanner(onFixClick: () -> Unit) {
  val shape = RoundedCornerShape(14.dp)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(StatusWarning.copy(alpha = 0.12f))
      .border(1.dp, StatusWarning.copy(alpha = 0.45f), shape)
      .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Icon(
      painter = painterResource(id = R.drawable.ic_battery),
      contentDescription = "تنبيه حفظ البطارية",
      tint = StatusWarning,
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "حفظ البطارية قد يوقف الأذان",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "استثنِ التطبيق لضمان دقة الأذان في الخلفية.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Button(
      onClick = onFixClick,
      colors = ButtonDefaults.buttonColors(containerColor = StatusWarning),
      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
      modifier = Modifier.testTag("banner_battery_exempt_button"),
    ) {
      Text("استثناء", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
    }
  }
}

@Composable
private fun GlobalOffsetCard(
  globalOffset: Int,
  hasAnyPerPrayerOffset: Boolean,
  onAdjust: (Int) -> Unit,
  onReset: () -> Unit,
) {
  val shape = RoundedCornerShape(14.dp)
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .background(MaterialTheme.colorScheme.surface)
      .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f), shape)
      .padding(horizontal = 12.dp, vertical = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = "تعديل عام للدقائق",
        style = MaterialTheme.typography.titleMedium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        val sign = if (globalOffset > 0) "+$globalOffset" else "$globalOffset"
        Text(
          text = "$sign دقيقة",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          softWrap = false,
        )
        if (globalOffset != 0 || hasAnyPerPrayerOffset) {
          TextButton(
            onClick = onReset,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
            modifier = Modifier.testTag("reset_offsets_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.Refresh,
              contentDescription = "إعادة ضبط",
              modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("صفر", maxLines = 1, softWrap = false)
          }
        }
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      FilledTonalIconButton(
        onClick = { onAdjust(-1) },
        modifier = Modifier
          .size(48.dp)
          .testTag("global_offset_minus"),
      ) {
        Icon(
          painter = painterResource(id = R.drawable.ic_minus),
          contentDescription = "إنقاص دقيقة",
          modifier = Modifier.size(20.dp),
        )
      }
      FilledTonalIconButton(
        onClick = { onAdjust(1) },
        modifier = Modifier
          .size(48.dp)
          .testTag("global_offset_plus"),
      ) {
        Icon(Icons.Filled.Add, contentDescription = "إضافة دقيقة")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerRowCard(
  entry: PrayerEntry,
  isNext: Boolean,
  isExpanded: Boolean,
  isEmerald: Boolean,
  isDark: Boolean,
  globalOffset: Int,
  onToggleExpand: () -> Unit,
  onAdjustOffset: (Int) -> Unit,
  onToggleAdhan: () -> Unit,
) {
  val totalOffset = globalOffset + entry.perPrayerOffset
  val shape = RoundedCornerShape(16.dp)
  val borderColor = if (isNext) {
    MaterialTheme.colorScheme.primary
  } else {
    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
  }

  val nextCardBgRes = when {
    isEmerald && !isDark -> R.drawable.bg_card_next_emerald
    isEmerald && isDark -> R.drawable.bg_card_next_emerald_dark
    !isEmerald && !isDark -> R.drawable.bg_card_next_minimal
    else -> R.drawable.bg_card_next_minimal_dark
  }

  val primaryTextColor = if (isNext) {
    MaterialTheme.colorScheme.onPrimaryContainer
  } else {
    MaterialTheme.colorScheme.onSurface
  }
  val secondaryTextColor = if (isNext) {
    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
  } else {
    MaterialTheme.colorScheme.onSurfaceVariant
  }

  Box(
    modifier = Modifier
      .fillMaxWidth()
      .clip(shape)
      .then(
        if (!isNext) Modifier.background(MaterialTheme.colorScheme.surface)
        else Modifier
      )
      .border(if (isNext) 1.5.dp else 1.dp, borderColor, shape)
      .clickable(onClick = onToggleExpand)
      .testTag("prayer_card_${entry.type.key}"),
  ) {
    if (isNext) {
      Image(
        painter = painterResource(id = nextCardBgRes),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.matchParentSize(),
      )
    }

    Column(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PrayerBadgeIcon(
          type = entry.type,
          tint = if (isNext) MaterialTheme.colorScheme.primary else secondaryTextColor,
        )

        Column(modifier = Modifier.weight(1f)) {
          FlowRow(
            verticalArrangement = Arrangement.Center,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = entry.type.labelAr,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = if (isNext) FontWeight.Bold else FontWeight.SemiBold,
              color = primaryTextColor,
              maxLines = 1,
              softWrap = false,
            )
            if (isNext) {
              Surface(
                color = MaterialTheme.colorScheme.secondary,
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = "القادمة",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSecondary,
                  maxLines = 1,
                  softWrap = false,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp),
                )
              }
            }
          }
          if (totalOffset != 0) {
            val sign = if (totalOffset > 0) "+$totalOffset" else "$totalOffset"
            Text(
              text = "الأصلي ${entry.formattedBaseTime} ($sign د)",
              style = MaterialTheme.typography.bodyMedium,
              color = secondaryTextColor,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }

        Text(
          text = entry.formattedTime,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          color = primaryTextColor,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.padding(horizontal = 6.dp),
        )

        if (entry.type.isAdhanPrayer) {
          IconButton(
            onClick = onToggleAdhan,
            modifier = Modifier
              .size(48.dp)
              .testTag("toggle_adhan_${entry.type.key}"),
          ) {
            Icon(
              painter = painterResource(
                id = if (entry.adhanEnabled) R.drawable.ic_adhan_on else R.drawable.ic_adhan_off
              ),
              contentDescription = if (entry.adhanEnabled) "إيقاف أذان ${entry.type.labelAr}"
              else "تفعيل أذان ${entry.type.labelAr}",
              tint = if (entry.adhanEnabled) MaterialTheme.colorScheme.primary
              else secondaryTextColor.copy(alpha = 0.5f),
              modifier = Modifier.size(22.dp),
            )
          }
        } else {
          Spacer(modifier = Modifier.width(12.dp))
        }
      }

      if (isExpanded) {
        HorizontalDivider(color = borderColor.copy(alpha = 0.35f))
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "تعديل ${entry.type.labelAr}",
            style = MaterialTheme.typography.bodyMedium,
            color = secondaryTextColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
          )
          OutlinedButton(
            onClick = { onAdjustOffset(-1) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.testTag("minus_${entry.type.key}"),
          ) {
            Icon(
              painter = painterResource(id = R.drawable.ic_minus),
              contentDescription = "إنقاص دقيقة من ${entry.type.labelAr}",
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("دقيقة", maxLines = 1, softWrap = false)
          }
          OutlinedButton(
            onClick = { onAdjustOffset(1) },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            modifier = Modifier.testTag("plus_${entry.type.key}"),
          ) {
            Icon(
              imageVector = Icons.Filled.Add,
              contentDescription = "إضافة دقيقة إلى ${entry.type.labelAr}",
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("دقيقة", maxLines = 1, softWrap = false)
          }
        }
      }
    }
  }
}

@Composable
private fun PrayerBadgeIcon(
  type: PrayerType,
  tint: Color,
) {
  if (type == PrayerType.FAJR || type == PrayerType.ISHA) {
    Icon(
      imageVector = Icons.Filled.Star,
      contentDescription = type.labelAr,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
  } else {
    Icon(
      painter = painterResource(id = R.drawable.ic_clock),
      contentDescription = type.labelAr,
      tint = tint,
      modifier = Modifier.size(18.dp),
    )
  }
}
