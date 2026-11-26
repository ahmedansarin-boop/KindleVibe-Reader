# Suite 03 — PDF Reader (Mode Dialog, Render Mode & Reflow Book Mode)

**Scope:** `PdfReaderScreen` (`PdfModeDialog`, `PdfRenderView`, `PdfBookView`, `BookPage`, `ThemeDot`), `PdfTextExtractor`, `SmartReflowEngine`, `TextPaginator`.

---

## 1. PDF Mode Chooser Dialog (`TC-PDFD-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-PDFD-001` | P0 | UI | PDF book in Library | 1. Tap PDF card. | `PdfModeDialog` appears with title `"Open PDF"`, book title, prompt `"How would you like to read this PDF?"`, `"Book Mode  (reflowed text)"`, `"PDF Mode  (original layout)"`, and `"Cancel"`. | `PdfReaderScreen.kt:118-191` |
| `TC-PDFD-002` | P1 | UI | `PdfModeDialog` visible | 1. Tap `"Cancel"`, or tap outside / press system Back. | Dialog dismisses and `navController.popBackStack()` returns to `LibraryScreen`. | `PdfReaderScreen.kt:123,151,181-186` |
| `TC-PDFD-003` | P1 | Device | User selected Book Mode (or PDF Mode) | 1. Rotate screen portrait <-> landscape while reading PDF. | Selected mode should persist across configuration change without reverting to `PdfModeDialog`. *(Known defect `BUG-08`: `remember` instead of `rememberSaveable` resets `selectedMode` to `null`!)* | `PdfReaderScreen.kt:116` |

---

## 2. PDF Render Mode — Original Layout (`TC-PDFR-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-PDFR-001` | P0 | Device/UI | `digital_novel_10p.pdf` | 1. Select `"PDF Mode  (original layout)"`. | `"Rendering pages..."` loader appears; then `WebView` renders all 10 pages cleanly at `2x` bitmap resolution; TopAppBar shows book title and working `"Back"` arrow. | `PdfReaderScreen.kt:195-312` |
| `TC-PDFR-002` | P1 | Device | PDF Render Mode open | 1. Pinch-to-zoom in and out; pan horizontally and vertically. | `builtInZoomControls = true`, `displayZoomControls = false`, `useWideViewPort = true`, viewport `maximum-scale=5.0` allow smooth zoom up to 5x without on-screen zoom buttons. | `PdfReaderScreen.kt:213-216,290-296` |
| `TC-PDFR-003` | P0 | Stress/Device | `large_200p.pdf` (200+ pages) | 1. Open `large_200p.pdf` in PDF Mode and monitor heap (`adb shell dumpsys meminfo`). | Must NOT crash with `OutOfMemoryError` or exceed WebView `loadDataWithBaseURL` memory limits. *(High-risk defect `BUG-08`: currently encodes ALL pages to base64 JPEGs into one HTML string in RAM!)* | `PdfReaderScreen.kt:223-250` |
| `TC-PDFR-004` | P1 | Device | `corrupt.pdf`, `password_protected.pdf`, or revoked SAF URI | 1. Open invalid/missing PDF in PDF Mode. | Does not crash; `loading` becomes `false` in `finally`. *(Audit note: if `openFileDescriptor` returns `null` or throws, `htmlContent` stays `null` and shows blank white body with NO error message or Retry/Back prompt!)* | `PdfReaderScreen.kt:207-208,251-255,285-310` |
| `TC-PDFR-005` | P2 | Security | PDF with embedded JS/malicious links | 1. Render PDF in `PdfRenderView`. | `WebView.settings.javaScriptEnabled = false`; rendered as static raster `<img src='data:image/jpeg;base64,...'>`, preventing script execution. | `PdfReaderScreen.kt:245,291` |

---

