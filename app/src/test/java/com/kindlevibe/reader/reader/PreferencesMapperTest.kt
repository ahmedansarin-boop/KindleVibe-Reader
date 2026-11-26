package com.kindlevibe.reader.reader

import android.app.Application
import com.kindlevibe.reader.data.prefs.UserPrefs
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.navigator.preferences.Color
import org.readium.r2.navigator.preferences.Theme
import org.readium.r2.shared.ExperimentalReadiumApi
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalReadiumApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PreferencesMapperTest {

    @Test
    fun `TC-PREF-004 maps day sepia night paper and unknown themes accurately`() {
        val day = PreferencesMapper.toEpubPreferences(UserPrefs("day", 1.2f, 1.5f, 1.1f, true))
        assertEquals(Theme.LIGHT, day.theme)
        assertEquals(Color(0xFFFAF8F5.toInt()), day.backgroundColor)
        assertEquals(Color(0xFF1A1208.toInt()), day.textColor)
        assertEquals(1.2, day.fontSize!!, 0.01)
        assertEquals(1.5, day.lineHeight!!, 0.01)
        assertEquals(1.1, day.pageMargins!!, 0.01)
        assertEquals(false, day.publisherStyles)

        val sepia = PreferencesMapper.toEpubPreferences(UserPrefs("sepia", 1.0f, 1.4f, 1.0f, true))
        assertEquals(Theme.SEPIA, sepia.theme)
        assertEquals(Color(0xFFF5E6C8.toInt()), sepia.backgroundColor)

        val night = PreferencesMapper.toEpubPreferences(UserPrefs("night", 1.0f, 1.4f, 1.0f, true))
        assertEquals(Theme.DARK, night.theme)
        assertEquals(Color(0xFF111418.toInt()), night.backgroundColor)
        assertEquals(Color(0xFFD4CDBE.toInt()), night.textColor)

        val paper = PreferencesMapper.toEpubPreferences(UserPrefs("paper", 1.0f, 1.4f, 1.0f, true))
        assertEquals(Theme.LIGHT, paper.theme)
        assertEquals(Color(0xFFEDE0CC.toInt()), paper.backgroundColor)

        val unknown = PreferencesMapper.toEpubPreferences(UserPrefs("unknown", 1.0f, 1.4f, 1.0f, true))
        assertEquals(Theme.LIGHT, unknown.theme)
        assertEquals(Color(0xFFFAF8F5.toInt()), unknown.backgroundColor)
    }

    @Test
    fun `TC-OVL-005 BUG-02 scroll flag reflects pagedMode preference`() {
        val paged = PreferencesMapper.toEpubPreferences(UserPrefs("day", 1.0f, 1.4f, 1.0f, pagedMode = true))
        val scrolled = PreferencesMapper.toEpubPreferences(UserPrefs("day", 1.0f, 1.4f, 1.0f, pagedMode = false))
        assertEquals(false, paged.scroll)
        assertEquals(true, scrolled.scroll)
    }
}
