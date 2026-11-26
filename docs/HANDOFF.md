# HANDOFF.md — Live Project State

**Last Updated:** 2026-11-27  
**Current Phase:** Phase 3 — Offline Storage Durability, Relink Recovery, Layout/Reader Polish & Device Verification Complete  
**Active Task:** Repository synced cleanly with `origin/main` (`app/src/main/AndroidManifest.xml` & `app/src/main/res/**` re-tracked, `.gitignore` hardened, unit tests & device checks verified).  
**Last Completed:**
- **File Opening Root Cause Fixed (`BookStorage` + `LibraryRepository` + `RelinkBookHelper`):** Copied imported EPUB & PDF files into app-private `filesDir/books/$bookId.$fileType`, generated white-background PDF page-0 cover thumbnails (`filesDir/covers/$bookId.jpg`), cleaned up assets on `removeBook()`, added `relinkBook()` recovery flow with **Relink File** action on lost-permission legacy URIs across `PdfRenderView`, `PdfBookView`, and `ReaderScreen`.
- **DB Schema & Migration (`AppDb` v8 -> v9):** Removed duplicate `entities.BookmarkEntity`/`ReadingSessionEntity`, added `ON DELETE CASCADE` FK on `BookmarkEntity(bookId)`, set `exportSchema = true` (`app/schemas/com.kindlevibe.reader.data.db.AppDb/9.json`), removed `fallbackToDestructiveMigration()`, added `MIGRATION_8_9`, and verified live v8->v9 upgrade preserving existing books without data loss.
- **Reader/UI/Layout Polish & File Splitting:** Aligned `TextPaginator` + `PdfBookPage` typography/padding & `statusBar + 56.dp` top clearance; added PDF `progress` + `readingTimeSeconds` tracking + `PreferencesStore` initial theme/font seeding; added `Paged`/`Scroll` chips to `ReaderOverlay` and `imePadding()` to `SearchSheet`; upgraded `LibraryScreen` to `LazyVerticalGrid(GridCells.Adaptive(340.dp))` with `WindowInsets.safeDrawing` across `LibraryHeader`, `LibraryScreen`, `SettingsScreen`, and `PdfBookPage`; extracted `EpubReaderView.kt` (147L) and `RelinkBookHelper.kt` (111L); deleted dead `BookCard.kt` & `BottomSheetWrapper.kt`.
- **Verification:** `:app:assembleDebug :app:testDebugUnitTest --no-daemon` passed (`22` unit tests across `8` suites, `0` failures). Verified live on physical Android 15 device (SDK 35): `AppDb` v8 -> v9 migration, `"Relink File"` prompt, PDF & EPUB SAF import -> `files/books/` copy & PDF cover thumbnail, Book Mode, PDF Mode, EPUB reader + `Paged`/`Scroll` overlay toggle, landscape insets, cleanup deletion, and zero `AndroidRuntime:E` crashes.

**Exact Next Step:** Optional `:app:connectedDebugAndroidTest` UI test expansion (`T-09`..`T-11`).

## Active Blockers / Risks Observed
1. **Lint Detector Binary Mismatch:** `:app:lintAnalyzeDebug` throws `IncompatibleClassChangeError` inside `androidx.lifecycle.lint.NonNullableMutableLiveDataDetector` (`KaCallableMemberCall`) due to AGP `8.7.3` + Kotlin `2.0.21` vs `lifecycle-viewmodel-compose:2.8.7`.

## Resume Command
```powershell
gradle :app:assembleDebug :app:testDebugUnitTest --no-daemon
```
