package com.kindlevibe.reader.reader

import com.kindlevibe.reader.reader.SmartReflowEngine.TextBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartReflowEngineTest {

    @Test
    fun `TC-REFL-001 strips 1 to 4 digit page numbers but preserves 5 digit numbers`() {
        val raw = "1\nFirst paragraph line.\n42\n9999\n10000"
        val blocks = SmartReflowEngine.process(raw)
        val joined = blocks.joinToString(" ") {
            when (it) {
                is TextBlock.Heading -> it.text
                is TextBlock.Paragraph -> it.text
            }
        }
        assertFalse(joined.contains(" 42 "))
        assertFalse(joined.contains(" 9999"))
        assertTrue(joined.contains("10000"))
    }

    @Test
    fun `TC-REFL-002 strips repeating short headers appearing 3+ times`() {
        val raw = buildString {
            appendLine("KindleVibe Header")
            appendLine("Alpha sentence one.")
            appendLine("KindleVibe Header")
            appendLine("Beta sentence two.")
            appendLine("KindleVibe Header")
            appendLine("Gamma sentence three.")
            appendLine("Rare Footer")
            appendLine("Rare Footer")
        }
        val blocks = SmartReflowEngine.process(raw)
        val combined = blocks.filterIsInstance<TextBlock.Paragraph>().joinToString(" ") { it.text }
        assertFalse(combined.contains("KindleVibe Header"))
        assertTrue(combined.contains("Rare Footer"))
    }

    @Test
    fun `TC-REFL-003 BUG-01 rejoins hyphenated words without injecting spaces`() {
        val raw = "This is a wonder-\nful offline book test."
        val blocks = SmartReflowEngine.process(raw)
        assertEquals(listOf(TextBlock.Paragraph("This is a wonderful offline book test.")), blocks)
    }

    @Test
    fun `TC-REFL-004 separates strong headings even without surrounding blank lines`() {
        val raw = """
            CHAPTER ONE
            KindleVibe Test Header
            This is a wonder-
            ful story.
            KindleVibe Test Header
            Second sentence here.
            KindleVibe Test Header
            EPILOGUE
            Closing sentence.
        """.trimIndent()

        val blocks = SmartReflowEngine.process(raw)
        assertEquals(TextBlock.Heading("CHAPTER ONE"), blocks[0])
        assertTrue(blocks.any { it == TextBlock.Heading("EPILOGUE") })
        val body = blocks.filterIsInstance<TextBlock.Paragraph>().joinToString(" ") { it.text }
        assertTrue(body.contains("wonderful story."))
        assertTrue(body.contains("Closing sentence."))
    }

    @Test
    fun `TC-REFL-004b chunks long paragraphs into groups of at most 4 sentences`() {
        val raw = "One. Two. Three. Four. Five. Six."
        val blocks = SmartReflowEngine.process(raw)
        assertEquals(2, blocks.size)
        assertEquals(TextBlock.Paragraph("One. Two. Three. Four."), blocks[0])
        assertEquals(TextBlock.Paragraph("Five. Six."), blocks[1])
    }

    @Test
    fun `TC-REFL-005 handles empty and whitespace input safely`() {
        assertTrue(SmartReflowEngine.process("").isEmpty())
        assertTrue(SmartReflowEngine.process("   \n\n  \t ").isEmpty())
        assertEquals(listOf(TextBlock.Heading("Hello")), SmartReflowEngine.process("Hello"))
    }
}
