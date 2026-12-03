# Supported Google Photos Versions

## 1. Explicitly Verified Versions

The `Independent media scanner` patch (`patches-1.0.0.mpp`) has been statically and dynamically verified against the following Google Photos releases:

| Version Name | Version Code | Package Name(s) Supported | Target SDK / Min SDK | Supported ABIs | Verification Level |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`7.92.0.977185651`** | `52372370` | `com.google.android.apps.photos`, `app.morphe.android.apps.photos` | `minSdk 24`, `targetSdk 37` | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | Full static DEX analysis, 5-config bytecode patching (`A..E`), APK signing, and runtime validation |
| **`7.96.0.996044120`** | `52514927` | `com.google.android.apps.photos`, `app.morphe.android.apps.photos` | `minSdk 24`, `targetSdk 37` | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | Full static DEX analysis, combined bytecode patching, and fingerprint verification |
| **`7.98.0.1001971222`** | `52589059` | `com.google.android.apps.photos`, `app.morphe.android.apps.photos` | `minSdk 24`, `targetSdk 37` | `arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64` | Upstream `rushiranpise/morphe-patches` target compatibility alignment |
| **Any Compatible `7.x` Version (`version = null`)** | Any | `com.google.android.apps.photos`, `app.morphe.android.apps.photos` | `minSdk 24+` | Universal | Structural & string-anchored fingerprints (`"ContentResolverWrapper"`, `"cannot query without read permission: %s"`, `HomeActivity.onStart`) |

---

## 2. Supported Android Platform Versions

| Android Version | API Level | Discovery & Integration Mechanism | Notes |
| :--- | :--- | :--- | :--- |
| **Android 10 (Q)** | **API 29** | Direct filesystem traversal + SAF DocumentTree + `wtr.n`/`byjh.b` `"_data"` file-path bridge + `wtx.a()` inline `sortOrder LIMIT` | **Primary real-world target** — verified on both Android 10 (API 29) emulator (`sqlite3 3.22.0`) and physical **FYT L6315 UIS7862** head unit (USB external storage video discovery & actual Google Photos cloud backup confirmed PASS) |
| **Android 11–12L (R/S)** | **API 30–32** | Direct filesystem traversal + SAF DocumentTree + Android 11+ `Bundle` queryArgs (`android:query-arg-sql-*`) + `relative_path` support | Supports scoped storage `Bundle` queries and `generation_modified` tracking |
| **Android 13–15+ (T/U/V)** | **API 33–36** | Granular media permissions (`READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO`) + Direct filesystem traversal + SAF DocumentTree + `Bundle` queryArgs | Automatically checks both API 33+ granular media permissions and legacy storage permissions |
