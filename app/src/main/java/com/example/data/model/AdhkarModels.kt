package com.example.data.model

import androidx.compose.runtime.Immutable

enum class AdhkarCategory(val id: String, val titleAr: String) {
  MORNING("morning", "أذكار الصباح"),
  EVENING("evening", "أذكار المساء"),
  AFTER_PRAYER("after_prayer", "أذكار بعد الصلاة"),
  SLEEP("sleep", "أذكار النوم"),
  WAKE("wake", "أذكار الاستيقاظ"),
  OPENING("opening", "دعاء الاستفتاح"),
  DUAS("duas", "أدعية من القرآن والسنة"),
  RULINGS("rulings", "أحكام الصلاة"),
}

@Immutable
data class DhikrItem(
  val id: String,
  val category: AdhkarCategory,
  val textAr: String,
  val repeat: Int = 1,
  val sourceAr: String = "",
  val titleAr: String? = null,
)

@Immutable
data class TasbihState(
  val todayCount: Int = 0,
  val dailyGoal: Int = 100,
)
