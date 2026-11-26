package com.kindlevibe.reader.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kindlevibe.reader.ui.theme.GoldAccent
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderOverlay(
    title: String,
    currentTheme: String,
    onThemeChange: (String) -> Unit,
    fontSize: Float,
    onFontSizeChange: (Float) -> Unit,
    lineHeight: Float,
    onLineHeightChange: (Float) -> Unit,
    pagedMode: Boolean,
    onPagedModeChange: (Boolean) -> Unit,
    onSearchClick: () -> Unit,
    onBookmarkClick: () -> Unit,
    onBookmarksListClick: () -> Unit,
    onTocClick: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = currentTheme == "night"
    val overlayBg = if (isNight) Color(0xFF171F28) else MaterialTheme.colorScheme.surface
    val overlayFg = if (isNight) Color(0xFFECE7DD) else MaterialTheme.colorScheme.onSurface
    val borderColor = if (isNight) Color(0xFF283341) else MaterialTheme.colorScheme.outlineVariant
    val cleanTitle = title.removeSuffix(".epub").removeSuffix(".pdf").ifBlank { "Book" }

    Surface(
        shape = RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp),
        color = overlayBg,
        contentColor = overlayFg,
        tonalElevation = 4.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            TopAppBar(
                title = {
                    Text(
                        text = cleanTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = overlayBg,
                    titleContentColor = overlayFg,
                    navigationIconContentColor = overlayFg,
                    actionIconContentColor = overlayFg
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search in book")
                    }
                    IconButton(onClick = onBookmarkClick) {
                        Icon(Icons.Outlined.BookmarkBorder, contentDescription = "Bookmark this page")
                    }
                    IconButton(onClick = onBookmarksListClick) {
                        Icon(Icons.Outlined.Bookmarks, contentDescription = "View bookmarks")
                    }
                    IconButton(onClick = onTocClick) {
                        Icon(
                            Icons.AutoMirrored.Outlined.FormatListBulleted,
                            contentDescription = "Table of contents"
                        )
                    }
                }
            )

            HorizontalDivider(color = borderColor)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(
                        Triple("day", Color(0xFFFAF8F5), "Day"),
                        Triple("paper", Color(0xFFEDE0CC), "Paper"),
                        Triple("sepia", Color(0xFFF5E6C8), "Sepia"),
                        Triple("night", Color(0xFF111418), "Night")
                    ).forEach { (value, color, label) ->
                        val selected = currentTheme == value
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onThemeChange(value) }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                .semantics { contentDescription = "$label theme" }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 30.dp else 26.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) GoldAccent else overlayFg.copy(alpha = 0.25f),
                                        shape = CircleShape
                                    )
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) GoldAccent else overlayFg.copy(alpha = 0.72f),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Font Size: ${String.format(Locale.US, "%.1f", fontSize)}x",
                            style = MaterialTheme.typography.labelMedium,
                            color = overlayFg.copy(alpha = 0.85f)
                        )
                    }
                    Slider(
                        value = fontSize,
                        onValueChange = onFontSizeChange,
                        valueRange = 0.5f..3.0f,
                        steps = 24,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column {
                    Text(
                        text = "Line Height: ${String.format(Locale.US, "%.1f", lineHeight)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = overlayFg.copy(alpha = 0.85f)
                    )
                    Slider(
                        value = lineHeight,
                        onValueChange = onLineHeightChange,
                        valueRange = 1.0f..2.5f,
                        steps = 14,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Page turn",
                        style = MaterialTheme.typography.labelMedium,
                        color = overlayFg.copy(alpha = 0.85f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = pagedMode,
                            onClick = { onPagedModeChange(true) },
                            label = { Text("Paged") }
                        )
                        FilterChip(
                            selected = !pagedMode,
                            onClick = { onPagedModeChange(false) },
                            label = { Text("Scroll") }
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}
