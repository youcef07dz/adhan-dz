# Task

## Goal
Release **2.0.0** of Adhan Algeria: a complete offline daily companion (adhkar, tasbih, qibla, reminders, elderly mode) that stays light, reliable, and simple to extend.

## Done
- Version bumped to 2.0.0 (`versionCode = 2`) in `build.gradle.kts` and `update.json`.
- Phase 1 — Adhkar & Tasbih: new الأذكار tab (morning, evening, after prayer, sleep, wake, opening supplication, Quran/Sunnah duas, prayer rulings as text cards), favorites, electronic tasbih with daily goal + daily reset, opt-in morning/evening reminder (after Fajr / after Asr).
- Phase 2 — Adhan polish: stop adhan by flip / power / volume keys (setting), silent vibration + notification when adhan sound is disabled for a prayer (setting), fixed boot receiver class name in manifest.
- Phase 3 — Qibla: compass screen from current wilaya to Kaaba (verified coordinates 21.422487, 39.826206; Algiers ≈105°), magnetic declination correction.
- Phase 4 — Export & special days: monthly CSV export via share sheet; opt-in daily reminder for Friday salawat, Monday/Thursday fasting, white days (13–15 Hijri).
- Phase 5 (partial) — Elderly mode: big-font toggle in settings; screen reader labels on new controls.
- Fixed lite update-check version comparison, garbled OCR Arabic messages, Robolectric test config.
- OCR dark-row repair: fills a missing middle day and repairs outlier/missing times using previous+next row average (interpolated when day numbers are known); marks rows as estimated in label and OCR note.
- Unit tests: adhkar catalog/store, qibla bearings for all 69 wilayas, CSV export, special days, hijri day, OCR dark-row repair.

## Plan (from points.txt)
### Phase 1 — Adhkar & Tasbih (items 1, 4, 12–19) ✅
### Phase 2 — Adhan polish (items 2, 5, 6, 7, 8) ✅ (basic; device-check still needed)
### Phase 3 — Qibla compass for Algeria (item 3) ✅
### Phase 4 — Schedule export & special days (items 11, 21, 22, 23) ✅
### Phase 5 — Accessibility, languages, radio (items 9, 10, 20, 24)
- [x] Elderly mode (large font) + content descriptions.
- [ ] Full accessibility audit on device.
- [ ] Languages: Arabic first, then Amazigh, French, English.
- [ ] Quran radio streams.

## Next
- Device-check: OCR dark/shaded table scan, adhkar tab + tasbih, qibla compass calibration, flip/volume/power stop, silent reminder, adhkar + special-days reminders, elderly mode layouts, CSV export.
- Build release APKs (`release.cmd`) and refresh `update.json` sha256 hashes + README.
- Then Phase 5: translations + Quran radio.