## 3. SmartReflowEngine & TextPaginator (`TC-REFL-*`, `TC-PAG-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-REFL-001` | P0 | Unit | Raw text containing standalone page numbers `"1"`, `"42"`, `"9999"` and `"10000"` | 1. Call `SmartReflowEngine.process(rawText)`. | 1–4 digit standalone lines (`^\d{1,4}$`) are stripped; 5-digit numbers (`"10000"`) or numbers inside sentences are preserved. | `SmartReflowEngine.kt:34` |
| `TC-REFL-002` | P1 | Unit | Raw text where `"Book Title Header"` (<60 chars) repeats 3+ times vs 2 times, and a 70-char line repeats 5 times | 1. Call `SmartReflowEngine.process(rawText)`. | Lines `< 60` chars appearing `>= 3` times are removed as running headers/footers; lines appearing `< 3` times or `>= 60` chars are kept. | `SmartReflowEngine.kt:35` |
| `TC-REFL-003` | P1 | Unit | Hyphenated broken lines: `"wonder-\nful story"` | 1. Call `SmartReflowEngine.process("wonder-\nful story")`. | Expected: `"wonderful story"`. *(Known defect `BUG-01`: `cleanLines` strips `-` before `joinBrokenLines` checks `endsWith("-")`, producing `"wonder ful story"`!)* | `SmartReflowEngine.kt:36,54-62` |
| `TC-REFL-004` | P1 | Unit | Headings: `"CHAPTER ONE"`, `"Chapter 2: The Storm"`, `"PROLOGUE"`, `"Short Title"` vs normal 15-word sentence | 1. Call `SmartReflowEngine.process(rawText)`. | All-caps/numbered-chapter/short-no-period-no-comma lines become `TextBlock.Heading`; normal sentences become `TextBlock.Paragraph` chunked in groups of up to 4 sentences. | `SmartReflowEngine.kt:78-110` |
| `TC-REFL-005` | P1 | Unit | Empty string `""`, whitespace `"\n\n  "`, single word `"Hello"` | 1. Call `SmartReflowEngine.process(...)`. | `""` and whitespace return `emptyList()` without `NoSuchElementException`; `"Hello"` returns 1 block without crash. | `SmartReflowEngine.kt:18-23,103-109` |
| `TC-REFL-006` | P2 | Unit | `PdfTextExtractor.pagesToHtml` with HTML special chars (`<script>`, `&`, `"`) in `title` or body | 1. Call `pagesToHtml(pages, "<script>alert(1)</script>")`. | Verify HTML escaping / safe output and `<hr class='page-break'/>` insertion between non-blank pages. | `PdfTextExtractor.kt:54-140` |
| `TC-PAG-001` | P0 | Unit/Robolectric | Empty `blocks = emptyList()` | 1. Call `TextPaginator.paginate(emptyList(), measurer, 800, 1200, 16f)`. | Returns 1 `PageContent` containing `Paragraph("No content found.")` (never returns empty list, avoiding pager crash). | `TextPaginator.kt:96-100` |
| `TC-PAG-002` | P1 | Unit/Robolectric | 20 paragraphs, small vs large `fontSize` (`12f` vs `28f`) | 1. Paginate at `fontSize = 12f`, then at `28f` with same `pageWidth`/`pageHeight`. | `28f` produces strictly more pages than `12f`; no block is dropped or duplicated across pages. | `TextPaginator.kt:24-95` |
| `TC-PAG-003` | P1 | Unit/Robolectric | Single giant paragraph taller than `pageHeight` | 1. Paginate `[Paragraph(veryLongText)]`. | `currentPage.isEmpty()` branch ensures giant block is placed on its own page and loop terminates (no infinite loop). | `TextPaginator.kt:77-82` |
| `TC-PAG-004` | P2 | Unit | Invalid/tiny `pageWidth <= 0` or `pageHeight <= 0` (e.g., before layout) | 1. Call `TextPaginator.paginate(..., pageWidth = 0, pageHeight = 0, ...)`. | Must guard against negative/zero `Constraints(maxWidth)` crash (`IllegalArgumentException` if `pageWidth < 0`). | `TextPaginator.kt:64-68`, `PdfReaderScreen.kt:461-466` |

---

## 4. PDF Book Mode UI, Controls & State Persistence (`TC-PDFB-*`)

