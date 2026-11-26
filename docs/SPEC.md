# SPEC.md — KindleVibe Reader

## 1. Product Overview
**KindleVibe Reader** (`com.kindlevibe.reader`) is an offline-first Android eBook reader supporting **EPUB** (via Readium Kotlin Toolkit `3.1.2`) and **PDF** (dual mode: original page render via Android `PdfRenderer` + reflowed book mode via `pdfbox-android` + `SmartReflowEngine` + `TextPaginator`).

## 2. Core User Flows (Observed in Current Codebase)
1. **Launch & Library (`LibraryScreen`):**
   - Cold launch displays splash (`Theme.KindleVibeReader.Splash`) -> `Routes.Library.route` (`"library"`).
   - Displays header (`KindleVibe`, `"Your Digital Library"`, Settings icon, `"N Books"` badge), search bar (`"Search books..."`), sort dropdown (`TITLE`, `LAST_READ`, `DATE_ADDED`, `PROGRESS`), and FAB (`"Add Book"`).
   - Empty state: `"Your library is empty"` / `"Tap + to add your first book"`.
   - Tap FAB launches SAF `ActivityResultContracts.OpenDocument()` for `application/epub+zip` and `application/pdf`.
   - Long-press book card opens `"Remove Book"` confirmation dialog.
2. **EPUB Reading (`ReaderScreen` -> `"reader/{bookId}"`):**
   - Loads `BookEntity` -> retrieves SAF asset via `ReadiumInit.assetRetriever` -> opens `Publication` via `ReadiumInit.publicationOpener`.
   - Renders `EpubNavigatorFragment` inside `AndroidView(FragmentContainerView)` with `ImmersiveMode`.
   - Tap zones: left 30% = previous page, right 70%+ = next page, center = toggle `ReaderOverlay`.
   - Overlay provides: Back, Search (`SearchSheet`), Add Bookmark, View Bookmarks (`BookmarksSheet`), TOC (`TocDrawer`), Theme chips (`Day`, `Sepia`, `Night`), Font Size (`0.5x..3.0x`), Line Height (`1.0x..2.5x`).
   - Footer shows chapter title + progression percentage; debounces DB save (3s) and persists reading time/locator on `onReaderStop()`.
3. **PDF Reading (`PdfReaderScreen` -> `"pdf_reader/{bookId}"`):**
   - Shows `PdfModeDialog`: `"Book Mode  (reflowed text)"`, `"PDF Mode  (original layout)"`, `"Cancel"`.
   - **PDF Mode (`PdfRenderView`):** Renders pages via `PdfRenderer` at 2x scale to JPEG base64 `<img>` tags in a `WebView` (`javaScriptEnabled = false`, zoom enabled).
   - **Book Mode (`PdfBookView`):** Extracts text in 20-page batches via `PDDocument`/`PDFTextStripper`, runs `SmartReflowEngine.process()` (when Smart is on), paginates via `TextPaginator.paginate()` on `Dispatchers.Default`, renders `HorizontalPager` with tap zones, font size (`12f..28f`), Smart/Raw toggle, 4 themes (`Day`, `Night`, `Sepia`, `Paper`), progress footer, and persists `lastReadPage`, `lastFontSize`, `lastTheme` in `books` table.
4. **Settings & About (`SettingsScreen` / `AboutScreen`):**
   - `SettingsScreen` (`"settings"`): Currently a placeholder (`"Settings coming soon"`).
   - `AboutScreen` (`"about"`): Static version info (`"Version 1.0.0"`); currently unreachable from UI navigation.

## 3. Acceptance Criteria for QA & Test Coverage
- **100% Feature Coverage:** Every screen, ViewModel, DAO, repository, mapper, reflow/pagination algorithm, navigation path, and system lifecycle event has explicit documented test cases in `docs/TEST_CASES.md` & `docs/qa/*.md`.
- **Audit Traceability:** All defects discovered during static audit are documented in `docs/qa/DEFECTS_AUDIT.md` with exact file/line references and regression test IDs.
- **Automated Verification Target:** Every pure-Kotlin, Room, DataStore, ViewModel, and Compose UI flow has automated tests in `app/src/test/` and `app/src/androidTest/` executable via Gradle.
