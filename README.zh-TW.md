# GPhotos-MediaScanner

**[English](README.md)** | **[繁體中文](README.zh-TW.md)**

一個專為 **Google 相簿**（`com.google.android.apps.photos` / `app.morphe.android.apps.photos`）設計的獨立本機媒體掃描器修補程式套件（`.mpp`，相容於 Morphe）。

`GPhotos-MediaScanner` 讓 Google 相簿即使在 Android 原生 `MediaStore` 資料庫為空白、不完整、過時或未索引特定目錄的情況下，仍可直接探索、顯示、分類並備份本機與外接儲存空間（例如 USB 隨身碟、SD 卡、行車記錄器資料夾）中的相片與影片。

> **搶先測試版 (`v1.0.0-beta.1`)**：已完成 **FYT L6315 UIS7862（Android 10 / API 29）** 實體車機驗證（搭配既有修補版 Google 相簿與 MicroG），確認 **USB 外接儲存空間影片探索：PASS** 且 **Google 相簿實際雲端備份 USB 影片：PASS**。安裝前請先參閱[已知問題](#已知問題)。

> **獨立專案與授權聲明**：`GPhotos-MediaScanner` 為採用 **GPLv3** 授權的獨立開源專案，與 Google LLC 及 Morphe 專案無隸屬、背書或官方作者關係。文中提及 Morphe 僅作為相容性描述之用，並完整遵循 [`NOTICE`](NOTICE)（GPLv3 第 7c 條）。完整上游授權與出處請參閱 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。

---

## 核心功能

- **獨立檔案系統與 SAF 探索**：自動掃描 `DCIM`、`Pictures`、`Movies`、次要／USB／SD 外接磁碟區（透過 `StorageManager` 與 FYT UIS7862 常見路徑 `/storage/sdcard1`、`/storage/usb0`、`/storage/usb1`、`/storage/usbotg`）、應用程式外部媒體目錄、使用者自訂掃描路徑，以及 Storage Access Framework（SAF）已授權的目錄樹。
- **廣泛媒體格式與固定記憶體中繼資料解析**：支援 JPEG、PNG、WebP、HEIC/HEIF、GIF、BMP、DNG、AVIF、MP4、M4V、MOV、3GP、MKV、WebM、AVI，並以 `O(1)` 記憶體直接解析標頭、EXIF 與 ISO BMFF `moov`/`tkhd` 區塊，不會因大型影片耗盡記憶體。
- **私有持久化 SQLite `MediaStore` 鏡像（`morphe_gphotos_media_scanner.db`）**：完整對應 Android `MediaStore.Files` 資料表結構（完全相容 Android 10 內建的 SQLite 3.22.0 與更新版本），支援 `COUNT(*)`、`MAX(...)`、`IN (...)`、鍵集分頁 `(date_modified, _id) <= (?, ?)`、`generation_modified > ?`、Android 10 `sortOrder LIMIT` 與 Android 11+ `Bundle` 查詢參數。
- **原生整合 Google 相簿管線**：掛鉤 `ContentResolverWrapper`（`Lwba;` / `Lwtr;`）、`HomeActivity.onStart()`、全域媒體讀取權限檢查（`Lapzp;` / `Larek;`），並將 `ContentResolver` 媒體查詢／串流／描述符／MIME 呼叫導向 `MediaStoreBridge`，讓 Google 相簿內建的 `AllPhotosScanConsumer`、`MediaStoreExtensionImpl`（`dedup_key`）、`local_media`、`UploadUtils` 與雲端備份佇列直接處理掃描到的檔案。
- **與既有修補程式零衝突共存**：採用獨立擴充套件封存檔（`extensions/gphotos-mediascanner.mpe`）與套件命名空間（`app.morphe.extension.gphotos.mediascanner`），已通過與 [`rushiranpise/morphe-patches`](https://github.com/rushiranpise/morphe-patches)（`Fix DCIM folder classification`、`Enable DCIM folders backup control`、`GmsCore support`、`Spoof features`、`Change package name`、`AMOLED dark theme`、`Custom branding`）全部 5 種組合（`A`–`E`，含雙向套用順序）的零衝突測試。

---

## 驗證結果總覽（`v1.0.0-beta.1`）

| 驗證階段 | 狀態 | 驗證環境與證據 |
| :--- | :---: | :--- |
| **編譯與封裝驗證** | **PASS** | `release/patches-1.0.0.mpp`（`743,153` bytes，SHA-256 `1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e`） |
| **位元組碼修補與 5 組合相容矩陣（`A`–`E`）** | **PASS** | Google 相簿 `v7.92.0.977185651` 與 `v7.96.0.996044120`；與 `rushiranpise/morphe-patches v1.23.1` 雙向套用皆 `0` 衝突 |
| **自動化驗證測試套件** | **PASS** | `19/19` 測試情境全數通過（`IndependentMediaScannerValidationTest`） |
| **實機模擬器 — Android 10（API 29，SQLite 3.22.0）** | **PASS** | 原生 `MediaStore` 為空時 `217 ms` 掃描全部 4 檔、產生 20-byte SHA-1 `dedup_key`、寫入 `local_media`/`media`、與原廠 Google 相簿並存無衝突、即時新增／更名／刪除全數通過、`0` 閃退 |
| **實機模擬器 — Android 15（API 35）** | **PASS** | 原生 `MediaStore` 為空時 `578 ms` 掃描全部 4 檔、`DCIM/Camera` 與 `DCIM/Dashcam` 分類正確、`0` 閃退 |
| **實體裝置 — FYT L6315 UIS7862（Android 10 / API 29）** | **PASS** | 搭配既有修補版 Google 相簿與 MicroG：**USB 外接儲存空間影片探索：PASS**；**USB 影片實際雲端備份至 Google 相簿：PASS** |

---

## 已知問題

### 變更備份資料夾設定後返回主畫面可能凍結
- **現象**：在 Google 相簿中更改備份資料夾設定，並返回 Google 相簿主畫面後，應用程式畫面可能會凍結／無回應。
- **暫時排除方式（Workaround）**：從 Android 的「最近使用的應用程式（多工列表）」中滑掉移除 Google 相簿，再重新開啟即可恢復正常運作。
- **狀態**：**根本原因尚未確認**。為保留已通過實機驗證的穩定基準版本供後續除錯使用，本 `v1.0.0-beta.1` 版本刻意不修改此行為。詳情請參閱本專案 GitHub Issue 與 [`reports/known-limitations.md`](reports/known-limitations.md)。

---

## 快速開始與安裝

> **重要聲明**：本儲存庫不包含亦不重新散佈任何專有 Google 相簿 APK、私密簽章金鑰或 MicroG 執行檔。請從合法管道取得 Google 相簿 APK 並於本機進行修補。

1. 前往 [`v1.0.0-beta.1` GitHub 搶先測試版發佈頁面](../../releases/tag/v1.0.0-beta.1)（或本儲存庫 `release/` 目錄）下載 **`patches-1.0.0.mpp`** 與 **`SHA256SUMS.txt`**，並核對 SHA-256：
   ```text
   1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e  patches-1.0.0.mpp
   ```
2. 在 **Morphe Manager**（或 Morphe Patcher CLI）中匯入 `patches-1.0.0.mpp`（可同時搭配 [`rushiranpise/morphe-patches`](https://github.com/rushiranpise/morphe-patches)）。
3. 選取支援的 Google 相簿 APK（支援原始 `com.google.android.apps.photos` 或已修補的 `app.morphe.android.apps.photos`），勾選 **`Independent media scanner`** 並執行修補與安裝。
4. 授予儲存空間權限（Android 10 僅需標準儲存空間權限 `READ_EXTERNAL_STORAGE`；Android 13+ 授予相片和影片權限；Android 11+ 若系統 FUSE 隱藏未索引檔案，可額外授予「所有檔案存取權」或透過 SAF 授權目錄）。
5. 若使用免 Root 更名共存版（`app.morphe.android.apps.photos`），請安裝 MicroG / GmsCore（`app.revanced.android.gms`）以登入 Google 帳號並啟用雲端備份。

完整圖文步驟、自訂掃描目錄（`/sdcard/DCIM/.morphe_scanner_roots.txt`）與 ADB 手動重掃指令請參閱：
- **繁體中文安裝與使用指南**：[`docs/installation-zh-TW.md`](docs/installation-zh-TW.md)
- **English Installation Guide**：[`docs/installation.md`](docs/installation.md)

---

## 支援版本與系統需求

- **支援 Android 版本**：Android 10（API 29，含 FYT L6315 UIS7862 車機）至 Android 15+（API 35+）。
- **已驗證 Google 相簿版本**：`7.92.0.977185651`（`52372370`）、`7.96.0.996044120`（`52514927`）、相容對齊 `7.98.0.1001971222`（`52589059`），以及結構指紋支援其他相容 7.x 版本（`version = null`）。
- **是否需要 Root？**：**不需要**（以一般應用程式權限執行）。
- **Android 10 是否需要特殊權限 `MANAGE_EXTERNAL_STORAGE`？**：**不需要**（Google 相簿已宣告 `requestLegacyExternalStorage=true`，Android 10 僅需標準儲存空間權限）。
- **是否會影響原廠 Google 相簿與資料？**：**不會**。搭配 `GmsCore support` / `Change package name` 更名為 `app.morphe.android.apps.photos` 時，17 個 ContentProvider Authority 均已隔離，已在 Android 10 實測與預載原廠 `com.google.android.apps.photos` 安全並存。

詳見 [`docs/supported-versions.md`](docs/supported-versions.md) 與 [`docs/patch-compatibility.md`](docs/patch-compatibility.md)。

---

## 從原始碼建置

```powershell
# Windows PowerShell
.\gradlew.bat buildAndroid --no-daemon
```

```bash
# Linux / macOS
./gradlew buildAndroid --no-daemon
```

> **`v1.0.0-beta.1` 注意事項**：`release/patches-1.0.0.mpp` 為實體裝置驗證通過的原始建置產物（SHA-256：`1a01459b8d9ceaade9ce3303269984588dcc6f9173b39dbbff4c3fe80024478e`），於本版本中逐位元組原樣保留，不重新建置。

---

## 文件與驗證報告

- **使用與相容文件**：
  - [`docs/installation-zh-TW.md`](docs/installation-zh-TW.md) — 繁體中文安裝與使用指南
  - [`docs/installation.md`](docs/installation.md) — 英文安裝與使用指南
  - [`docs/supported-versions.md`](docs/supported-versions.md) — 支援的 Google 相簿與 Android 版本
  - [`docs/patch-compatibility.md`](docs/patch-compatibility.md) — 與既有修補程式零衝突共存說明
  - [`docs/troubleshooting.md`](docs/troubleshooting.md) — 疑難排解與已知問題排除方式
  - [`docs/upgrade-procedure.md`](docs/upgrade-procedure.md) — 無痛原地升級步驟
  - [`CHANGELOG.md`](CHANGELOG.md) — 版本變更紀錄
- **技術分析與驗證報告**：
  - [`reports/android10-readiness-audit.md`](reports/android10-readiness-audit.md) — Android 10（API 29）最終發佈稽核報告
  - [`reports/runtime-results.md`](reports/runtime-results.md) — 實體車機 + Android 10 / 15 模擬器執行驗證紀錄
  - [`reports/known-limitations.md`](reports/known-limitations.md) — 已知問題與系統權限邊界分析
  - [`reports/compatibility-matrix.md`](reports/compatibility-matrix.md) — 5 種修補組合（`A`–`E`）相容性矩陣
  - [`reports/hook-collision-analysis.md`](reports/hook-collision-analysis.md) — 位元組碼與命名空間衝突分析
  - [`reports/fingerprint-verification.md`](reports/fingerprint-verification.md) — DEX 指紋驗證清單
  - [`reports/apk-analysis.md`](reports/apk-analysis.md) — Google 相簿本機媒體與備份管線逆向分析
  - [`reports/regression-results.md`](reports/regression-results.md) — 19 項自動化測試情境結果
  - [`reports/build-results.md`](reports/build-results.md) — 建置與 `.mpp` 套件結構驗證
  - [`reports/compatibility-manifest.json`](reports/compatibility-manifest.json) — 機器可讀相容性清單

---

## 授權與上游出處聲明

- 本專案採用 **GNU General Public License v3.0 (GPLv3)** 授權，詳見 [`LICENSE`](LICENSE)。
- 完整保留上游 Morphe 專案名稱限制與來源聲明於 [`NOTICE`](NOTICE)。
- 上游相依專案清單、Commit 雜湊與授權稽核詳見 [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)。
