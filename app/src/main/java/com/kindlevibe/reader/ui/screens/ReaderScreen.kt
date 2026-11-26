package com.kindlevibe.reader.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kindlevibe.reader.reader.LocatorCodec
import com.kindlevibe.reader.reader.PreferencesMapper
import com.kindlevibe.reader.ui.components.BookAccessErrorView
import com.kindlevibe.reader.ui.components.rememberRelinkBookLauncher
import com.kindlevibe.reader.ui.utils.ImmersiveMode
import com.kindlevibe.reader.viewmodel.ReaderViewModel
import kotlinx.coroutines.launch
import org.readium.r2.navigator.epub.EpubNavigatorFragment

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
    bookId: String,
    onBack: () -> Unit,
    viewModel: ReaderViewModel = viewModel()
) {
    val publication by viewModel.publication.collectAsState()
    val book by viewModel.book.collectAsState()
    val openError by viewModel.openError.collectAsState()
    val currentLocator by viewModel.currentLocator.collectAsState()
    val userPrefs by viewModel.userPrefs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()
    val isSearching by viewModel.isSearching.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()

    var showOverlay by remember { mutableStateOf(true) }
    var showSearch by remember { mutableStateOf(false) }
    var showBookmarks by remember { mutableStateOf(false) }
    var relinkError by remember { mutableStateOf<String?>(null) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val activity = LocalContext.current as FragmentActivity
    val fragmentManager = activity.supportFragmentManager

    val relinkLauncher = rememberRelinkBookLauncher(
        bookId = bookId,
        onRelinked = {
            relinkError = null
            viewModel.loadBook(bookId)
        },
        onError = { relinkError = it }
    )

    ImmersiveMode(active = !showOverlay)

    LaunchedEffect(bookId) {
        viewModel.loadBook(bookId)
    }

    DisposableEffect(Unit) {
        onDispose { viewModel.onReaderStop() }
    }

    val epubPrefs = remember(userPrefs) {
        PreferencesMapper.toEpubPreferences(userPrefs)
    }
    val tocLinks = remember(publication) {
        publication?.tableOfContents ?: emptyList()
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = false,
        drawerContent = {
            TocDrawer(
                tocLinks = tocLinks,
                onLinkClick = { link ->
                    val navigator = fragmentManager.findFragmentByTag("epub_navigator")
                        as? EpubNavigatorFragment
                    val targetLocator = publication?.locatorFromLink(link)
                    if (navigator != null && targetLocator != null) {
                        navigator.go(targetLocator)
                    }
                },
                onDismiss = {
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                openError != null || relinkError != null -> {
                    BookAccessErrorView(
                        message = relinkError ?: openError!!,
                        onBack = {
                            relinkError = null
                            viewModel.clearError()
                            onBack()
                        },
                        onRelinkClick = {
                            relinkLauncher.launch(arrayOf("application/epub+zip", "application/octet-stream"))
                        }
                    )
                }

                publication == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator()
                            Spacer(Modifier.height(16.dp))
                            Text("Opening book...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }

                else -> {
                    val statusBarHeight = WindowInsets.statusBars
                        .asPaddingValues()
                        .calculateTopPadding()
                    val topPadding = statusBarHeight + 18.dp

                    val bgColor = when (userPrefs.theme) {
                        "night" -> Color(0xFF111418)
                        "sepia" -> Color(0xFFF5E6C8)
                        "paper" -> Color(0xFFEDE0CC)
                        else -> Color(0xFFFAF8F5)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgColor)
                    ) {
                        EpubReaderView(
                            publication = publication!!,
                            initialLocator = viewModel.getResumeLocator(),
                            preferences = epubPrefs,
                            onLocatorChanged = { viewModel.onLocatorChanged(it) },
                            onTap = { showOverlay = !showOverlay },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = topPadding, bottom = 36.dp)
                        )
                    }

                    val progress = currentLocator?.locations?.totalProgression ?: 0.0
                    val progressText = "${(progress * 100).toInt()}%"
                    val chapterTitle = currentLocator?.title

                    val footerColor = when (userPrefs.theme) {
                        "night" -> Color(0xFFD4CDBE).copy(alpha = 0.6f)
                        else -> Color(0xFF555555).copy(alpha = 0.7f)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (chapterTitle != null) "$chapterTitle - $progressText" else progressText,
                            style = MaterialTheme.typography.labelSmall,
                            color = footerColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }

                    AnimatedVisibility(
                        visible = showOverlay,
                        enter = fadeIn() + slideInVertically(),
                        exit = fadeOut() + slideOutVertically()
                    ) {
                        ReaderOverlay(
                            title = book?.title ?: "",
                            currentTheme = userPrefs.theme,
                            onThemeChange = { viewModel.updateTheme(it) },
                            fontSize = userPrefs.fontSize,
                            onFontSizeChange = { viewModel.updateFontSize(it) },
                            lineHeight = userPrefs.lineHeight,
                            onLineHeightChange = { viewModel.updateLineHeight(it) },
                            pagedMode = userPrefs.pagedMode,
                            onPagedModeChange = { viewModel.updatePagedMode(it) },
                            onSearchClick = { showSearch = true },
                            onBookmarkClick = { viewModel.addBookmark() },
                            onBookmarksListClick = { showBookmarks = true },
                            onTocClick = { scope.launch { drawerState.open() } },
                            onBack = onBack,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }

                    if (showSearch) {
                        ModalBottomSheet(
                            onDismissRequest = {
                                showSearch = false
                                viewModel.clearSearch()
                            }
                        ) {
                            SearchSheet(
                                query = searchQuery,
                                results = searchResults,
                                isSearching = isSearching,
                                onQueryChange = { viewModel.searchInBook(it) },
                                onResultClick = { target ->
                                    val navigator = fragmentManager.findFragmentByTag("epub_navigator")
                                        as? EpubNavigatorFragment
                                    if (navigator != null) {
                                        scope.launch { navigator.go(target) }
                                    }
                                    showSearch = false
                                    viewModel.clearSearch()
                                },
                                onDismiss = {
                                    showSearch = false
                                    viewModel.clearSearch()
                                }
                            )
                        }
                    }

                    if (showBookmarks) {
                        ModalBottomSheet(
                            onDismissRequest = { showBookmarks = false }
                        ) {
                            BookmarksSheet(
                                bookmarks = bookmarks,
                                onItemClick = { bookmark ->
                                    val locatorTarget = LocatorCodec.decode(bookmark.locatorJson)
                                    val navigator = fragmentManager.findFragmentByTag("epub_navigator")
                                        as? EpubNavigatorFragment
                                    if (locatorTarget != null && navigator != null) {
                                        scope.launch { navigator.go(locatorTarget) }
                                    }
                                    showBookmarks = false
                                },
                                onDeleteClick = { viewModel.deleteBookmark(it) },
                                onDismiss = { showBookmarks = false }
                            )
                        }
                    }
                }
            }
        }
    }
}
