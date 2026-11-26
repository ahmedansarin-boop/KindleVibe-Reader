# TASKS.md — KindleVibe Reader QA & Test Automation Backlog

Status legend: `[ ]` Pending | `[~]` In Progress | `[x]` Done

## Phase 1 & 2: Context Vault & Master QA Test Suite
- [x] `T-00` Create Context Vault (`AGENTS.md`, `docs/SPEC.md`, `docs/ARCHITECTURE.md`, `docs/TASKS.md`, `docs/HANDOFF.md`)
- [x] `T-01` Author Complete Senior QA Test Case Suite & Audit Defect Register (`docs/TEST_CASES.md`, `docs/qa/TC_01..04.md`, `docs/qa/DEFECTS_AUDIT.md`)

## Phase 3A: Repo & Build Baseline Hygiene (Requires User Sign-Off)
- [ ] `T-02` Re-track `app/src/main/AndroidManifest.xml` & `app/src/main/res/**` in Git, update `.gitignore`, generate `gradlew.bat`, and clean untracked root `.hprof`/`.xml`/`.epub` dumps
- [ ] `T-03` Verify baseline Gradle build & existing tests (`assembleDebug`, `testDebugUnitTest`, `lintDebug`)

## Phase 3B: Automated Test Stack Lock & Golden Reference Slice
- [x] `T-04` Add JVM test dependencies in `app/build.gradle.kts` (`kotlinx-coroutines-test:1.8.1`, `mockk:1.14.5`, `turbine:1.2.1`, `robolectric:4.15.1`, `room-testing:2.6.1`, `ui-test-manifest`, Compose BOM for test/androidTest)
- [x] `T-05` **Golden Reference Slice:** Write & run `SmartReflowEngineTest.kt`, `LocatorCodecTest.kt`, `PreferencesMapperTest.kt`, `PreferencesStoreTest.kt`, `BookDaoAndRepoTest.kt`, `LibraryViewModelTest.kt` (`16/16` green via `:app:testDebugUnitTest`)

## Phase 3C: Full Automated Test Implementation (<250 lines per test file)
- [x] `T-06` Reader unit tests: `TextPaginatorTest.kt` (+ `SmartReflowEngineTest.kt`)
- [x] `T-07` Persistence unit/Robolectric tests: `BookDaoAndRepoTest.kt` (FK `ON DELETE CASCADE` + `MIGRATION_8_9` v8 -> v9 verified)
- [x] `T-08` Repository tests: `LibraryRepositoryTest.kt` (local copy, MIME/extension checks, unsupported rejection, `relinkBook`, asset cleanup)
- [ ] `T-09` ViewModel tests: `ReaderViewModelTest.kt`, `SettingsViewModelTest.kt`
- [ ] `T-10` Compose UI & Navigation tests (`src/androidTest/`): `LibraryScreenTest.kt`, `NavGraphTest.kt`
- [ ] `T-11` Reader UI & Sheets tests (`src/androidTest/`): `ReaderOverlayAndSheetsTest.kt`, `PdfReaderUiTest.kt`, `SettingsAndAboutTest.kt`
- [x] `T-12` Live device re-verification on physical Android 15 device (`adb install -r`, verified v8->v9 migration, Relink File UI, PDF & EPUB SAF import -> `files/books/` + covers, Book/PDF/EPUB modes, `Paged`/`Scroll` toggle, landscape grid & safe-area insets, cleanup deletion, zero crashes)

## Phase 3D: Remaining Defect Remediation (On User Confirmation)
- [x] `T-13a` Fixed `BUG-01`, `BUG-02`, `BUG-06`, `BUG-07`, `BUG-08` (PDF OOM/rotation/scanned/toggle/progress/time), `BUG-11`, `BUG-12`, `BUG-13`, `BUG-14` and split `PdfReaderScreen.kt` & `ReaderScreen.kt`
- [x] `T-13b` Replaced `SettingsScreen` & `AboutScreen` stubs (`BUG-09` resolved) and transformed full app UI/UX (`LibraryScreen` adaptive grid + safeDrawing, `ReaderOverlay` Paged/Scroll, `SearchSheet` imePadding, deleted dead `BookCard.kt`/`BottomSheetWrapper.kt`)
- [x] `T-13c` Fixed `BUG-03` (Room FK `BookmarkEntity` + `exportSchema = true` + `MIGRATION_8_9`), `BUG-04` (MIME + `.pdf`/`.epub` detection), `BUG-05` (local offline copy, `relinkBook`, cover/book asset cleanup), and `BUG-10` (re-tracked `AndroidManifest.xml`/`res/` in Git & hardened `.gitignore`)
