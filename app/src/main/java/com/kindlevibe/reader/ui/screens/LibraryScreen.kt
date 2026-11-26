package com.kindlevibe.reader.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.ui.theme.GoldAccent
import com.kindlevibe.reader.ui.theme.InkBlue
import com.kindlevibe.reader.viewmodel.LibraryViewModel

@Composable
fun LibraryScreen(
    onOpenSettings: () -> Unit,
    navController: NavController,
    viewModel: LibraryViewModel = viewModel()
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val importError by viewModel.importError.collectAsStateWithLifecycle()
    val importMessage by viewModel.importMessage.collectAsStateWithLifecycle()
    var formatFilter by rememberSaveable { mutableStateOf("all") }
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(importMessage) {
        importMessage?.let {
            snackbarHostState.showSnackbar(message = it, duration = SnackbarDuration.Short)
            viewModel.clearImportMessage()
        }
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.onBookSelected(it)
        }
    }

    val displayedBooks = remember(books, formatFilter) {
        when (formatFilter) {
            "epub" -> books.filter { it.fileType == "epub" }
            "pdf" -> books.filter { it.fileType == "pdf" }
            else -> books
        }
    }
    val continueBook = remember(displayedBooks, searchQuery, formatFilter) {
        if (searchQuery.isBlank() && formatFilter == "all") {
            displayedBooks.firstOrNull { it.lastReadAt > 0L }
        } else {
            null
        }
    }
    val shelfBooks = remember(displayedBooks, continueBook) {
        if (continueBook != null) displayedBooks.filterNot { it.id == continueBook.id }
        else displayedBooks
    }
    val openBook: (BookEntity) -> Unit = { book ->
        viewModel.markOpened(book.id)
        val route = if (book.fileType == "pdf") "pdf_reader/${book.id}" else "reader/${book.id}"
        navController.navigate(route)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LibraryHeader(bookCount = displayedBooks.size, onOpenSettings = onOpenSettings)
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { launcher.launch(arrayOf("application/epub+zip", "application/pdf", "application/octet-stream")) },
                containerColor = InkBlue,
                contentColor = GoldAccent,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("Add Book", fontWeight = FontWeight.SemiBold) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setSearchQuery(it) },
                placeholder = { Text("Search books...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setSearchQuery("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
            )

            LibraryControlStrip(
                selectedFilter = formatFilter,
                onSelectFilter = { formatFilter = it },
                sortOrder = sortOrder,
                onSelectSort = { viewModel.setSortOrder(it) }
            )

            if (displayedBooks.isEmpty()) {
                val isFiltered = searchQuery.isNotBlank() || formatFilter != "all"
                LibraryEmptyState(
                    isFiltered = isFiltered,
                    onActionClick = {
                        if (isFiltered) {
                            viewModel.setSearchQuery("")
                            formatFilter = "all"
                        } else {
                            launcher.launch(arrayOf("application/epub+zip", "application/pdf"))
                        }
                    }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 340.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (continueBook != null) {
                        item(
                            key = "hero_${continueBook.id}",
                            span = { GridItemSpan(maxLineSpan) }
                        ) {
                            ContinueReadingCard(book = continueBook, onResume = { openBook(continueBook) })
                        }
                        if (shelfBooks.isNotEmpty()) {
                            item(
                                key = "shelf_label",
                                span = { GridItemSpan(maxLineSpan) }
                            ) {
                                Column {
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "All books",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                    items(shelfBooks, key = { it.id }) { book ->
                        BookShelfCard(
                            book = book,
                            onClick = { openBook(book) },
                            onDelete = { viewModel.removeBook(book.id) }
                        )
                    }
                }
            }
        }

        importError?.let { msg ->
            AlertDialog(
                onDismissRequest = { viewModel.clearError() },
                title = { Text("Import Failed") },
                text = { Text(msg) },
                confirmButton = {
                    TextButton(onClick = { viewModel.clearError() }) { Text("OK") }
                }
            )
        }
    }
}
