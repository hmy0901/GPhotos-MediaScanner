# GPhotos-MediaScanner

**[English](README.md)** | **[繁體中文](README.zh-TW.md)**

An independent local media scanner patch bundle (`.mpp`, compatible with Morphe) for **Google Photos** (`com.google.android.apps.photos` / `app.morphe.android.apps.photos`).

`GPhotos-MediaScanner` enables Google Photos to discover, display, classify, and back up locally accessible photos and videos—including files on USB external storage, SD cards, and dashcam directories—even when Android's native `MediaStore` database is empty, incomplete, stale, or not indexing those files.

> **Pre-Release (`v1.0.0-beta.1`)**: Real-device validated on a **FYT L6315 UIS7862 (Android 10 / API 29)** automotive head unit with patched Google Photos and MicroG—including verified USB external storage video discovery and actual Google Photos cloud backup. See [Known Issues](#known-issues) before installing.

> **Independence & Attribution Notice**: `GPhotos-MediaScanner` is an independent open-source project licensed under **GPLv3**. It is **not** affiliated with, endorsed by, or authored by Google LLC or the Morphe project. References to Morphe are solely descriptive for patch-bundle compatibility in compliance with [`NOTICE`](NOTICE) (GPLv3 Section 7c). See [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).

---

## Key Capabilities

- **Independent Filesystem & SAF Discovery**: Traverses `DCIM`, `Pictures`, `Movies`, secondary/USB/SD storage volumes (`StorageManager` + FYT UIS7862 paths `/storage/sdcard1`, `/storage/usb0`, `/storage/usb1`, `/storage/usbotg`), app external media directories, user-configured scan roots, and Storage Access Framework (SAF) persisted document trees.
- **Broad Media Format & Bounded-Memory Metadata Support**: Parses JPEG, PNG, WebP, HEIC/HEIF, GIF, BMP, DNG, AVIF, MP4, M4V, MOV, 3GP, MKV, WebM, and AVI headers/EXIF/ISO BMFF `moov`/`tkhd` atoms in `O(1)` memory without loading large videos into RAM.
- **Persistent Private SQLite MediaStore Mirror (`morphe_gphotos_media_scanner.db`)**: Mirrors Android's `MediaStore.Files` schema (fully compatible with Android 10's SQLite 3.22.0 and newer), supporting `COUNT(*)`, `MAX(...)`, `IN (...)`, row-value keyset pagination `(date_modified, _id) <= (?, ?)`, `generation_modified > ?`, Android 10 inline `sortOrder LIMIT`, and Android 11+ `Bundle` queryArgs.
- **Direct Google Photos Pipeline Integration**: Hooks `ContentResolverWrapper` (`Lwba;` / `Lwtr;`), `HomeActivity.onStart()`, the global media read permission helper (`Lapzp;` / `Larek;`), and redirects `ContentResolver` media query/stream/descriptor/MIME calls to `MediaStoreBridge`. Google Photos' own `AllPhotosScanConsumer`, `MediaStoreExtensionImpl` (`dedup_key`), `local_media`, `UploadUtils`, and backup queue process scanner-discovered files natively.
- **Zero-Conflict Coexistence**: Uses an isolated extension archive (`extensions/gphotos-mediascanner.mpe`) and namespace (`app.morphe.extension.gphotos.mediascanner`), verified with `0` hook or class collisions across all 5 patch combinations (`A`–`E`) alongside [`rushiranpise/morphe-patches`](https://github.com/rushiranpise/morphe-patches) (`Fix DCIM folder classification`, `Enable DCIM folders backup control`, `GmsCore support`, `Spoof features`, `Change package name`, `AMOLED dark theme`, `Custom branding`).

---

## Validation Summary (`v1.0.0-beta.1`)

| Validation Stage | Status | Verified Environment / Evidence |
| :--- | :---: | :--- |
| **Compile & Bundle Verification** | **PASS** | `release/patches-1.0.0.mpp` (`743,153` bytes, SHA-256 `1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e`) |
| **Bytecode Patching & 5-Config Matrix (`A`–`E`)** | **PASS** | Google Photos `v7.92.0.977185651` & `v7.96.0.996044120`; `0` conflicts with `rushiranpise/morphe-patches v1.23.1` in both execution orders |
| **Automated Validation Suite** | **PASS** | `19/19` scenarios passed (`IndependentMediaScannerValidationTest`) |
| **Live Emulator — Android 10 (API 29, SQLite 3.22.0)** | **PASS** | Empty native `MediaStore` -> `4/4` files discovered (`217 ms`), SHA-1 `dedup_key` computed, `local_media`/`media` populated, side-by-side with stock Google Photos, live add/rename/delete verified, `0` crashes |
| **Live Emulator — Android 15 (API 35)** | **PASS** | Empty native `MediaStore` -> `4/4` files discovered (`578 ms`), `DCIM/Camera` vs `DCIM/Dashcam` classification preserved, `0` crashes |
| **Physical Device — FYT L6315 UIS7862 (Android 10 / API 29)** | **PASS** | Existing patched Google Photos + MicroG: **USB external storage video discovery: PASS**; **actual Google Photos cloud backup of USB video files: PASS** |

---

## Known Issues

### Main-Page Freeze After Changing Backup Folder Settings
- **Symptom**: After changing backup folder settings and returning to the Google Photos main page, the application may freeze / stop responding.
- **Workaround**: Remove Google Photos from Android's recent tasks list and reopen it. Normal operation is restored immediately.
- **Status**: Root cause is **not yet confirmed**. This issue is intentionally not fixed in `v1.0.0-beta.1` in order to preserve the verified real-device working baseline for future debugging. See the tracked GitHub Issue and [`reports/known-limitations.md`](reports/known-limitations.md).

---

## Quick Start & Installation

> **Important**: No proprietary Google Photos APKs, private signing keys, or MicroG binaries are redistributed in this repository. Obtain your Google Photos APK from a legitimate source and patch it locally.

1. Download **`patches-1.0.0.mpp`** and **`SHA256SUMS.txt`** from the [`v1.0.0-beta.1` GitHub Pre-Release](../../releases/tag/v1.0.0-beta.1) (or `release/` in this repository) and verify its SHA-256:
   ```text
   1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e  patches-1.0.0.mpp
   ```
2. Load `patches-1.0.0.mpp` in **Morphe Manager** (or Morphe Patcher CLI), optionally alongside [`rushiranpise/morphe-patches`](https://github.com/rushiranpise/morphe-patches).
3. Select a supported Google Photos APK (`com.google.android.apps.photos` or already-patched `app.morphe.android.apps.photos`), enable **`Independent media scanner`**, patch, and install.
4. Grant standard Storage permission (`READ_EXTERNAL_STORAGE` on Android 10; `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` on Android 13+; optional All Files Access or SAF tree grant on Android 11+ if FUSE hides unindexed files).
5. For non-root renamed installations (`app.morphe.android.apps.photos`), install MicroG / GmsCore (`app.revanced.android.gms`) for Google account sign-in and cloud backup.

For full step-by-step instructions, custom scan roots (`/sdcard/DCIM/.morphe_scanner_roots.txt`), and ADB manual rescan commands:
- **English Installation Guide**: [`docs/installation.md`](docs/installation.md)
- **繁體中文安裝與使用指南**: [`docs/installation-zh-TW.md`](docs/installation-zh-TW.md)

---

## Supported Versions & Requirements

- **Android Versions**: Android 10 (API 29, primary target including FYT L6315 UIS7862 head units) through Android 15+ (API 35+).
- **Verified Google Photos APKs**: `7.92.0.977185651` (`52372370`), `7.96.0.996044120` (`52514927`), target alignment `7.98.0.1001971222` (`52589059`), plus version-agnostic structural fingerprints (`version = null`).
- **Root Required?**: **No** (runs under standard unprivileged app UID).
- **Special `MANAGE_EXTERNAL_STORAGE` Required on Android 10?**: **No** (`requestLegacyExternalStorage=true` + standard storage permission is sufficient on Android 10).
- **Safe Alongside Stock Google Photos?**: **Yes**, when patched with `GmsCore support` / `Change package name` (`app.morphe.android.apps.photos`), all 17 content provider authorities are isolated and stock `com.google.android.apps.photos` remains untouched.

See [`docs/supported-versions.md`](docs/supported-versions.md) and [`docs/patch-compatibility.md`](docs/patch-compatibility.md).

---

## Building from Source

```powershell
# Windows PowerShell
.\gradlew.bat buildAndroid --no-daemon
```

```bash
# Linux / macOS
./gradlew buildAndroid --no-daemon
```

> **Note for `v1.0.0-beta.1`**: The prebuilt `release/patches-1.0.0.mpp` in this repository is the exact physical-device-tested artifact (`SHA-256: 1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e`) and is preserved unmodified.

---

## Documentation & Verification Reports

- **Documentation**:
  - [`docs/installation.md`](docs/installation.md) — English installation & configuration guide
  - [`docs/installation-zh-TW.md`](docs/installation-zh-TW.md) — 繁體中文安裝與使用指南
  - [`docs/supported-versions.md`](docs/supported-versions.md) — Supported Google Photos & Android versions
  - [`docs/patch-compatibility.md`](docs/patch-compatibility.md) — Zero-conflict coexistence guide
  - [`docs/troubleshooting.md`](docs/troubleshooting.md) — Troubleshooting & known-issue workarounds
  - [`docs/upgrade-procedure.md`](docs/upgrade-procedure.md) — Safe in-place upgrade procedure
  - [`CHANGELOG.md`](CHANGELOG.md) — Release history
- **Technical & Validation Reports**:
  - [`reports/android10-readiness-audit.md`](reports/android10-readiness-audit.md) — Final Android 10 (API 29) readiness audit
  - [`reports/runtime-results.md`](reports/runtime-results.md) — Physical device + API 29 & API 35 emulator validation evidence
  - [`reports/known-limitations.md`](reports/known-limitations.md) — Known issues & system boundary analysis
  - [`reports/compatibility-matrix.md`](reports/compatibility-matrix.md) — 5-configuration (`A`–`E`) coexistence matrix
  - [`reports/hook-collision-analysis.md`](reports/hook-collision-analysis.md) — Bytecode & namespace collision analysis
  - [`reports/fingerprint-verification.md`](reports/fingerprint-verification.md) — Verified DEX fingerprint catalog
  - [`reports/apk-analysis.md`](reports/apk-analysis.md) — Google Photos local-media & backup pipeline analysis
  - [`reports/regression-results.md`](reports/regression-results.md) — 19-scenario automated validation results
  - [`reports/build-results.md`](reports/build-results.md) — Build & `.mpp` bundle verification
  - [`reports/compatibility-manifest.json`](reports/compatibility-manifest.json) — Machine-readable compatibility manifest

---

## License & Upstream Attribution

- Licensed under the **GNU General Public License v3.0 (GPLv3)** — see [`LICENSE`](LICENSE).
- Morphe Project Name & Origin Notices preserved verbatim in [`NOTICE`](NOTICE).
- Full upstream attribution, commit hashes, and third-party license audit documented in [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md).
