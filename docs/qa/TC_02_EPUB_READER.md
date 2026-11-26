# Suite 02 — EPUB Reader Engine, Overlay, Search, TOC, Bookmarks & Progress

**Scope:** `ReaderScreen`, `EpubReaderView`, `ReaderOverlay`, `TocDrawer`, `SearchSheet`, `BookmarksSheet`, `ImmersiveMode`, `ReaderViewModel`, `ReaderRepository`, `LocatorCodec`, `PreferencesMapper`.

---

## 1. EPUB Loading, Error Handling & Lifecycle (`TC-EPUB-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-EPUB-001` | P0 | Device | Valid `valid_standard.epub` imported | 1. Tap book card in Library. | `"Opening book..."` spinner renders while loading; then `EpubNavigatorFragment` displays first page (or saved `lastLocatorJson`); `lastReadAt` & `lastOpenedAt` update in DB. | `ReaderScreen.kt:134-172`, `ReaderViewModel.kt:72-110` |
| `TC-EPUB-002` | P0 | Device | Book imported, then underlying file deleted or SAF permission revoked | 1. Delete source EPUB outside app. 2. Open book in Library. | `assetRetriever.retrieve` returns `Try.Failure`; `ReaderErrorScreen` shows `"Can't open this book"` and `"Couldn't access this file. Please re-import."`; `"Go Back"` pops back stack cleanly. | `ReaderViewModel.kt:94-98`, `ReaderScreen.kt:127-132,395-419` |
| `TC-EPUB-003` | P0 | Device | `corrupt.epub` or `drm_encrypted.epub` in DB | 1. Open corrupt/DRM EPUB. | `publicationOpener.open` returns `Try.Failure` (with `allowUserInteraction = false`); displays `"This book can't be rendered."` without crashing. | `ReaderViewModel.kt:101-106` |
| `TC-EPUB-004` | P1 | Unit/Device | `BookEntity.uri` is malformed (`"://bad uri"`) | 1. Load book with malformed URI. | `uri.toUrl() as? AbsoluteUrl` evaluates `null` -> error `"Invalid book path."` shown. | `ReaderViewModel.kt:85-92` |
| `TC-EPUB-005` | P0 | Device | EPUB open on screen | 1. Tap left 25% of screen (`x < width * 0.30`). 2. Tap right 25% (`x > width * 0.70`). 3. Tap center (`0.30 <= x/w <= 0.70`). | Left tap calls `goBackward(animated = true)`; right tap calls `goForward(animated = true)`; center tap toggles `showOverlay` and updates `ImmersiveMode`. | `ReaderScreen.kt:95,167,367-385` |
| `TC-EPUB-006` | P1 | Device | EPUB open, overlay hidden | 1. Swipe horizontally left/right across EPUB page. | `FragmentContainerView` touch listener calls `requestDisallowInterceptTouchEvent(true)` on `ACTION_DOWN/MOVE` so Readium WebView handles swipe reliably without parent Compose drawer intercepting. | `ReaderScreen.kt:296-306` |
| `TC-EPUB-007` | P1 | Device | EPUB open, `showOverlay = false` | 1. Inspect status bar & navigation bar visibility. 2. Tap center to show overlay. 3. Navigate back to Library. | Hidden overlay hides system bars (`BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`); showing overlay restores system bars; `DisposableEffect.onDispose` restores system bars when exiting ReaderScreen. | `ImmersiveMode.kt:13-45` |
| `TC-EPUB-008` | P1 | Device | EPUB open -> Navigate back -> Reopen same or different EPUB quickly | 1. Open Book A -> Back -> Immediately open Book B (and vice versa). | Old `epub_navigator` fragment is cleanly removed or replaced; new book renders without blank fragment or stale Book A pages. | `ReaderScreen.kt:311-358`, `ReaderViewModel.kt:285-292` |
| `TC-EPUB-009` | P2 | Device | EPUB open with overlay hidden | 1. Rotate device portrait <-> landscape. | Fragment survives or re-attaches without losing current page locator; no `IllegalStateException` on `commitNow()`. *(Verify `resetForReopen` / `AndroidView` re-compose behavior.)* | `ReaderScreen.kt:292-358`, `ReaderViewModel.kt:278-283` |
| `TC-EPUB-010` | P2 | Device | `valid_no_cover_long_chapter.epub` | 1. Inspect bottom progress footer on first page. | If `locator.title` is blank/null, shows `"12%"` (or `"- %"` if null progression) without stray `" - "` separator; if chapter title present, shows `"<Chapter> - <N>%"`. | `ReaderScreen.kt:174-195` |

