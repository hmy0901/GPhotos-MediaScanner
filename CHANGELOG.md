# Changelog

All notable changes to **GPhotos-MediaScanner** are documented in this file.

## [v1.0.0-beta.1] - 2026-12-03

### Release Artifact (Preserved Tested Baseline)
- **File**: `patches-1.0.0.mpp` (`743,153` bytes)
- **SHA-256**: `1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e`
- **Release Type**: Public Pre-Release

### Added
- **Independent Media Scanner Extension** (`extensions/gphotos-mediascanner.mpe`, namespace `app.morphe.extension.gphotos.mediascanner`):
  - Direct filesystem traversal across primary storage (`DCIM`, `Pictures`, `Movies`), secondary/USB/SD volumes via `StorageManager` and FYT UIS7862 mount points (`/storage/sdcard1`, `/storage/usb0`, `/storage/usb1`, `/storage/usbotg`), app external media directories, custom scan roots (`/sdcard/DCIM/.morphe_scanner_roots.txt` and `SharedPreferences`), and persisted Storage Access Framework (SAF) DocumentTree URIs.
  - Bounded-memory (`O(1)`) pure-Java metadata extraction (JPEG EXIF/SOF, PNG IHDR, WebP VP8/VP8L/VP8X, HEIC/HEIF `ispe`/`irot`, GIF, BMP, TIFF/DNG, random-access MP4/MOV `moov`/`mvhd`/`tkhd`) with Android framework fallbacks and 64-bit FNV-1a content identity hashing for rename/move `_id` preservation.
  - Persistent private SQLite `MediaStore.Files` mirror (`morphe_gphotos_media_scanner.db`) compatible with Android 10's SQLite 3.22.0 and newer, supporting full SQL queries, keyset pagination `(date_modified, _id) <= (?, ?)`, `generation_modified` incremental updates, Android 10 inline `sortOrder LIMIT`, and Android 11+ `Bundle` queryArgs.
  - Runtime `MediaStoreBridge` intercepting `ContentResolver` media queries, stream/descriptor openers (`openInputStream`, `openFileDescriptor`, `openAssetFileDescriptor`), `getType`, and media read permission checks, plus background periodic scanning and `app.morphe.gphotos.ACTION_RESCAN` broadcast support.
- **Bytecode & Resource Patch** (`IndependentMediaScannerPatch`):
  - Supports both `com.google.android.apps.photos` and `app.morphe.android.apps.photos` across verified Google Photos versions (`7.92.0.977185651`, `7.96.0.996044120`, target alignment `7.98.0.1001971222`, and version-agnostic `null`).
  - Zero-conflict coexistence with all Google Photos patches from `rushiranpise/morphe-patches v1.23.1` (verified across Configurations `A`–`E` in both execution orders).
  - Idempotently ensures optional `android.permission.MANAGE_EXTERNAL_STORAGE` in `AndroidManifest.xml` for Android 11–15+ FUSE compatibility while requiring only standard storage permissions on Android 10.
- **Validation & Documentation**:
  - 19-scenario automated JUnit 5 validation suite (`IndependentMediaScannerValidationTest`).
  - Live emulator verification on Android 10 (API 29, `sqlite3 3.22.0`) and Android 15 (API 35) with empty native `MediaStore`.
  - User-confirmed physical-device validation on **FYT L6315 UIS7862 (Android 10 / API 29)** with patched Google Photos + MicroG: **USB external storage video discovery (PASS)** and **actual Google Photos cloud backup of USB video files (PASS)**.
  - Complete English and Traditional Chinese documentation, technical reports, license notices (`LICENSE`, `NOTICE`, `THIRD_PARTY_NOTICES.md`), and GitHub Actions CI workflow.

### Known Issues
- **Main-page freeze after changing backup folder settings**: After modifying backup folder settings and navigating back to the Google Photos main page, the app may freeze. Removing Google Photos from recent tasks and reopening it restores normal operation. Root cause is not yet confirmed and is intentionally left unfixed in `v1.0.0-beta.1` to preserve the verified real-device working baseline.
