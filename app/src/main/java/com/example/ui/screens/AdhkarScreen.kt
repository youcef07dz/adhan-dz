package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AdhkarCatalog
import com.example.data.model.AdhkarCategory
import com.example.data.model.DhikrItem
import com.example.ui.MainUiState
import com.example.ui.theme.AmiriFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdhkarScreen(
  state: MainUiState,
  onToggleFavorite: (String) -> Unit,
  onIncrementTasbih: () -> Unit,
  onResetTasbih: () -> Unit,
  onSetTasbihGoal: (Int) -> Unit,
  onSetReminderEnabled: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedCategory by rememberSaveable { mutableStateOf(AdhkarCategory.MORNING) }
  var showFavoritesOnly by rememberSaveable { mutableStateOf(false) }
  var showTasbih by rememberSaveable { mutableStateOf(false) }

  val displayedItems = if (showFavoritesOnly) {
    AdhkarCatalog.all.filter { it.id in state.favoriteAdhkarIds }
  } else {
    AdhkarCatalog.byCategory(selectedCategory)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(14.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item(key = "adhkar_reminder") {
      SettingsLikeCard {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("تذكير تلقائي بالأذكار", style = MaterialTheme.typography.titleMedium)
            Text(
              "إشعار بأذكار الصباح بعد الفجر، وأذكار المساء بعد العصر.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = state.adhkarReminderEnabled,
            onCheckedChange = onSetReminderEnabled,
            modifier = Modifier.testTag("switch_adhkar_reminder"),
          )
        }
      }
    }

    item(key = "tasbih_card") {
      TasbihCard(
        state = state,
        expanded = showTasbih,
        onToggleExpanded = { showTasbih = !showTasbih },
        onIncrement = onIncrementTasbih,
        onReset = onResetTasbih,
        onSetGoal = onSetTasbihGoal,
      )
    }

    item(key = "adhkar_categories") {
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        AdhkarCategory.entries.forEach { category ->
          FilterChip(
            selected = !showFavoritesOnly && selectedCategory == category,
            onClick = {
              showFavoritesOnly = false
              selectedCategory = category
            },
            label = { Text(category.titleAr) },
            modifier = Modifier.testTag("adhkar_category_${category.id}"),
          )
        }
        FilterChip(
          selected = showFavoritesOnly,
          onClick = { showFavoritesOnly = !showFavoritesOnly },
          label = { Text("المفضلة (${state.favoriteAdhkarIds.size})") },
          modifier = Modifier.testTag("adhkar_category_favorites"),
        )
      }
    }

    if (displayedItems.isEmpty()) {
      item(key = "empty_state") {
        Text(
          text = if (showFavoritesOnly) "لا توجد أذكار في المفضلة بعد. اضغط النجمة لإضافة أي ذكر هنا."
          else "لا توجد عناصر في هذا القسم.",
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
        )
      }
    } else {
      items(displayedItems, key = { it.id }) { item ->
        DhikrCard(
          item = item,
          isFavorite = item.id in state.favoriteAdhkarIds,
          onToggleFavorite = { onToggleFavorite(item.id) },
        )
      }
    }

    item(key = "adhkar_bottom_spacer") { Spacer(modifier = Modifier.height(10.dp)) }
  }
}

@Composable
private fun SettingsLikeCard(content: @Composable () -> Unit) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      content()
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TasbihCard(
  state: MainUiState,
  expanded: Boolean,
  onToggleExpanded: () -> Unit,
  onIncrement: () -> Unit,
  onReset: () -> Unit,
  onSetGoal: (Int) -> Unit,
) {
  val haptics = LocalHapticFeedback.current
  val tasbih = state.tasbih
  val progress = (tasbih.todayCount.toFloat() / tasbih.dailyGoal.coerceAtLeast(1)).coerceIn(0f, 1f)

  SettingsLikeCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text("المسبحة الإلكترونية", style = MaterialTheme.typography.titleMedium)
        Text(
          "اليوم: ${tasbih.todayCount} / ${tasbih.dailyGoal}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      TextButton(onClick = onToggleExpanded, modifier = Modifier.testTag("tasbih_toggle")) {
        Text(if (expanded) "إخفاء" else "افتح")
      }
    }

    LinearProgressIndicator(
      progress = { progress },
      modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
    )

    if (expanded) {
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
          modifier = Modifier
            .size(150.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable {
              haptics.performHapticFeedback(HapticFeedbackType.LongPress)
              onIncrement()
            }
            .testTag("tasbih_count_button"),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = "${tasbih.todayCount}",
              style = MaterialTheme.typography.displayMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "اضغط للتسبيح",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
      }

      Text("الهدف اليومي", style = MaterialTheme.typography.titleMedium)
      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        listOf(33, 100, 300, 1000).forEach { goal ->
          FilterChip(
            selected = tasbih.dailyGoal == goal,
            onClick = { onSetGoal(goal) },
            label = { Text("$goal") },
            modifier = Modifier.testTag("tasbih_goal_$goal"),
          )
        }
      }

      OutlinedButton(
        onClick = onReset,
        modifier = Modifier.fillMaxWidth().testTag("tasbih_reset_button"),
      ) {
        Icon(imageVector = Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text("إعادة تعيين عداد اليوم")
      }
      Text(
        text = if (tasbih.todayCount >= tasbih.dailyGoal) "أتممت هدف اليوم، تقبل الله."
        else "يتصفر العداد تلقائيا كل يوم جديد.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun DhikrCard(
  item: DhikrItem,
  isFavorite: Boolean,
  onToggleFavorite: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().testTag("dhikr_card_${item.id}"),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 12.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Column(modifier = Modifier.weight(1f)) {
          item.titleAr?.let { title ->
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
          }
          if (item.repeat > 1) {
            Text(
              text = "التكرار: ${item.repeat} مرات",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
        IconButton(
          onClick = onToggleFavorite,
          modifier = Modifier.size(48.dp).testTag("favorite_${item.id}"),
        ) {
          Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = if (isFavorite) "إزالة من المفضلة" else "إضافة إلى المفضلة",
            tint = if (isFavorite) MaterialTheme.colorScheme.secondary
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
          )
        }
      }

      Text(
        text = item.textAr,
        fontFamily = AmiriFontFamily,
        fontSize = 20.sp,
        lineHeight = 34.sp,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(end = 8.dp, top = 4.dp),
      )

      if (item.sourceAr.isNotBlank()) {
        Text(
          text = item.sourceAr,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 6.dp, end = 8.dp),
        )
      }
    }
  }
}