---

## 2. Reader Overlay Controls & Live Typography/Theme (`TC-OVL-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-OVL-001` | P1 | UI/Device | EPUB open, center-tapped (`showOverlay = true`) | 1. Verify title, Back icon, Search, Bookmark, Bookmarks list, TOC icons, Day/Sepia/Night chips, Font Size slider, Line Height slider. | All controls visible, clickable, properly labeled (`contentDescription` on every `IconButton`). | `ReaderOverlay.kt:32-166` |
| `TC-OVL-002` | P1 | UI/Device | Overlay visible | 1. Tap `"Night"` chip, then `"Sepia"`, then `"Day"`. | `PreferencesStore.updateTheme` persists value; `ReaderScreen` background (`#111418`, `#F5E6C8`, `#FAF8F5`) and Readium `submitPreferences(EpubPreferences)` update immediately without reloading book. | `ReaderOverlay.kt:114-121`, `ReaderScreen.kt:150-165,288-290` |
| `TC-OVL-003` | P1 | UI/Device | Overlay visible | 1. Drag Font Size slider to min (`0.5x`), mid (`1.5x`), max (`3.0x`). | Label updates `"Font Size: 0.5x"`..`"3.0x"`; Readium re-paginates text cleanly at each step; value persists across app restart. | `ReaderOverlay.kt:132-142`, `PreferencesMapper.kt:26` |
| `TC-OVL-004` | P1 | UI/Device | Overlay visible | 1. Drag Line Height slider to min (`1.0x`) and max (`2.5x`). | Label updates `"Line Height: 1.0x"`..`"2.5x"`; line spacing visually changes in Readium; value persists. | `ReaderOverlay.kt:151-161`, `PreferencesMapper.kt:27` |
| `TC-OVL-005` | P2 | Unit | `PreferencesStore` has `pagedMode = false` | 1. Map prefs via `PreferencesMapper.toEpubPreferences(prefs)`. | Expected: `scroll = true`. *(Known defect `BUG-02`: `PreferencesMapper.kt:30` hardcodes `scroll = false`!)* | `PreferencesMapper.kt:30` |
| `TC-OVL-006` | P2 | UI | Overlay visible | 1. Tap `"Back"` arrow in TopAppBar. | `onBack()` executes `onReaderStop()` via `DisposableEffect` and returns to `LibraryScreen` with system bars restored. | `ReaderScreen.kt:101-103,214` |

---

