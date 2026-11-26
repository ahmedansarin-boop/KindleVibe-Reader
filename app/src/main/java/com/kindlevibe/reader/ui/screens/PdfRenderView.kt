package com.kindlevibe.reader.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.navigation.NavController
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.data.repo.BookStorage
import com.kindlevibe.reader.ui.components.BookAccessErrorView
import com.kindlevibe.reader.ui.components.rememberRelinkBookLauncher
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Renders original PDF pages onto white-filled bitmaps persisted to cacheDir to avoid
 * transparent-background black pages (BUG-11) and giant base64 heap allocations (BUG-08).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfRenderView(
    book: BookEntity,
    context: Context,
    navController: NavController
) {
    var currentBook by remember(book.id) { mutableStateOf(book) }
    var reloadTrigger by remember { mutableIntStateOf(0) }
    var pageFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    var renderDir by remember { mutableStateOf<File?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val relinkLauncher = rememberRelinkBookLauncher(
        bookId = currentBook.id,
        onRelinked = { updated ->
            currentBook = updated
            loading = true
            errorMessage = null
            reloadTrigger++
        },
        onError = { msg -> errorMessage = msg }
    )

    DisposableEffect(book.id) {
        onDispose {
            File(context.cacheDir, "pdf_render/${book.id}").deleteRecursively()
        }
    }

    LaunchedEffect(currentBook.uri, reloadTrigger) {
        loading = true
        errorMessage = null
        withContext(Dispatchers.IO) {
            val outDir = File(context.cacheDir, "pdf_render/${currentBook.id}").apply {
                deleteRecursively()
                mkdirs()
            }
            renderDir = outDir
            try {
                val uri = BookStorage.resolveReadableUri(context, currentBook)
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                if (pfd == null) {
                    errorMessage = "Could not open PDF file."
                    return@withContext
                }
                val generated = mutableListOf<String>()
                pfd.use { descriptor ->
                    PdfRenderer(descriptor).use { renderer ->
                        if (renderer.pageCount == 0) {
                            errorMessage = "This PDF contains no pages."
                            return@use
                        }
                        for (i in 0 until renderer.pageCount) {
                            val page = renderer.openPage(i)
                            val scale = minOf(2f, 1600f / page.width.coerceAtLeast(1))
                            val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                            val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            try {
                                // PdfRenderer draws onto transparent pixels; fill white so JPEG has crisp paper contrast.
                                bitmap.eraseColor(AndroidColor.WHITE)
                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                val fileName = "page_$i.jpg"
                                FileOutputStream(File(outDir, fileName)).use { out ->
                                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
                                }
                                generated.add(fileName)
                            } finally {
                                bitmap.recycle()
                                page.close()
                            }
                        }
                    }
                }
                pageFiles = generated
            } catch (e: SecurityException) {
                errorMessage = "Storage access expired. Relink this PDF to restore reading."
            } catch (e: OutOfMemoryError) {
                errorMessage = "PDF page too large to render on this device."
            } catch (e: Exception) {
                errorMessage = "Could not render PDF: ${e.localizedMessage ?: "Unknown error"}"
            } finally {
                loading = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = currentBook.title ?: "PDF",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        when {
            loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Rendering pages...")
                }
            }
            errorMessage != null -> BookAccessErrorView(
                message = errorMessage!!,
                onBack = { navController.popBackStack() },
                onRelinkClick = { relinkLauncher.launch(arrayOf("application/pdf")) },
                modifier = Modifier.padding(padding)
            )
            pageFiles.isNotEmpty() && renderDir != null -> {
                val html = remember(pageFiles) { buildRenderHtml(pageFiles) }
                val baseUrl = "file://${renderDir!!.absolutePath}/"
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            webViewClient = WebViewClient()
                            settings.apply {
                                javaScriptEnabled = false
                                allowFileAccess = true
                                allowFileAccessFromFileURLs = false
                                allowUniversalAccessFromFileURLs = false
                                builtInZoomControls = true
                                displayZoomControls = false
                                useWideViewPort = true
                                loadWithOverviewMode = true
                            }
                            loadDataWithBaseURL(baseUrl, html, "text/html", "UTF-8", null)
                        }
                    },
                    modifier = Modifier.fillMaxSize().padding(padding)
                )
            }
        }
    }
}

private fun buildRenderHtml(fileNames: List<String>): String = buildString {
    append(
        """<!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=5.0, user-scalable=yes"/>
        <style>body{margin:0;background:#E5E7EB;} img{width:100%;display:block;margin-bottom:8px;background:#FFF;}</style>
        </head><body>"""
    )
    fileNames.forEach { name -> append("<img src='$name'/>") }
    append("</body></html>")
}
