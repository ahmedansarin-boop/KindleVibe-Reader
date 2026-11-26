package com.kindlevibe.reader.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.kindlevibe.reader.data.prefs.PreferencesStore
import com.kindlevibe.reader.data.prefs.UserPrefs
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PreferencesStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `TC-PREF-001 and TC-PREF-002 emit defaults update keys and resetAll`() = runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { tempFolder.newFile("user_prefs_test.preferences_pb") }
        )
        val store = PreferencesStore(dataStore)

        assertEquals(UserPrefs("day", 1.0f, 1.4f, 1.0f, true), store.prefsFlow.first())

        store.updateTheme("night")
        store.updateFontSize(2.2f)
        store.updateLineHeight(1.8f)
        store.updatePageMargins(1.5f)
        store.updatePagedMode(false)

        assertEquals(UserPrefs("night", 2.2f, 1.8f, 1.5f, false), store.prefsFlow.first())

        store.resetAll()
        assertEquals(UserPrefs("day", 1.0f, 1.4f, 1.0f, true), store.prefsFlow.first())
    }

    @Test
    fun `TC-PREF-003 falls back to default UserPrefs when DataStore throws IOException`() = runTest {
        val failingDataStore = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("corrupt store") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                throw UnsupportedOperationException()
        }
        val store = PreferencesStore(failingDataStore)
        assertEquals(UserPrefs("day", 1.0f, 1.4f, 1.0f, true), store.prefsFlow.first())
    }
}