## 3. Table of Contents Drawer (`TC-TOC-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-TOC-001` | P1 | UI/Device | EPUB with 10+ TOC chapters | 1. Tap TOC icon in overlay. | `ModalNavigationDrawer` opens (80% width) showing `"Table of Contents"` and chapter titles (or `link.href` fallback). | `TocDrawer.kt:20-49`, `ReaderScreen.kt:105-123` |
| `TC-TOC-002` | P1 | UI/Device | TOC drawer open | 1. Tap Chapter 5. | Navigator jumps to Chapter 5 (`navigator.go(targetLocator)`), drawer dismisses (`drawerState.close()`), footer updates chapter title. | `ReaderScreen.kt:111-121`, `TocDrawer.kt:42-45` |
| `TC-TOC-003` | P2 | UI | EPUB with empty TOC (`tocLinks = emptyList()`) | 1. Tap TOC icon. | Drawer opens cleanly without crashing. *(UX note: no explicit `"No chapters"` empty state currently in `TocDrawer.kt` — verify & flag.)* | `TocDrawer.kt:32-48` |
| `TC-TOC-004` | P2 | UI | EPUB with chapter title > 100 chars | 1. Open TOC drawer. | Title wraps up to `maxLines = 2` with `TextOverflow.Ellipsis`. | `TocDrawer.kt:36-40` |
| `TC-TOC-005` | P2 | UI | TOC drawer closed | 1. Attempt edge-swipe from left edge while reading page. | `gesturesEnabled = false` prevents accidental drawer pull when swiping EPUB pages backward. | `ReaderScreen.kt:107` |

---

## 4. In-Book Search (`TC-SCH-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-SCH-001` | P1 | UI/Device | EPUB open with known word `"adventure"` | 1. Tap Search icon -> `ModalBottomSheet` opens. 2. Type `"adventure"`. | Loading spinner shows while `isSearching = true`, then displays `"N result(s)"` (capped at 50) with chapter title and **bold** matched substring in snippet. | `SearchSheet.kt:36-185`, `ReaderViewModel.kt:118-154` |
| `TC-SCH-002` | P1 | UI/Device | Search results displayed | 1. Tap any result card. | `navigator.go(target)` navigates to exact match, sheet closes, `clearSearch()` resets query & results. | `ReaderScreen.kt:231-244` |
| `TC-SCH-003` | P1 | UI | Search sheet open | 1. Enter `"zzzz_not_found"`. | Renders `"No results found for \"zzzz_not_found\""` (Empty state). | `SearchSheet.kt:98-111` |
| `TC-SCH-004` | P2 | UI/Unit | Search query active | 1. Tap trailing `"Clear"` (`X`) icon, then type `"   "` (whitespace only). | Clear button empties query and results; blank/whitespace query sets `results = emptyList()`, `isSearching = false` without calling `pub.search`. | `SearchSheet.kt:73-79`, `ReaderViewModel.kt:120-124` |
| `TC-SCH-005` | P2 | UI/Unit | Search word matches > 50 times in book; also case-insensitive match `"THE"` vs `"the"` | 1. Search `"the"`. | Results cap strictly at `<= 50` and `iterator.close()` runs in `finally`. `SearchResultItem` highlights all occurrences of query case-insensitively without infinite loop or `IndexOutOfBoundsException`. | `ReaderViewModel.kt:133-147`, `SearchSheet.kt:162-177` |
| `TC-SCH-006` | P2 | Unit | `query` contains empty string or special characters (`"["`, `"$"`) while `snippet` has Unicode | 1. Render `SearchResultItem`. | Guard `if (query.isBlank())` prevents infinite `indexOf("", idx)` loop; literal `indexOf` handles regex metacharacters safely. | `SearchSheet.kt:157-176` |

---

