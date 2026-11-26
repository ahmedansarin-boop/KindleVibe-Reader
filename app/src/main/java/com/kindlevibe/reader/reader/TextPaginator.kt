package com.kindlevibe.reader.reader

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

object TextPaginator {

    data class PageContent(
        val blocks: List<SmartReflowEngine.TextBlock>
    )

    /**
     * Splits List<TextBlock> into pages that fit
     * exactly on screen at the given fontSize.
     *
     * Called on Dispatchers.Default — NOT on UI thread.
     * Re-called automatically when fontSize changes.
     */
    fun paginate(
        blocks: List<SmartReflowEngine.TextBlock>,
        measurer: TextMeasurer,
        pageWidth: Int,
        pageHeight: Int,
        fontSize: Float,
        density: Density = Density(1f)
    ): List<PageContent> {
        val pages = mutableListOf<PageContent>()
        var currentPage = mutableListOf<SmartReflowEngine.TextBlock>()
        var usedHeight = 0

        val paraStyle = TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = fontSize.sp,
            lineHeight = (fontSize * 1.85f).sp,
            textAlign = TextAlign.Justify
        )
        val headingStyle = TextStyle(
            fontFamily = FontFamily.Serif,
            fontSize = (fontSize * 1.2f).sp,
            fontWeight = FontWeight.Bold,
            lineHeight = (fontSize * 2.0f).sp,
            letterSpacing = 0.08.em,
            textAlign = TextAlign.Center
        )

        val headingSpacingPx = with(density) {
            ((fontSize * 1.2f).dp + (fontSize * 0.8f).dp).roundToPx()
        }
        val paraSpacingPx = with(density) { (fontSize * 0.35f).dp.roundToPx() }

        for (block in blocks) {
            val style = when (block) {
                is SmartReflowEngine.TextBlock.Heading -> headingStyle
                is SmartReflowEngine.TextBlock.Paragraph -> paraStyle
            }
            val needsIndent = block is SmartReflowEngine.TextBlock.Paragraph &&
                currentPage.lastOrNull() is SmartReflowEngine.TextBlock.Paragraph
            val rawText = when (block) {
                is SmartReflowEngine.TextBlock.Heading -> block.text
                is SmartReflowEngine.TextBlock.Paragraph ->
                    if (needsIndent) "\u2003\u2003${block.text}" else block.text
            }
            val spacingHeight = when {
                block is SmartReflowEngine.TextBlock.Heading -> headingSpacingPx
                currentPage.isNotEmpty() -> paraSpacingPx
                else -> 0
            }

            val measured = measurer.measure(
                text = rawText,
                style = style,
                constraints = Constraints(maxWidth = pageWidth)
            )
            val blockHeight = measured.size.height + spacingHeight

            when {
                usedHeight + blockHeight <= pageHeight -> {
                    currentPage.add(block)
                    usedHeight += blockHeight
                }

                currentPage.isEmpty() -> {
                    currentPage.add(block)
                    pages.add(PageContent(currentPage.toList()))
                    currentPage = mutableListOf()
                    usedHeight = 0
                }

                else -> {
                    pages.add(PageContent(currentPage.toList()))
                    currentPage = mutableListOf(block)
                    val freshText = when (block) {
                        is SmartReflowEngine.TextBlock.Heading -> block.text
                        is SmartReflowEngine.TextBlock.Paragraph -> block.text
                    }
                    val freshMeasured = measurer.measure(
                        text = freshText,
                        style = style,
                        constraints = Constraints(maxWidth = pageWidth)
                    )
                    val freshSpacing = if (block is SmartReflowEngine.TextBlock.Heading) headingSpacingPx else 0
                    usedHeight = freshMeasured.size.height + freshSpacing
                }
            }
        }

        if (currentPage.isNotEmpty()) {
            pages.add(PageContent(currentPage.toList()))
        }

        return pages.ifEmpty {
            listOf(PageContent(listOf(
                SmartReflowEngine.TextBlock.Paragraph("No content found.")
            )))
        }
    }
}
