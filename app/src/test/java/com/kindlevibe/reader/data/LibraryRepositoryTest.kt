package com.kindlevibe.reader.data

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.kindlevibe.reader.core.Result
import com.kindlevibe.reader.data.db.AppDb
import com.kindlevibe.reader.data.repo.BookStorage
import com.kindlevibe.reader.data.repo.LibraryRepository
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LibraryRepositoryTest {

    private lateinit var context: Context
    private lateinit var db: AppDb
    private lateinit var repo: LibraryRepository
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .allowMainThreadQueries()
            .build()
        repo = LibraryRepository(db.bookDao(), context)
        tempDir = File(context.cacheDir, "test_imports").apply { mkdirs() }
    }

    @After
    fun tearDown() {
        db.close()
        tempDir.deleteRecursively()
        File(context.filesDir, "books").deleteRecursively()
        File(context.filesDir, "covers").deleteRecursively()
    }

    @Test
    fun `importBook copies pdf locally and BookStorage resolves local copy over dead external uri`() = runTest {
        val samplePdf = File(tempDir, "notes.pdf").apply {
            writeBytes("%PDF-1.4\n%fake-pdf\n".toByteArray())
        }
        val result = repo.importBook(Uri.fromFile(samplePdf))
        assertTrue(result is Result.Success)
        val book = (result as Result.Success).data
        assertEquals("pdf", book.fileType)

        val localCopy = BookStorage.localBookFile(context, book.id, "pdf")
        assertTrue(localCopy.exists())

        val resolved = BookStorage.resolveReadableUri(context, book)
        assertEquals("file", resolved.scheme)
        assertEquals(Uri.fromFile(localCopy), resolved)
    }

    @Test
    fun `importBook accepts epub extension and rejects unsupported extension`() = runTest {
        val sampleEpub = File(tempDir, "novel.epub").apply {
            writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04))
        }
        val epubResult = repo.importBook(Uri.fromFile(sampleEpub))
        assertTrue(epubResult is Result.Success)
        assertEquals("epub", (epubResult as Result.Success).data.fileType)

        val sampleTxt = File(tempDir, "plain.txt").apply { writeText("hello") }
        val txtResult = repo.importBook(Uri.fromFile(sampleTxt))
        assertTrue(txtResult is Result.Error)
    }

    @Test
    fun `relinkBook updates local file and removeBook cleans stored assets`() = runTest {
        val first = File(tempDir, "first.pdf").apply { writeText("OLD") }
        val imported = (repo.importBook(Uri.fromFile(first)) as Result.Success).data

        val replacement = File(tempDir, "second.pdf").apply { writeText("NEW_CONTENT") }
        val relinked = repo.relinkBook(imported.id, Uri.fromFile(replacement))
        assertTrue(relinked is Result.Success)

        val localCopy = BookStorage.localBookFile(context, imported.id, "pdf")
        assertEquals("NEW_CONTENT", localCopy.readText())

        repo.removeBook(imported.id)
        assertFalse(localCopy.exists())
    }
}
