# ARCHITECTURE.md — KindleVibe Reader

## 1. High-Level Architecture & Navigation
```mermaid
flowchart TD
    Main["MainActivity (Splash + EdgeToEdge)"] --> Nav["NavGraph"]
    Nav -->|"library"| LibUI["LibraryScreen"]
    Nav -->|"reader/{bookId}"| EpubUI["ReaderScreen"]
    Nav -->|"pdf_reader/{bookId}"| PdfUI["PdfReaderScreen (No ViewModel!)"]
    Nav -->|"settings"| SetUI["SettingsScreen (Stub)"]
    Nav -->|"about"| AbUI["AboutScreen (Unreachable)"]

    LibUI --> LibVM["LibraryViewModel"]
    LibVM --> LibRepo["LibraryRepository"]
    LibRepo --> BookDao["BookDao"]
    LibRepo --> Readium["ReadiumInit (Cover Extraction)"]
    LibRepo --> PdfBox["PDDocument (PDF Metadata)"]

    EpubUI --> ReadVM["ReaderViewModel"]
    ReadVM --> ReadRepo["ReaderRepository"]
    ReadVM --> BookDao
    ReadVM --> BmkDao["BookmarkDao"]
    ReadVM --> Prefs["PreferencesStore (DataStore)"]
    ReadVM --> Readium

    PdfUI -->|"Direct DB access!"| BookDao
    PdfUI --> PdfBox
    PdfUI --> Reflow["SmartReflowEngine"]
    PdfUI --> Paginator["TextPaginator"]
```

## 2. Database Schema (`AppDb` — Version 8, `"kindlevibe.db"`)
- **Registered Entities in `AppDb.kt`:**
  1. `books` (`com.kindlevibe.reader.data.db.entities.BookEntity`):
     - `id: String` (PK), `uri: String` (Unique Index), `title: String?`, `author: String?`, `lastReadAt: Long`, `addedAt: Long`, `progress: Double`, `readingTimeSeconds: Long`, `lastOpenedAt: Long?`, `lastLocatorJson: String?`, `lastProgress: Double?`, `fileType: String`, `lastReadPage: Int`, `lastFontSize: Float`, `lastTheme: String` (`@Ignore var coverPath: String?`).
  2. `bookmarks` (`com.kindlevibe.reader.data.db.BookmarkEntity`):
     - `id: String` (PK), `bookId: String`, `locatorJson: String`, `highlightText: String?`, `highlightColor: String?`, `note: String?`, `chapterTitle: String?`, `createdAt: Long`.
- **Schema Conflict / Tech Debt Note:**
  - `Entities.kt` defines an **unused** `com.kindlevibe.reader.data.db.entities.BookmarkEntity` (with ForeignKey `CASCADE`) and `ReadingSessionEntity`, whereas `AppDb` resolves `BookmarkEntity` to `com.kindlevibe.reader.data.db.BookmarkEntity` (same package, **no ForeignKey**).
  - `exportSchema = false` and `.fallbackToDestructiveMigration()` are enabled in `AppDb.kt` (`app/schemas/.../1.json` and `2.json` are stale).

## 3. DataStore Schema (`user_prefs`)
| Key | Type | Default | Used By |
|---|---|---|---|
| `theme` | `String` | `"day"` | `ReaderScreen`, `PreferencesMapper` (`day`/`sepia`/`night`/`paper`) |
| `font_size` | `Float` | `1.0f` | `ReaderOverlay` (`0.5f..3.0f`), `PreferencesMapper` |
| `line_height` | `Float` | `1.4f` | `ReaderOverlay` (`1.0f..2.5f`), `PreferencesMapper` |
| `page_margins` | `Float` | `1.0f` | `PreferencesMapper` (no UI control yet) |
| `paged_mode` | `Boolean` | `true` | Ignored (`PreferencesMapper` hardcodes `scroll = false`) |

## 4. UI Design Tokens (`ui/theme/`)
- **Brand:** `InkBlue (#1B2B4B)`, `InkBlueDark (#0F1C32)`, `GoldAccent (#D4A843)`, `GoldLight (#EDD07A)`, `CreamWhite (#F8F4EF)`, `SoftGray (#E8E4DF)`
- **Surfaces:** `SurfaceLight (#FFFBF7)`, `SurfaceDark (#121820)`, `CardLight (#FFFFFF)`, `CardDark (#1E2732)`
- **Reader Themes:** Day (`#FAF8F5` / `#1A1208`), Night (`#111418` / `#D4CDBE`), Sepia (`#F5E6C8` / `#3B2E1A`), Paper (`#EDE0CC` / `#2C1F0E`)
- **Typography:** `AppTypography` (`displayLarge` 32sp, `headlineLarge` 24sp, `headlineMedium` 20sp, `titleLarge` 18sp, `titleMedium` 15sp, `bodyLarge` 14sp, `labelSmall` 11sp).