| ID | Pri | Layer | Preconditions / Data | Test Steps | Expected Result | Code Ref |
|---|---|---|---|---|---|---|
| `TC-PDFB-001` | P0 | Device/UI | `digital_novel_10p.pdf` | 1. Select `"Book Mode  (reflowed text)"`. | Shows `"Extracting text..."`, then `"Paginating..."`, then `HorizontalPager` displays Page 1 (`"1 / N"`) with overlay controls visible initially. | `PdfReaderScreen.kt:326,509-579` |
| `TC-PDFB-002` | P1 | UI/Device | Book Mode open (`showOverlay = true`) | 1. Tap center (`0.30..0.70 * width`). 2. Tap right (`> 0.70 * width`). 3. Tap left (`< 0.30 * width`). | Center tap hides overlay & shows compact top-right `"page / total"` badge + activates `ImmersiveMode`. Right tap advances page; left tap goes back (no-op on page 0 or last page). | `PdfReaderScreen.kt:552-602` |
| `TC-PDFB-003` | P1 | UI | Book Mode on page 1 of N | 1. Swipe horizontally left/right. 2. Check footer progress bar, `"% complete"`, `"pages left"`. | Progress equals `(currentPage + 1) / pages.size`, `"100% complete"` & `"0 pages left"` on last page. | `PdfReaderScreen.kt:689-725` |
| `TC-PDFB-004` | P1 | UI | Book Mode fontSize default `16` | 1. Tap smaller `"A"` down to `12`, try tapping again. 2. Tap larger `"A"` up to `28`, try tapping again. | Decrements by `1` down to floor `12` (`if (fontSize > 12f)`); increments by `1` up to ceiling `28` (`if (fontSize < 28f)`); triggers `"Paginating..."` and updates page count. | `PdfReaderScreen.kt:740-769,468-482` |
| `TC-PDFB-005` | P1 | UI/Device | Book Mode `smartReflow = true` (`"Smart"`) | 1. Tap `"Smart"` pill to toggle to `"Raw"`. 2. Tap again back to `"Smart"`. | `"Raw"` renders un-reflowed single `Paragraph` block; `"Smart"` restores cleaned headings & 4-sentence paragraphs. *(Audit note `BUG-08`: toggling re-reads PDF from URI without `try/catch`!)* | `PdfReaderScreen.kt:426-458,771-808` |
| `TC-PDFB-006` | P1 | UI | Book Mode overlay open | 1. Tap each of 4 theme dots: `"Day"`, `"Night"`, `"Sepia"`, `"Paper"`. | Background & text colors switch immediately (`#FAF8F5`/`#1A1208`, `#111418`/`#D4CDBE`, `#F5E6C8`/`#3B2E1A`, `#EDE0CC`/`#2C1F0E`); selected dot grows to `30.dp` with gold border. | `PdfReaderScreen.kt:814-853,885-902` |
| `TC-PDFB-007` | P0 | Device/Integration | PDF read to page 4, font `20`, theme `"sepia"` | 1. Press Back to Library. 2. Check Library card badge. 3. Reopen PDF in Book Mode. | Library card shows `"Page 5"`; reopening restores `fontSize = 20`, `theme = "sepia"`, jumps to page 4, and shows Toast `"Resumed · Page 5 · Sepia"`. | `PdfReaderScreen.kt:344-372,483-494`, `LibraryScreen.kt:381-395` |
| `TC-PDFB-008` | P1 | Device | PDF had `lastReadPage = 25` at `fontSize = 12`, then opened/saved at `fontSize = 28` or truncated file with only 10 pages | 1. Reopen Book Mode. | `savedPage.coerceAtMost(result.size - 1)` clamps target page to valid range without `IndexOutOfBoundsException`. | `PdfReaderScreen.kt:484` |
| `TC-PDFB-009` | P1 | Device | `scanned_image_only.pdf` (0 text characters) | 1. Open in Book Mode. | `SmartReflowEngine` returns empty -> `TextPaginator` falls back to `"No content found."` (or stays empty if `rawBlocks.isEmpty()`! *Audit check: if `rawBlocks` is empty, `LaunchedEffect(rawBlocks)` at line 470 returns early so `pages` stays `emptyList()` -> blank screen!*). | `PdfReaderScreen.kt:402-406,470,547` |
| `TC-PDFB-010` | P1 | Device | `password_protected.pdf`, `corrupt.pdf`, or deleted file | 1. Open in Book Mode. | Catches exception and displays red `errorMessage` (`"Could not read PDF: ..."` / `"Could not open file."`) + `"Go Back"` button. | `PdfReaderScreen.kt:380-422,529-545` |
| `TC-PDFB-011` | P2 | UI | Long-press text inside `BookPage` | 1. Long-press paragraph text in Book Mode. | `SelectionContainer` allows native Android text selection & copy. | `PdfReaderScreen.kt:950-962` |
