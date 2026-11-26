package com.kindlevibe.reader.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.kindlevibe.reader.reader.SmartReflowEngine
import com.kindlevibe.reader.reader.TextPaginator

data class PdfThemePalette(val bg: Color, val text: Color)

fun pdfThemeColors(theme: String): PdfThemePalette = when (theme) {
    "night" -> PdfThemePalette(Color(0xFF111418), Color(0xFFD4CDBE))
    "sepia" -> PdfThemePalette(Color(0xFFF5E6C8), Color(0xFF3B2E1A))
    "paper" -> PdfThemePalette(Color(0xFFEDE0CC), Color(0xFF2C1F0E))
    else    -> PdfThemePalette(Color(0xFFFAF8F5), Color(0xFF1A1208))
}

@Composable
fun ThemeDot(
    color: Color,
    border: Color,
    selected: Boolean,
    label: String = "Theme",
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(if (selected) 30.dp else 24.dp)
            .clip(CircleShape)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) Color(0xFFD4A843) else border,
                shape = CircleShape
            )
            .background(color)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label }
    )
}

@Composable
fun BookPage(
    page: TextPaginator.PageContent,
    fontSize: Float,
    theme: String,
    modifier: Modifier = Modifier
) {
    val palette = pdfThemeColors(theme)
    val topPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp
    val bottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 28.dp

    Box(modifier = modifier.fillMaxSize().background(palette.bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(top = topPadding, bottom = bottomPadding, start = 22.dp, end = 22.dp)
        ) {
            var isFirstBlock = true
            page.blocks.forEachIndexed { index, block ->
                when (block) {
                    is SmartReflowEngine.TextBlock.Heading -> {
                        Spacer(Modifier.height((fontSize * 1.2f).dp))
                        Text(
                            text = block.text,
                            style = TextStyle(
                                fontFamily = FontFamily.Serif,
                                fontSize = (fontSize * 1.2f).sp,
                                fontWeight = FontWeight.Bold,
                                lineHeight = (fontSize * 2.0f).sp,
                                textAlign = TextAlign.Center,
                                color = palette.text,
                                letterSpacing = 0.08.em
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height((fontSize * 0.8f).dp))
                        isFirstBlock = true
                    }
                    is SmartReflowEngine.TextBlock.Paragraph -> {
                        if (index > 0) {
                            Spacer(Modifier.height((fontSize * 0.35f).dp))
                        }
                        val annotated = buildAnnotatedString {
                            if (!isFirstBlock) append("\u2003\u2003")
                            append(block.text)
                        }
                        SelectionContainer {
                            Text(
                                text = annotated,
                                style = TextStyle(
                                    fontFamily = FontFamily.Serif,
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize * 1.85f).sp,
                                    textAlign = TextAlign.Justify,
                                    color = palette.text
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        isFirstBlock = false
                    }
                }
            }
        }
    }
}
