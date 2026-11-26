package com.kindlevibe.reader.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.kindlevibe.reader.data.db.AppDb
import com.kindlevibe.reader.data.db.BookmarkEntity
import com.kindlevibe.reader.data.db.Migrations
import com.kindlevibe.reader.data.db.ReadingState
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.data.repo.ReaderRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BookDaoAndRepoTest {

    private lateinit var db: AppDb

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `TC-DB-001 and TC-DB-002 enforce URI ignore conflict and accumulate state`() = runTest {
        val dao = db.bookDao()
        val first = BookEntity(id = "b1", uri = "content://books/1", title = "Book 1", author = "A1")
        val duplicateUri = BookEntity(id = "b2", uri = "content://books/1", title = "Book 2", author = "A2")

        dao.insert(first)
        dao.insert(duplicateUri)

        assertEquals("b1", dao.getByUri("content://books/1")?.id)

        dao.updateLastRead("b1", 1000L)
        dao.addReadingTime("b1", 30L)
        dao.addReadingTime("b1", 45L)
        dao.updateReadingState("b1", page = 4, fontSize = 20f, theme = "sepia")

        val loaded = dao.getById("b1")!!
        assertEquals(1000L, loaded.lastReadAt)
        assertEquals(75L, loaded.readingTimeSeconds)
        assertEquals(ReadingState(4, 20f, "sepia"), dao.getReadingState("b1"))
    }

    @Test
    fun `TC-DB-003 filters bookmarks vs highlights and cascades delete`() = runTest {
        db.bookDao().insert(BookEntity(id = "b1", uri = "content://books/1", title = "Book 1", author = null))
        val bmkDao = db.bookmarkDao()
        bmkDao.insert(BookmarkEntity("1", "b1", "{}", null, null, null, "Ch 1", 100L))
        bmkDao.insert(BookmarkEntity("2", "b1", "{}", "Quote", "yellow", null, "Ch 2", 200L))

        assertEquals(2, bmkDao.getBookmarksForBook("b1").first().size)
        assertEquals(1, bmkDao.getHighlightsForBook("b1").first().size)
        assertEquals(1, bmkDao.getBookmarksOnlyForBook("b1").first().size)

        db.bookDao().deleteById("b1")
        assertTrue(bmkDao.getBookmarksForBook("b1").first().isEmpty())
    }

    @Test
    fun `MIGRATION_8_9 preserves books and valid bookmarks while dropping orphans`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_8_9_test.db"
        File(context.getDatabasePath(dbName).path).delete()

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(8) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `books` (
                                `id` TEXT NOT NULL PRIMARY KEY,
                                `uri` TEXT NOT NULL,
                                `title` TEXT NOT NULL,
                                `author` TEXT,
                                `lastReadAt` INTEGER NOT NULL,
                                `addedAt` INTEGER NOT NULL,
                                `progress` REAL NOT NULL,
                                `readingTimeSeconds` INTEGER NOT NULL,
                                `lastOpenedAt` INTEGER,
                                `lastLocatorJson` TEXT,
                                `lastProgress` REAL,
                                `fileType` TEXT NOT NULL,
                                `lastReadPage` INTEGER NOT NULL,
                                `lastFontSize` REAL NOT NULL,
                                `lastTheme` TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS `bookmarks` (
                                `id` TEXT NOT NULL PRIMARY KEY,
                                `bookId` TEXT NOT NULL,
                                `locatorJson` TEXT NOT NULL,
                                `highlightText` TEXT,
                                `highlightColor` TEXT,
                                `note` TEXT,
                                `chapterTitle` TEXT,
                                `createdAt` INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val rawDb = helper.writableDatabase
        rawDb.execSQL(
            "INSERT INTO `books` VALUES ('b1','content://p1','My PDF','Auth',100,90,0.2,10,NULL,NULL,NULL,'pdf',3,16.0,'day')"
        )
        rawDb.execSQL("INSERT INTO `bookmarks` VALUES ('bm_valid','b1','{}',NULL,NULL,NULL,'Ch 1',10)")
        rawDb.execSQL("INSERT INTO `bookmarks` VALUES ('bm_orphan','missing_book','{}',NULL,NULL,NULL,'Orphan',20)")

        Migrations.MIGRATION_8_9.migrate(rawDb)

        rawDb.query("SELECT COUNT(*) FROM `books`").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(1, c.getInt(0))
        }
        rawDb.query("SELECT `id` FROM `bookmarks`").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("bm_valid", c.getString(0))
            assertEquals(false, c.moveToNext())
        }
        helper.close()
        File(context.getDatabasePath(dbName).path).delete()
    }

    @Test
    fun `TC-PRG-005 BUG-06 ReaderRepository prefers totalProgression over chapter progression`() = runTest {
        val dao = db.bookDao()
        dao.insert(BookEntity(id = "b1", uri = "content://books/1", title = "EPUB", author = null))
        val repo = ReaderRepository(dao)

        val multiChapter = Locator(
            href = Url("ch5.xhtml")!!,
            mediaType = MediaType.XHTML,
            locations = Locator.Locations(progression = 0.10, totalProgression = 0.68)
        )
        repo.saveLocator("b1", multiChapter)

        val saved = repo.getBook("b1")!!
        assertEquals(0.68, saved.progress, 0.0001)
        assertNotNull(repo.loadLocator(saved))
    }
}
