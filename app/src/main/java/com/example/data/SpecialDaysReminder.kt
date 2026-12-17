package com.example.data

import java.util.Calendar

/** Reminder texts for Friday, Monday/Thursday fasting, and the white days (13-15 Hijri). */
object SpecialDaysReminder {
  fun messagesFor(dayOfWeek: Int, hijriDay: Int): List<String> = buildList {
    if (dayOfWeek == Calendar.FRIDAY) {
      add("اليوم الجمعة: أكثر من الصلاة على النبي صلى الله عليه وسلم.")
    }
    if (dayOfWeek == Calendar.MONDAY) {
      add("اليوم الاثنين: صيام تطوع مستحب.")
    }
    if (dayOfWeek == Calendar.THURSDAY) {
      add("اليوم الخميس: صيام تطوع مستحب.")
    }
    if (hijriDay in 13..15) {
      add("اليوم من الأيام البيض ($hijriDay من الشهر الهجري): صيام مستحب.")
    }
  }
}
