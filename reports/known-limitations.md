# Known Issues, Limitations & System Boundary Analysis

## 1. Known Issues (`v1.0.0-beta.1`)

### 1.1. Main-Page Freeze After Changing Backup Folder Settings
- **Observed Environment**: FYT L6315 UIS7862 (Android 10 / API 29), patched Google Photos with MicroG and `patches-1.0.0.mpp`.
- **Symptom**: After changing backup folder settings (e.g., enabling/disabling device folders for backup) and navigating back to the Google Photos main page, the application UI may freeze / become unresponsive.
- **Workaround**: Remove Google Photos from Android's recent tasks switcher and reopen the application. Normal operation and background backup resume immediately.
- **Root Cause Status**: **Not yet confirmed.** This issue is intentionally left unpatched in `v1.0.0-beta.1` to preserve the verified real-device working baseline for future debugging and trace collection.

---

## 2. App-Level Patch Scope vs. Android System MediaProvider Scope

- **In-Process Scope**: Because a `.mpp` patch bundle modifies only the target application (`com.google.android.apps.photos` / `app.morphe.android.apps.photos`) and runs with standard unprivileged app UID permissions, it **does not** modify or repair Android's system `com.android.providers.media.MediaProvider` database for other third-party apps on the device.
- **Courtesy System Hint**: When new local filesystem files are discovered, `FileSystemAndSafScanner` invokes `MediaScannerConnection.scanFile(context, paths, null, null)` as an asynchronous non-blocking hint to the OS, but Google Photos' discovery, display, folder classification, and backup pipeline operate through `MediaStoreBridge` even if the OS `MediaProvider` completely ignores the hint or has a broken database (as is common on FYT UIS7862 Android 10 head units for removable USB/SD storage or rapid dashcam recordings).

---

## 3. Storage Permissions & Scoped Storage Boundaries

- **Android 10 (API 29 — Primary Target FYT L6315 UIS7862 Head Unit)**:
  - Google Photos declares `android:requestLegacyExternalStorage="true"`. With standard `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` granted, `FileSystemAndSafScanner` directly traverses `/storage/emulated/0/{DCIM,Pictures,Movies}`, secondary SD/USB volumes discovered via `StorageManager.getStorageVolumes()` and standard mount points (`/storage/sdcard1`, `/storage/usb0`, `/storage/usb1`, `/storage/usbotg`), plus any custom roots configured via `SharedPreferences`, `/storage/emulated/0/DCIM/.morphe_scanner_roots.txt`, or `app.morphe.gphotos.ACTION_RESCAN` broadcast intents.
  - Neither root access nor `MANAGE_EXTERNAL_STORAGE` is required on Android 10.
- **Android 11+ (API 30+ Scoped Storage)**:
  - Standard runtime permissions (`READ_EXTERNAL_STORAGE` on API 30–32, `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` on API 33+) allow direct `File.listFiles()` and `FileInputStream` access to media files in shared storage when the OS MediaProvider FUSE daemon is healthy.
  - If an Android 11+ ROM's FUSE daemon hides unindexed files from `File.listFiles()`, users must either grant the optional `MANAGE_EXTERNAL_STORAGE` (All Files Access) permission or authorize directories via persisted SAF DocumentTree URIs (`ContentResolver.getPersistedUriPermissions()` or `am broadcast -a app.morphe.gphotos.ACTION_RESCAN --es add_saf_uri "<tree_uri>"`).

---

## 4. Physical-Device vs. Automated Emulator Verification Boundary

- **Physical Device (User-Confirmed)**: Tested on **FYT L6315 UIS7862 (Android 10 / API 29)** with existing patched Google Photos + MicroG — **USB external storage video discovery: PASS** and **actual Google Photos cloud backup of USB video files: PASS**.
- **Automated Emulator & CI Tests**: Run without personal credentials or user media (synthetic media only); automated suites verify compilation, patching, coexistence, discovery, `media_store_extension` SHA-1 fingerprinting, `local_media` ingestion, and upload preprocessor paths, but never transmit personal files or sign into cloud accounts.
