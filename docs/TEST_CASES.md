# Master QA Test Plan & Test Case Index — KindleVibe Reader

**Application:** KindleVibe Reader (`com.kindlevibe.reader`, `v1.0.0`, `minSdk 26`, `targetSdk 35`)  
**Scope:** End-to-end functional, boundary, negative, concurrency, lifecycle, database, security/privacy, performance, and accessibility verification across the entire application.  
**Test Methodology:** Risk-based + Equivalence Partitioning + Boundary Value Analysis + State Transition + Fault Injection.

---

## 1. Test Suite Modules & Coverage Matrix

| Suite File | Modules Covered | Test ID Prefix | Case Count | Target Execution Layer |
|---|---|---|---|---|
| [TC_01_LAUNCH_NAV_LIBRARY.md](qa/TC_01_LAUNCH_NAV_LIBRARY.md) | App Launch, Splash, NavGraph, Process Death, SAF Import, Cover Extraction, Duplicate Logic, Search, Sort, Delete, Cards | `TC-NAV-*`, `TC-IMP-*`, `TC-LIB-*`, `TC-DEL-*` | 32 | Unit + Robolectric + Compose UI + Device |
| [TC_02_EPUB_READER.md](qa/TC_02_EPUB_READER.md) | Readium Asset/Pub Open, Error Screen, `EpubNavigatorFragment` Gestures/Tap Zones, `ImmersiveMode`, `ReaderOverlay`, `TocDrawer`, `SearchSheet`, `BookmarksSheet`, `ReaderViewModel` Progress/Timer | `TC-EPUB-*`, `TC-OVL-*`, `TC-TOC-*`, `TC-SCH-*`, `TC-BMK-*`, `TC-PRG-*` | 38 | Unit + Integration + Compose/Device |
| [TC_03_PDF_READER.md](qa/TC_03_PDF_READER.md) | `PdfModeDialog`, PDF Render Mode (`PdfRenderer` + `WebView`), PDF Book Mode (`PDDocument`, `SmartReflowEngine`, `TextPaginator`, `HorizontalPager`, Font +/-, Smart/Raw, 4 Themes, Resume Toast, State DB Persistence) | `TC-PDFD-*`, `TC-PDFR-*`, `TC-REFL-*`, `TC-PAG-*`, `TC-PDFB-*` | 29 | Unit + Robolectric + Compose UI + Device |
| [TC_04_DATA_SETTINGS_SECURITY.md](qa/TC_04_DATA_SETTINGS_SECURITY.md) | Room `AppDb`/`BookDao`/`BookmarkDao`/`LocatorCodec`, DataStore `PreferencesStore`/`PreferencesMapper`, `SettingsScreen`/`AboutScreen`, Privacy/Offline/Manifest/Backup/WebView Security, Memory/OOM/Concurrency, Accessibility & Rotation | `TC-DB-*`, `TC-PREF-*`, `TC-SET-*`, `TC-SEC-*`, `TC-PERF-*`, `TC-ACC-*` | 24 | Unit + Robolectric + Manifest/APK + Stress |
| [DEFECTS_AUDIT.md](qa/DEFECTS_AUDIT.md) | Verified bugs & architectural gaps discovered during static code audit | `BUG-01` .. `BUG-10` | 10 | Static Code Audit (Evidence-backed) |

**Total Documented Test Cases:** **123 cases** across 4 test suites + **10 verified defects** logged for triage.

---

## 2. Test Environments & Required Fixtures

### Test Environments
1. **JVM Fast Suite (`gradle.bat :app:testDebugUnitTest`):** Kotlin 2.0.21 + JUnit4 + MockK + Coroutines Test + Turbine + Robolectric (SDK 35) + Room In-Memory DB. Target runtime: `< 30s`.
2. **Instrumented / Device Suite (`gradle.bat :app:connectedDebugAndroidTest`):** Android Emulator / Physical Device (API 26 minimum boundary, API 34/35 target).
3. **Stress / Profiling & Security Checks:** Android Studio Profiler / LeakCanary / APK Analyzer / `adb shell dumpsys meminfo` + `logcat`.

### Required Test Fixtures
- `valid_standard.epub`: Multi-chapter EPUB3 with cover image, nested TOC, and searchable text.
- `valid_no_cover_long_chapter.epub`: EPUB with missing cover, empty TOC, and single large HTML chapter (progression edge case).
- `corrupt.epub`: Random bytes renamed `.epub` (invalid ZIP/OCF).
- `drm_encrypted.epub`: EPUB containing encrypted resources (`allowUserInteraction = false`).
- `digital_novel_10p.pdf`: Multi-page clean text PDF with headings, hyphenated line wraps, page numbers (`1`..`10`), and repeating headers/footers.
- `scanned_image_only.pdf`: PDF containing scanned images with zero extractable text layer.
- `password_protected.pdf`: Encrypted PDF requiring user password.
- `large_200p.pdf`: 200+ page dense PDF (OOM & batch extraction stress test).
- `corrupt.pdf`: Truncated/invalid PDF header.
- `non_ebook.txt` / `archive.zip` / `no_extension_file`: Negative format & null MIME type tests.

---

## 3. Priority & Release Gate Rules
- **P0 (Blocker / Smoke):** App crash, data loss, broken core EPUB/PDF open, security/privacy leak. Must be 100% pass.
- **P1 (Critical):** Broken navigation, lost reading progress, broken import/delete, state loss on rotation/process death. Must be 100% pass.
- **P2 (Major):** UI clipping, sorting/search inaccuracies, theme mismatches, non-fatal performance lags.
- **P3 (Minor):** Copy typos, spacing polish, secondary UX enhancements.

## 4. Recommended Execution Order
1. **Smoke Gate (P0):** `TC-NAV-001..005`, `TC-IMP-001..004`, `TC-EPUB-001..005`, `TC-PDFD-001`, `TC-PDFR-001`, `TC-PDFB-001`.
2. **Automated JVM Regression:** Pure Kotlin (`SmartReflowEngine`, `TextPaginator`, `LocatorCodec`, `PreferencesMapper`) -> Room/DataStore (`BookDao`, `BookmarkDao`, `PreferencesStore`) -> Repos & ViewModels.
3. **Device / Instrumented & Exploratory:** Compose UI flows, Readium `WebView` gestures, SAF permission revocation, rotation & process death (`adb shell am kill`), 200-page PDF memory stress, and manifest/security checks.
