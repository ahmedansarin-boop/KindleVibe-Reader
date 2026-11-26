# AGENTS.md — KindleVibe Reader

**Project:** KindleVibe Reader (`com.kindlevibe.reader`) — Offline-first Android EPUB & PDF Reader.  
**Track:** Track MVP (Existing multi-screen Kotlin Android / Jetpack Compose app).  
**Rule:** Repo files are the single source of truth. Never guess APIs; verify against `app/build.gradle.kts`, Context7 MCP, or installed source.

## 1. Pinned Stack & Toolchain
- **AGP / Kotlin / KSP:** `8.7.3` / `2.0.21` / `2.0.21-1.0.25`
- **Android SDK:** `compileSdk = 35`, `targetSdk = 35`, `minSdk = 26`, Java `11` + desugaring `2.0.4`
- **UI:** Jetpack Compose BOM `2024.12.01`, Material3, Navigation Compose `2.8.4`, Coil `2.5.0`
- **Data:** Room `2.6.1` (`kindlevibe.db`, v9), DataStore Preferences `1.1.1`, Coroutines `1.8.1`
- **Readers:** Readium Kotlin Toolkit `3.1.2` (`shared`, `streamer`, `navigator`), `pdfbox-android:2.0.27.0`
- **Testing (Target Arsenal):** JUnit `4.13.2`, `kotlinx-coroutines-test:1.8.1`, MockK `1.14.5`, Turbine `1.2.1`, Robolectric `4.15.1` (SDK 35), `room-testing:2.6.1`, Compose `ui-test-junit4` + `ui-test-manifest`, `navigation-testing:2.8.4`
- **Toolchain Environment:**
  - `JAVA_HOME`: Java 11+ / Android Studio JBR
  - `Gradle`: System `gradle` (`8.14`) or `./gradlew` (Note: `gradlew.bat` is currently omitted; only Unix `gradlew` exists)
  - `Android SDK`: `%LOCALAPPDATA%\Android\Sdk` (Windows) or `$ANDROID_HOME` (Unix)

## 2. Exact Commands (Verify Before Claiming Done)
- **Debug Build:** `gradle.bat :app:assembleDebug`
- **JVM Unit Tests:** `gradle.bat :app:testDebugUnitTest`
- **Lint Check:** `gradle.bat :app:lintDebug`
- **Instrumented Tests (device/emulator required):** `gradle.bat :app:connectedDebugAndroidTest`
- **Fast Code Search:** `rg -n "<symbol>" app/src`

## 3. Folder Map
- `app/src/main/java/com/kindlevibe/reader/core/` — `App.kt` (`KindleVibeApp`), `Dispatchers.kt`, `Result.kt`
- `app/src/main/java/com/kindlevibe/reader/data/` — `db/` (`AppDb`, DAOs, `BookmarkEntity`, `Entities`, `Migrations`), `prefs/` (`PreferencesStore`, `Keys`, `SortOrder`), `repo/`
- `app/src/main/java/com/kindlevibe/reader/reader/` — `ReadiumInit`, `LocatorCodec`, `PreferencesMapper`, `PdfTextExtractor`, `SmartReflowEngine`, `TextPaginator`
- `app/src/main/java/com/kindlevibe/reader/viewmodel/` — `LibraryViewModel`, `ReaderViewModel`, `SettingsViewModel`
- `app/src/main/java/com/kindlevibe/reader/ui/` — `nav/` (`NavGraph`, `Routes`), `screens/`, `components/`, `theme/`, `utils/`
- `app/src/androidTest/java/com/kindlevibe/reader/` — `PdfFlowTest.kt`
- `docs/` — `SPEC.md`, `ARCHITECTURE.md`, `TASKS.md`, `HANDOFF.md`, `TEST_CASES.md`, `qa/`

## 4. Golden Reference Paths
- **JVM Unit & Robolectric Tests:** `app/src/test/java/com/kindlevibe/reader/reader/SmartReflowEngineTest.kt`, `app/src/test/java/com/kindlevibe/reader/reader/LocatorCodecTest.kt`, `app/src/test/java/com/kindlevibe/reader/data/BookDaoAndRepoTest.kt`, `app/src/test/java/com/kindlevibe/reader/viewmodel/LibraryViewModelTest.kt`
- **Clean Modular Production Slices:** `data/prefs/PreferencesStore.kt`, `reader/LocatorCodec.kt`, `ui/screens/BookmarksSheet.kt`, `ui/screens/PdfReaderScreen.kt`, `ui/screens/PdfRenderView.kt`, `ui/screens/PdfBookPage.kt`

## 5. Auto-Injected Mobile Guardrails (Kotlin / Jetpack Compose)
- **File Size Hard Cap:** Keep every `.kt` code file `<= 250–300` lines. Split modular UI/reader slices: `PdfReaderScreen.kt`, `PdfRenderView.kt`, `PdfBookPage.kt`, `PdfBookComponents.kt`, `PdfBookView.kt`, `EpubReaderView.kt`, `RelinkBookHelper.kt`, `BookStorage.kt` (`ReaderScreen.kt` reduced from 428L; `LibraryScreen.kt` split with `LibraryComponents.kt` & `LibraryCards.kt`).
- **Lifecycle & State Separation:** Never instantiate `AppDb` or parse `PDDocument`/`PdfRenderer` bitmaps directly inside `@Composable` functions. Use ViewModels + `StateFlow` + `collectAsStateWithLifecycle()`.
- **Config Change & Process Death Safety:** Navigation args + `rememberSaveable` must survive rotation and process death (`PdfReaderScreen` must load `bookId` from DB/ViewModel, not from Library backstack).
- **Offline/Network Errors & Permissions:** Handle revoked SAF URI permissions (`SecurityException`), missing files (`FileNotFoundException`), and empty/corrupt/encrypted documents gracefully without crashes.
- **Memory & Bitmap Hygiene:** Paginate or stream `PdfRenderer` bitmaps instead of holding base64-encoded full documents in RAM; recycle bitmaps and close `PDDocument`/`Publication`/`InputStream` in `finally`/`use`/`onCleared`.
- **4 UI States:** Every async screen/sheet must handle `Loading`, `Empty`, `Error`, and `Success`.

## 6. "NEVER DO" Blacklist
- NEVER run `rm -rf`, `DROP`, `git reset --hard`, or delete root files without explicit user approval.
- NEVER add `INTERNET` permission or telemetry/network calls (app is strictly offline-first).
- NEVER use `fallbackToDestructiveMigration()` in new DB schema revisions; write versioned Room `Migration`s with exported schemas.
- NEVER suppress lint errors, disable failing tests, or use `Thread.sleep` in new JVM unit tests (use `TestDispatcher` / `runTest` / `ComposeTestRule.waitUntil`).
- NEVER claim a test or build passes unless executed after the final edit and observed green.