## 5. Bookmarks & Highlights (`TC-BMK-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-BMK-001` | P0 | UI/Device | EPUB open on Chapter 2 (`currentLocator != null`) | 1. Tap `"Bookmark this page"` icon. 2. Tap `"View bookmarks"` icon. | Bookmark persisted in `bookmarks` table with valid `locatorJson` and `chapterTitle`; `BookmarksSheet` lists it with bookmark icon and `"Bookmarked page"`. | `ReaderViewModel.kt:171-187`, `BookmarksSheet.kt:122-151` |
| `TC-BMK-002` | P1 | UI | Bookmark created on Chapter 2; user navigates to Chapter 4 | 1. Open `"View bookmarks"`. 2. Tap Chapter 2 bookmark card. | `LocatorCodec.decode(bookmark.locatorJson)` decodes cleanly; `navigator.go(locatorTarget)` jumps back to Chapter 2; sheet closes. | `ReaderScreen.kt:252-265` |
| `TC-BMK-003` | P1 | UI/Integration | Bookmarks list has 2 items | 1. Tap Delete (`trash`) icon on item 1. | `bookmarkDao.deleteById` deletes item 1; Flow immediately updates UI list; item 2 remains. | `ReaderViewModel.kt:207-211`, `BookmarksSheet.kt:153-159` |
| `TC-BMK-004` | P2 | UI | No bookmarks for book | 1. Open `"View bookmarks"`. | Empty state renders `"No bookmarks yet.\nTap the bookmark icon while reading."`. | `BookmarksSheet.kt:64-76` |
| `TC-BMK-005` | P2 | Unit/UI | Highlight saved via `addHighlight("sample quote", color)` for `"yellow"`, `"green"`, `"pink"`, `"blue"`, `"unknown"` | 1. Insert highlights of each color and render `BookmarkItem`. | Color dot renders matching color (`#FFF9C4`, `#C8E6C9`, `#F8BBD0`, `#BBDEFB`, fallback `surfaceVariant`), text renders `"\"sample quote\""` up to 3 lines. | `ReaderViewModel.kt:189-205`, `BookmarksSheet.kt:97-145` |
| `TC-BMK-006` | P2 | Unit | `currentLocator == null` (still loading) | 1. Trigger `addBookmark()` / `addHighlight()`. | Safe no-op (`?: return`); no crash or malformed DB row. | `ReaderViewModel.kt:172,190` |

---

## 6. Reading Progress, Resume & Session Time (`TC-PRG-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-PRG-001` | P0 | Unit/Device | Open EPUB, swipe forward 3 pages | 1. Wait > 3.5 seconds (debounce window `3000ms`), then kill/reopen book. | Debounced `saveJob` saves `lastLocatorJson` + `progress` to DB; reopening book resumes at exact saved `Locator` via `getResumeLocator()`. | `ReaderViewModel.kt:214-225,255-256` |
| `TC-PRG-002` | P1 | Unit | Rapidly turn 10 pages within 2 seconds | 1. Call `onLocatorChanged` 10 times with 100ms intervals. | First 9 `saveJob`s are cancelled; only the 10th locator triggers a DB write after 3000ms idle. | `ReaderViewModel.kt:218-224` |
| `TC-PRG-003` | P0 | Device | Swipe 1 page and IMMEDIATELY tap Back (< 1 second, before 3s debounce) | 1. Swipe 1 page. 2. Tap Back within 500ms. 3. Reopen book. | `onReaderStop()` force-saves current `locator` via `readerRepo.saveLocator` so page position is NOT lost. *(Verify `BUG-06`: `viewModelScope` cancellation timing vs NonCancellable / repo scope!)* | `ReaderViewModel.kt:232-253` |
| `TC-PRG-004` | P1 | Unit | Reading session lasts `<= 5s` vs `65s`, with `progression = 0.0` vs `0.45` | 1. Test `onReaderStop()` after 3s. 2. Test after 65s with `progression = 0.0`. 3. Test after 65s with `progression = 0.45`. | `<= 5s`: `addReadingTime` NOT called. `65s` + `0.0`: adds `65s` and sets minimal progress `0.01`. `65s` + `0.45`: adds `65s` and preserves `0.45`. | `ReaderViewModel.kt:234-247` |
| `TC-PRG-005` | P1 | Unit | Multi-chapter EPUB at Chapter 5 (chapter progression `0.10`, `totalProgression = 0.52`) | 1. Save locator and check `BookEntity.progress`. | Audit check (`BUG-06`): `ReaderRepository` & `ReaderViewModel` read `locator.locations.progression` (chapter %) instead of `totalProgression` (book %), causing book progress to reset on each new chapter! | `ReaderRepository.kt:15`, `ReaderViewModel.kt:216` |
