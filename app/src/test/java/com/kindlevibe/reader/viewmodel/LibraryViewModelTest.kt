package com.kindlevibe.reader.viewmodel

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.kindlevibe.reader.data.db.AppDb
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.data.prefs.SortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LibraryViewModelTest {

    private lateinit var app: Application
    private lateinit var db: AppDb

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        app = ApplicationProvider.getApplicationContext()
        db = AppDb.getInstance(app)
        runBlocking(Dispatchers.IO) { db.clearAllTables() }
    }

    @After
    fun tearDown() {
        runBlocking(Dispatchers.IO) { db.clearAllTables() }
        Dispatchers.resetMain()
    }

    @Test
    fun `TC-LIB-001 to TC-LIB-005 filter by title or author and sort across all SortOrders`() = runTest {
        val dao = db.bookDao()
        withContext(Dispatchers.IO) {
            dao.insert(BookEntity("1", "u1", "beta C++", "Alice", lastReadAt = 300L, addedAt = 100L, progress = 0.2))
            dao.insert(BookEntity("2", "u2", "Alpha (100%)", "Zed", lastReadAt = 100L, addedAt = 300L, progress = 0.9))
            dao.insert(BookEntity("3", "u3", null, null, lastReadAt = 200L, addedAt = 50L, progress = 0.5))
        }

        val vm = LibraryViewModel(app)
        vm.books.test {
            var items = awaitItem()
            while (items.isEmpty()) {
                items = awaitItem()
            }
            // Default SortOrder.LAST_READ descending: 1 (300), 3 (200), 2 (100)
            assertEquals(listOf("1", "3", "2"), items.map { it.id })

            vm.setSortOrder(SortOrder.TITLE)
            assertEquals(listOf("3", "2", "1"), awaitItem().map { it.id })

            vm.setSortOrder(SortOrder.DATE_ADDED)
            assertEquals(listOf("2", "1", "3"), awaitItem().map { it.id })

            vm.setSortOrder(SortOrder.PROGRESS)
            assertEquals(listOf("2", "3", "1"), awaitItem().map { it.id })

            vm.setSearchQuery("ZED")
            assertEquals(listOf("2"), awaitItem().map { it.id })

            vm.setSearchQuery("c++")
            assertEquals(listOf("1"), awaitItem().map { it.id })

            vm.setSearchQuery("missing_xyz")
            assertEquals(emptyList<String>(), awaitItem().map { it.id })

            cancelAndIgnoreRemainingEvents()
        }
    }
}
