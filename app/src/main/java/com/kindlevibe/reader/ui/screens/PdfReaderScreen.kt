package com.kindlevibe.reader.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.navigation.NavController
import com.kindlevibe.reader.data.db.AppDb
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.ui.components.BookAccessErrorView
import com.kindlevibe.reader.ui.theme.GoldAccent
import com.kindlevibe.reader.ui.theme.InkBlue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PdfViewMode { RENDER, BOOK }

/**
 * Loads a PDF book directly by [bookId] from Room so configuration changes and
 * process death never fall back to a blank screen.
 */
@Composable
fun PdfReaderScreen(
    bookId: String,
    navController: NavController
) {
    val context = LocalContext.current
    var loadedBook by remember { mutableStateOf<BookEntity?>(null) }
    var missing by remember { mutableStateOf(false) }

    LaunchedEffect(bookId) {
        val entity = withContext(Dispatchers.IO) {
            AppDb.getInstance(context).bookDao().getById(bookId)
        }
        if (entity == null) missing = true else loadedBook = entity
    }

    when {
        missing -> BookAccessErrorView(
            message = "Book not found.",
            onBack = { navController.popBackStack() }
        )
        loadedBook == null -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) { CircularProgressIndicator() }
        else -> PdfReaderScreen(book = loadedBook!!, navController = navController)
    }
}

@Composable
fun PdfReaderScreen(
    book: BookEntity,
    navController: NavController
) {
    val context = LocalContext.current
    var selectedMode by rememberSaveable(book.id) { mutableStateOf<PdfViewMode?>(null) }

    if (selectedMode == null) {
        PdfModeDialog(
            bookTitle = book.title ?: "PDF",
            onRender = { selectedMode = PdfViewMode.RENDER },
            onBookMode = { selectedMode = PdfViewMode.BOOK },
            onDismiss = { navController.popBackStack() }
        )
        return
    }

    when (selectedMode) {
        PdfViewMode.RENDER -> PdfRenderView(book = book, context = context, navController = navController)
        PdfViewMode.BOOK -> PdfBookView(book = book, context = context, navController = navController)
        null -> Unit
    }
}

@Composable
fun PdfModeDialog(
    bookTitle: String,
    onRender: () -> Unit,
    onBookMode: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Text("Open PDF", style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = bookTitle.removeSuffix(".pdf"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(16.dp))

                PdfModeOptionCard(
                    title = "Book Mode  (reflowed text)",
                    subtitle = "Clean chapters, adjustable font size, and reading themes",
                    icon = Icons.Rounded.AutoAwesome,
                    emphasized = true,
                    onClick = onBookMode
                )
                Spacer(Modifier.height(10.dp))
                PdfModeOptionCard(
                    title = "PDF Mode  (original layout)",
                    subtitle = "Exact page layout with pinch-to-zoom",
                    icon = Icons.Rounded.Description,
                    emphasized = false,
                    onClick = onRender
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) { Text("Cancel") }
            }
        }
    }
}

@Composable
private fun PdfModeOptionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    emphasized: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (emphasized) InkBlue else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, if (emphasized) GoldAccent.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (emphasized) GoldAccent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (emphasized) GoldAccent else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (emphasized) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (emphasized) Color.White.copy(alpha = 0.78f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
