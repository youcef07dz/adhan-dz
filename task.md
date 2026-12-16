# Task

## Goal
Ship Adhan Algeria as two release APKs: full (with bundled OCR scanner) and lite (no OCR).

## Done
- Added product flavors (`full`/`lite`, `ocr` dimension). Full: `HAS_OCR=true` + bundled ML Kit text recognition. Lite: no ML Kit, no scanner tab (`app/src/lite` stubs).
- Playback/scanner state made explicit (`AdhanPlaybackState`, `ScanState`); scanner UI gated by `BuildConfig.HAS_OCR`.
- Added `build.cmd`, `clean.cmd`, `release.cmd`; CI workflow builds/publishes full+lite release APKs.
- Fixed “full has no OCR / too small”: switched to bundled `com.google.mlkit:text-recognition` and removed `com.google.mlkit.vision.DEPENDENCIES` meta-data.
- Rebuilt signed releases (local test keystore). Fresh APKs: `apk/AdhanAlgeria-full.apk` (~43.5 MB, contains bundled ML Kit models/native libs) and `apk/AdhanAlgeria-lite.apk` (~2.5 MB, no ML Kit).

## Next
- Sanity-check on device: full shows scanner and OCR works offline; lite has no scanner tab; adhan play/stop follows real playback.
- Replace local test keystore (`my-upload-key.jks`, ignored) with real Play upload key + CI secrets.
