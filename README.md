<div dir="rtl" align="center">

<img src="docs/screenshots/icon.png" alt="أذان الجزائر" width="120" />

# أذان الجزائر

تطبيق أندرويد بسيط لمواقيت الصلاة والأذان في ولايات الجزائر الـ 69 — يعمل بدون إنترنت بعد أول تشغيل.

<p>
  <img src="https://img.shields.io/badge/Android-7.0%2B-0D5C46?style=for-the-badge&logo=android&logoColor=white" alt="Android 7.0+" />
  <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-1F3B5C?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/الولايات-69-C59234?style=for-the-badge" alt="69 ولاية" />
</p>

<br />

<a href="https://github.com/youcef07dz/adhan-dz/raw/main/apk/AdhanAlgeria.apk">
  <img src="https://img.shields.io/badge/⬇_تحميل_التطبيق-APK-0D5C46?style=for-the-badge&logo=android&logoColor=white" alt="تحميل APK" height="50" />
</a>

<br />
<sub>حجم الملف ~12 ميغابايت · Android 7.0+ (API 24)</sub>

</div>

---

<div dir="rtl">

## المميزات

- **مواقيت دقيقة لكل ولايات الجزائر (69 ولاية)** مع اختيار الولاية يدوياً.
- **3 مصادر للمواقيت**: وزارة الشؤون الدينية (محلي)، حساب فلكي محلي، أو Aladhan كخيار احتياطي.
- **يعمل بدون إنترنت**: تُحفظ المواقيت وتُجدول التنبيهات محلياً بعد أول جلب.
- **أذان وتنبيهات دقيقة** في الخلفية (AlarmManager) مع إمكانية إيقاف الصوت من الإشعار.
- **مسح جدول المواقيت (OCR)**: التقط صورة لجدول المواقيت في mosque/import ليُستخرج تلقائياً (ML Kit، على الجهاز).
- **تعديل يدوي لكل صلاة** (± دقائق) مع دعم صيغة 12/24 ساعة.
- **واجهة عربية** بسيطة وواضحة.

## لقطات الشاشة

<div align="center">

| الشاشة الرئيسية | ماسح المواقيت | الإعدادات |
| :---: | :---: | :---: |
| <img src="docs/screenshots/home.jpg" alt="الرئيسية" width="240" /> | <img src="docs/screenshots/scanner.jpg" alt="الماسح" width="240" /> | <img src="docs/screenshots/settings.jpg" alt="الإعدادات" width="240" /> |

</div>

## التثبيت

1. اضغط زر **تحميل التطبيق (APK)** بالأعلى.
2. افتح الملف على هاتفك واسمح بالتثبيت من المصدر عند الحاجة.
3. افتح التطبيق، اختر **ولايتك**، ثم فعّل **تنبيه الأذان** من الإعدادات ومنح إذن الإشعارات.

> ملاحظة: على بعض أجهزة شاومي/سامسونغ قد يلزم تعطيل تحسين البطارية للتطبيق لضمان دقة الأذان في الخلفية.

## بناء المشروع محلياً

المشروع مبني بـ Kotlin + Jetpack Compose (Gradle). للتجميع محلياً ستحتاج JDK 17 و Android SDK (منصّة 36):

```bash
./gradlew :app:assembleDebug
```

الناتج: `app/build/outputs/apk/debug/app-debug.apk`

</div>
