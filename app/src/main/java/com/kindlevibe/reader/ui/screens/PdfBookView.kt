package com.kindlevibe.reader.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.navigation.NavController
import com.kindlevibe.reader.core.KindleVibeApp
import com.kindlevibe.reader.data.db.AppDb
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.data.repo.BookStorage
import com.kindlevibe.reader.reader.PdfTextExtractor
import com.kindlevibe.reader.reader.SmartReflowEngine
import com.kindlevibe.reader.reader.TextPaginator
import com.kindlevibe.reader.ui.components.BookAccessErrorView
import com.kindlevibe.reader.ui.components.rememberRelinkBookLauncher
import com.kindlevibe.reader.ui.utils.ImmersiveMode
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PdfBookView(
    book: BookEntity,
    context: Context,
    navController: NavController
) {
    var currentBook by remember(book.id) { mutableStateOf(book) }
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var rawBlocks by remember { mutableStateOf<List<SmartReflowEngine.TextBlock>>(emptyList()) }
    var pages by remember { mutableStateOf<List<TextPaginator.PageContent>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var paginating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showOverlay by remember { mutableStateOf(true) }
    var currentTheme by remember { mutableStateOf("day") }
    var fontSize by remember { mutableStateOf(16f) }
    var smartReflow by remember { mutableStateOf(true) }
    var savedPage by remember { mutableStateOf(0) }
    var isStateLoaded by remember { mutableStateOf(false) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pages.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val bookDao = remember { AppDb.getInstance(context).bookDao() }

    val relinkLauncher = rememberRelinkBookLauncher(
        bookId = currentBook.id,
        onRelinked = { updated ->
            currentBook = updated
            rawBlocks = emptyList()
            loading = true
            errorMessage = null
            reloadTrigger++
        },
        onError = { msg -> errorMessage = msg }
    )

    ImmersiveMode(active = !showOverlay)

    DisposableEffect(book.id) {
        val startMs = System.currentTimeMillis()
        onDispose {
            val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000L).coerceAtLeast(0L)
            if (elapsedSec > 5L) {
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    bookDao.addReadingTime(book.id, elapsedSec)
                }
            }
        }
    }

    LaunchedEffect(book.id) {
        val prefs = KindleVibeApp.prefsStore.prefsFlow.first()
        val state = withContext(Dispatchers.IO) { bookDao.getReadingState(book.id) }
        currentTheme = state?.lastTheme?.takeIf { it.isNotEmpty() } ?: prefs.theme
        fontSize = if (state != null && state.lastFontSize > 0f) {
            state.lastFontSize
        } else {
            (16f * prefs.fontSize).coerceIn(12f, 28f)
        }
        if (state != null && state.lastReadPage > 0) savedPage = state.lastReadPage
        isStateLoaded = true
    }

    LaunchedEffect(pagerState.currentPage, fontSize, currentTheme, pages.size) {
        if (pages.isEmpty()) return@LaunchedEffect
        val progress = ((pagerState.currentPage + 1).toDouble() / pages.size).coerceIn(0.0, 1.0)
        withContext(Dispatchers.IO) {
            bookDao.updateReadingState(book.id, pagerState.currentPage, fontSize, currentTheme, progress)
        }
    }

    LaunchedEffect(currentBook.uri, smartReflow, reloadTrigger) {
        if (rawBlocks.isEmpty()) loading = true else paginating = true
        errorMessage = null
        try {
            val blocks = withContext(Dispatchers.IO) {
                val uri = BookStorage.resolveReadableUri(context, currentBook)
                PdfTextExtractor.extractBlocks(context, uri, smartReflow)
            }
            rawBlocks = blocks.ifEmpty {
                listOf(
                    SmartReflowEngine.TextBlock.Paragraph(
                        "No extractable text found in this PDF. Try PDF Mode (original layout)."
                    )
                )
            }
        } catch (e: OutOfMemoryError) {
            errorMessage = "PDF too large. Try PDF Mode."
        } catch (e: SecurityException) {
            errorMessage = "Storage access expired. Relink this PDF to restore reading."
        } catch (e: Exception) {
            errorMessage = "Could not read PDF: ${e.message}"
        } finally {
            loading = false
            paginating = false
        }
    }

    val statusBarPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val verticalChromePadding = statusBarPadding + 56.dp + navBarPadding + 28.dp + 8.dp

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val pageWidthPx = with(density) { ((maxWidth - 44.dp).toPx()).roundToInt().coerceAtLeast(1) }
        val pageHeightPx = with(density) { ((maxHeight - verticalChromePadding).toPx()).roundToInt().coerceAtLeast(1) }

        LaunchedEffect(rawBlocks, fontSize, isStateLoaded, pageWidthPx, pageHeightPx) {
            if (!isStateLoaded || rawBlocks.isEmpty()) return@LaunchedEffect
            paginating = true
            val result = withContext(Dispatchers.Default) {
                TextPaginator.paginate(rawBlocks, measurer, pageWidthPx, pageHeightPx, fontSize, density)
            }
            pages = result
            paginating = false
            if (savedPage > 0 && pagerState.currentPage == 0) {
                val targetPage = savedPage.coerceAtMost(result.size - 1)
                pagerState.scrollToPage(targetPage)
                if (targetPage > 0) {
                    Toast.makeText(
                        context,
                        "Resumed · Page ${targetPage + 1} · ${currentTheme.replaceFirstChar { it.uppercase() }}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                savedPage = 0
            }
        }

        val palette = pdfThemeColors(currentTheme)
        Box(modifier = Modifier.fillMaxSize().background(palette.bg)) {
            when {
                loading -> PdfStatusLoader("Extracting text...")
                paginating -> PdfStatusLoader("Paginating...")
                errorMessage != null -> BookAccessErrorView(
                    message = errorMessage!!,
                    onBack = { navController.popBackStack() },
                    onRelinkClick = { relinkLauncher.launch(arrayOf("application/pdf")) }
                )
                pages.isNotEmpty() -> {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("pdf_book_content")
                            .pointerInput(pages.size) {
                                detectTapGestures { offset ->
                                    val width = size.width
                                    when {
                                        offset.x < width * 0.30f -> {
                                            val prev = pagerState.currentPage - 1
                                            if (prev >= 0) scope.launch { pagerState.animateScrollToPage(prev) }
                                        }
                                        offset.x > width * 0.70f -> {
                                            val next = pagerState.currentPage + 1
                                            if (next < pages.size) scope.launch { pagerState.animateScrollToPage(next) }
                                        }
                                        else -> showOverlay = !showOverlay
                                    }
                                }
                            }
                    ) { pageIndex ->
                        BookPage(
                            page = pages[pageIndex],
                            fontSize = fontSize,
                            theme = currentTheme,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    AnimatedVisibility(
                        visible = !showOverlay,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .zIndex(2f)
                            .statusBarsPadding()
                            .padding(end = 12.dp, top = 4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            tonalElevation = 2.dp
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = showOverlay,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier.align(Alignment.TopCenter).zIndex(2f)
                    ) {
                        PdfBookTopBar(
                            title = book.title ?: "PDF",
                            currentPage = pagerState.currentPage,
                            totalPages = pages.size,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    AnimatedVisibility(
                        visible = showOverlay,
                        enter = fadeIn() + slideInVertically { it },
                        exit = fadeOut() + slideOutVertically { it },
                        modifier = Modifier.align(Alignment.BottomCenter).zIndex(2f)
                    ) {
                        PdfBookBottomControls(
                            currentPage = pagerState.currentPage,
                            totalPages = pages.size,
                            fontSize = fontSize,
                            smartReflow = smartReflow,
                            currentTheme = currentTheme,
                            onFontDecrease = { if (fontSize > 12f) fontSize -= 1f },
                            onFontIncrease = { if (fontSize < 28f) fontSize += 1f },
                            onToggleSmartReflow = { smartReflow = !smartReflow },
                            onSelectTheme = { currentTheme = it }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfStatusLoader(message: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(Modifier.height(16.dp))
            Text(message)
        }
    }
}
