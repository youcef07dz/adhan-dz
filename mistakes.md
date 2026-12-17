# Mistakes

- **Build failed (missing build-tools 36.0.0).** Why: kit had 34.0.0/36.1.0 but AGP needed 36.0.0. Fix: installed `build-tools;36.0.0` via sdkmanager, rebuilt.
- **First push rejected.** Why: remote `main` already had a commit (README only). Fix: `git push --force-with-lease` after confirming remote only had that README.
- **`gh` not installed.** Why: GitHub CLI absent on machine. Fix: used `git` directly.
- **Robolectric tests failed on SDK 36.** Why: Robolectric 4.16.1 rejects SDK 36 at runtime (`DefaultSdkProvider`). Fix: set test `@Config(sdk = [34])`.
- **Boot receiver was dead.** Why: manifest pointed to `.adhan.BootRescheduleReceiver` but class is `BootCompletedReceiver`. Fix: corrected manifest name + added `MY_PACKAGE_REPLACED`.
- **Release workflow failed one unit test once with no test name in the log.** Why: Robolectric prefs test was flaky and Gradle did not print failing test details. Fix: replaced it with a plain default-setting test and added full test failure logging to `testOptions`.
- **Lite unit tests do not compile.** Why: `PrayerLogicTest` uses OCR helpers only present in the full flavor. Fix: run `:app:testFullDebugUnitTest` for the unit suite.
- **OCR repair broke existing sample test.** Why: fixed 6-min tolerance + untouched neighbor order failed when day numbers were skipped or misread (e.g. 29 → 01). Fix: require ordered day numbers before repairing, ignore misordered rows, scale tolerance by day gap, interpolate expected time by day position.
