# Suite 04 — Data Layer, Settings, Security/Privacy, Performance & Accessibility

**Scope:** `AppDb`, `BookDao`, `BookmarkDao`, `PreferencesStore`, `SettingsScreen`, `AboutScreen`, `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, Performance/Memory/Concurrency, Accessibility.

---

## 1. Room Database, Entities, DAOs & Codec (`TC-DB-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-DB-001` | P0 | Robolectric/Unit | In-memory `AppDb` | 1. Insert `BookEntity` (`id="b1"`, `uri="content://1"`). 2. Insert second `BookEntity` (`id="b2"`, `uri="content://1"`). | `OnConflictStrategy.IGNORE` ignores duplicate `uri` without crashing; `getByUri("content://1")` returns `"b1"`. | `BookDao.kt:28-32`, `Entities.kt:11` |
| `TC-DB-002` | P1 | Robolectric/Unit | Book `"b1"` inserted | 1. Call `updateLastRead("b1", 1000L)`, `updateProgress("b1", 0.42)`, `addReadingTime("b1", 30L)`, `addReadingTime("b1", 45L)`, `updateReadingState("b1", 3, 20f, "sepia")`. | `lastReadAt == 1000L`, `lastOpenedAt == 1000L`, `progress == 0.42`, `lastProgress == 0.42`, `readingTimeSeconds == 75L`, `getReadingState("b1") == ReadingState(3, 20f, "sepia")`. | `BookDao.kt:40-73` |
| `TC-DB-003` | P1 | Robolectric/Unit | Book `"b1"` with 2 bookmarks (`highlightText = null` and `highlightText = "quote"`) | 1. Observe `getBookmarksForBook("b1")`, `getHighlightsForBook("b1")`, `getBookmarksOnlyForBook("b1")`. | `getBookmarksForBook` returns 2 items ordered by `createdAt DESC`; `getHighlightsForBook` returns 1; `getBookmarksOnlyForBook` returns 1. | `BookmarkDao.kt:18-26` |
| `TC-DB-004` | P0 | Robolectric/Unit | Book `"b1"` with 2 bookmarks in `bookmarks` table | 1. Call `bookDao.deleteById("b1")`. 2. Query `bookmarks` for `"b1"`. | Should cascade-delete bookmarks! *(Known defect `BUG-03`: `AppDb` uses FK-less `com.kindlevibe.reader.data.db.BookmarkEntity`, leaving orphaned rows!)* | `AppDb.kt:10`, `BookmarkEntity.kt:6-16`, `Entities.kt:34-51` |
| `TC-DB-005` | P0 | Unit | Fresh vs existing DB on schema upgrade | 1. Inspect `AppDb.kt` migration setup. | Flag risk: `.fallbackToDestructiveMigration()` wipes user books & bookmarks on version bump! Require explicit `Migration` + `exportSchema = true`. | `AppDb.kt:11-12,28`, `Migrations.kt:3-5` |
| `TC-DB-006` | P1 | Robolectric/Unit | Valid `Locator` with `href`, `type`, `title`, `locations.progression`, `text.highlight` | 1. `val json = LocatorCodec.encode(locator)` 2. `val decoded = LocatorCodec.decode(json)` | Roundtrip equality: `decoded == locator`. | `LocatorCodec.kt:8-15` |
| `TC-DB-007` | P1 | Robolectric/Unit | Invalid JSON strings: `""`, `"{bad"`, `"null"`, `"{}"` | 1. Call `LocatorCodec.decode(input)`. | Returns `null` safely for malformed JSON without throwing `JSONException`. | `LocatorCodec.kt:11-15` |

---

## 2. DataStore Preferences & Settings/About (`TC-PREF-*`, `TC-SET-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-PREF-001` | P1 | Unit/Robolectric | Empty DataStore | 1. Collect first item from `PreferencesStore.prefsFlow`. | Emits defaults: `UserPrefs(theme="day", fontSize=1.0f, lineHeight=1.4f, pageMargins=1.0f, pagedMode=true)`. | `PreferencesStore.kt:13-23` |
| `TC-PREF-002` | P1 | Unit/Robolectric | DataStore active | 1. Call `updateTheme("night")`, `updateFontSize(2.2f)`, `updateLineHeight(1.8f)`, `updatePageMargins(1.5f)`, `updatePagedMode(false)`. 2. Call `resetAll()`. | Each update reflects immediately in `prefsFlow`; `resetAll()` restores all 5 defaults. | `PreferencesStore.kt:25-42` |
| `TC-PREF-003` | P2 | Unit | Corrupt DataStore file throwing `IOException` | 1. Simulate read `IOException` in `dataStore.data`. | `.catch { emit(emptyPreferences()) }` prevents crash and yields default `UserPrefs`. | `PreferencesStore.kt:14` |
| `TC-PREF-004` | P1 | Unit | All theme IDs: `"day"`, `"sepia"`, `"night"`, `"paper"`, `"unknown"` | 1. Call `PreferencesMapper.toEpubPreferences(...)`. | Maps exact bg/text ARGB colors and Readium `Theme` (`DARK`/`SEPIA`/`LIGHT`), `publisherStyles = false`, `fontSize`, `lineHeight`, `pageMargins`. | `PreferencesMapper.kt:10-32` |
| `TC-SET-001` | P1 | UI | `LibraryScreen` -> tap Settings icon | 1. Inspect `SettingsScreen` UI & press Back / look for TopAppBar back icon. | Currently shows stub `"Settings coming soon"` with no `navigationIcon` back arrow (`BUG-09`). Verify & track full settings wiring (`theme`, `fontSize`, `lineHeight`, `pagedMode`, link to `About`). | `SettingsScreen.kt:14-45`, `SettingsViewModel.kt:9-22` |
| `TC-SET-002` | P2 | UI | Navigate to `"about"` | 1. Inspect `AboutScreen`. | Shows `"KindleVibe Reader"`, `"Version 1.0.0"`. Check top bar Back navigation and copy accuracy (EPUB + PDF). | `AboutScreen.kt:14-50` |

---

## 3. Security, Privacy & Offline Guarantees (`TC-SEC-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-SEC-001` | P0 | Manifest/APK | Built APK (`app-debug.apk` / `merged_manifests`) | 1. Inspect merged `AndroidManifest.xml` permissions (`aapt dump permissions` or XML check). | `android.permission.INTERNET` MUST NOT be present in merged manifest. *(Note: `ACCESS_NETWORK_STATE` is merged by Readium; verify zero outbound traffic.)* | `AndroidManifest.xml`, merged manifest |
| `TC-SEC-002` | P0 | Device | Device in Airplane Mode (Wi-Fi & Mobile Data OFF) | 1. Launch app. 2. Import EPUB & PDF. 3. Open both, search, bookmark, change themes/fonts. | 100% of features work offline with zero errors or timeouts. | `README.md:68-70` |
| `TC-SEC-003` | P1 | Security | `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml` | 1. Run `adb shell bmgr backupnow com.kindlevibe.reader` / inspect backup XMLs. | `database`, `sharedpref`, and `file` domains are all excluded in both `backup_rules.xml` and `data_extraction_rules.xml`. | `backup_rules.xml:1-6`, `data_extraction_rules.xml:1-13` |
| `TC-SEC-004` | P1 | Security | `AndroidManifest.xml` & `file_paths.xml` | 1. Inspect exported components and `FileProvider`. | Only `MainActivity` is `exported="true"` (LAUNCHER); `FileProvider` is `exported="false"` and limited to `<cache-path>`. | `AndroidManifest.xml:24-42`, `file_paths.xml:1-4` |
| `TC-SEC-005` | P1 | Security | Malicious EPUB/PDF filename (`<script>alert(1)</script>.pdf`, `../../etc/passwd.epub`) | 1. Import file with path traversal / HTML chars in display name. | Cover saved strictly as `filesDir/covers/{uuid}.jpg` (never uses filename for file path!). WebView has `javaScriptEnabled = false`. | `LibraryRepository.kt:128`, `PdfReaderScreen.kt:291` |

---

## 4. Performance, Concurrency, Memory & Accessibility (`TC-PERF-*`, `TC-ACC-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-PERF-001` | P0 | Stress/Profiler | 200-page PDF opened in `PdfRenderView` and `PdfBookView` | 1. Profile native + Java heap (`dumpsys meminfo` / Android Studio Profiler). 2. Exit reader and trigger GC. | Peak heap stays well below OOM limit; `PDDocument` / `PdfRenderer` / `ParcelFileDescriptor` / `Publication` are closed and zero Activity/Fragment leaks occur. | `PdfReaderScreen.kt:207-250,386-400`, `ReaderViewModel.kt:285-292` |
| `TC-PERF-002` | P1 | Concurrency | Library with 10 books | 1. Rapidly change sort order + type in search bar while importing a book in background. | `combine` flow in `LibraryViewModel` emits consistent list with zero `ConcurrentModificationException` or ANR on main thread. | `LibraryViewModel.kt:42-63` |
| `TC-PERF-003` | P1 | Concurrency | `PdfBookView` open on 100-page PDF | 1. Tap `"A+"` 5 times rapidly while pagination is running. | `LaunchedEffect(rawBlocks, fontSize, isStateLoaded)` cancels prior coroutine cleanly and settles on final `fontSize` page count without race. | `PdfReaderScreen.kt:468-482` |
| `TC-ACC-001` | P2 | Device/UI | TalkBack enabled + System Font Scale `1.5x` + Smallest Width `320dp` | 1. Navigate `LibraryScreen`, `ReaderOverlay`, `PdfReaderScreen`, `BookmarksSheet`, `SearchSheet`. | Interactive buttons expose clear `contentDescription` (check `PdfBookView` `"A"` buttons & `ThemeDot` currently lack semantics/contentDescription!), and labels do not overlap or clip at `1.5x` font scale. | `LibraryScreen.kt`, `ReaderOverlay.kt`, `PdfReaderScreen.kt:740-852` |
| `TC-ACC-002` | P2 | Device | RTL system locale (e.g. Arabic) + RTL EPUB book | 1. Switch device to RTL locale and open Library + EPUB/PDF. | `supportsRtl="true"` mirrors top bar, cards, and drawer smoothly; check EPUB tap zones and `HorizontalPager` direction behavior. | `AndroidManifest.xml:20`, `ReaderScreen.kt:369-378` |
| `TC-ACC-003` | P2 | Device | Device with display cutout / punch-hole camera + gesture navigation | 1. Open Library, EPUB Reader, and PDF Book Mode. | `statusBarsPadding()` and `navigationBarsPadding()` prevent content/controls from hiding behind notch or gesture pill. | `MainActivity.kt:25-27`, `ReaderScreen.kt:145-148`, `PdfReaderScreen.kt:621,683,909-912` |
