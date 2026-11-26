package com.kindlevibe.reader.reader

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.readium.r2.shared.publication.Locator
import org.readium.r2.shared.util.Url
import org.readium.r2.shared.util.mediatype.MediaType
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LocatorCodecTest {

    @Test
    fun `TC-DB-006 encode and decode preserve locator fields`() {
        val original = Locator(
            href = Url("chapter1.xhtml")!!,
            mediaType = MediaType.XHTML,
            title = "Chapter 1",
            locations = Locator.Locations(
                progression = 0.35,
                position = 4,
                totalProgression = 0.52
            ),
            text = Locator.Text(
                before = "Before ",
                highlight = "target quote",
                after = " after"
            )
        )

        val encoded = LocatorCodec.encode(original)
        val decoded = LocatorCodec.decode(encoded)

        assertNotNull(decoded)
        assertEquals(original, decoded)
        assertEquals(0.52, decoded!!.locations.totalProgression!!, 0.0001)
    }

    @Test
    fun `TC-DB-007 decode returns null safely on invalid JSON inputs`() {
        assertNull(LocatorCodec.decode(""))
        assertNull(LocatorCodec.decode("{broken-json"))
        assertNull(LocatorCodec.decode("null"))
        assertNull(LocatorCodec.decode("{}"))
    }
}
