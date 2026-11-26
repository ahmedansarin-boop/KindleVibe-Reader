package com.kindlevibe.reader.reader

import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextPaginatorTest {

    @Test
    fun `empty blocks fallback returns single page placeholder`() {
        val measurer = mockk<TextMeasurer>()
        val pages = TextPaginator.paginate(
            blocks = emptyList(),
            measurer = measurer,
            pageWidth = 600,
            pageHeight = 800,
            fontSize = 16f
        )
        assertEquals(1, pages.size)
        val first = pages[0].blocks[0] as SmartReflowEngine.TextBlock.Paragraph
        assertEquals("No content found.", first.text)
    }

    @Test
    fun `splits blocks across pages based on measured height and font scale`() {
        val measurer = mockk<TextMeasurer>()
        every {
            measurer.measure(
                text = any<String>(),
                style = any<TextStyle>(),
                overflow = any(),
                softWrap = any(),
                maxLines = any(),
                constraints = any<Constraints>(),
                layoutDirection = any(),
                density = any(),
                fontFamilyResolver = any(),
                skipCache = any()
            )
        } answers {
            val style = arg<TextStyle>(1)
            val result = mockk<TextLayoutResult>()
            val height = if (style.fontSize.value > 18f) 420 else 220
            every { result.size } returns IntSize(600, height)
            result
        }

        val blocks = listOf(
            SmartReflowEngine.TextBlock.Heading("Chapter 1"),
            SmartReflowEngine.TextBlock.Paragraph("First paragraph"),
            SmartReflowEngine.TextBlock.Paragraph("Second paragraph"),
            SmartReflowEngine.TextBlock.Paragraph("Third paragraph")
        )

        val compact = TextPaginator.paginate(blocks, measurer, 600, 700, fontSize = 14f, density = Density(1f))
        val large = TextPaginator.paginate(blocks, measurer, 600, 700, fontSize = 22f, density = Density(1f))

        assertTrue(compact.size >= 2)
        assertTrue(large.size >= compact.size)
        assertEquals(blocks.size, compact.sumOf { it.blocks.size })
    }
}
