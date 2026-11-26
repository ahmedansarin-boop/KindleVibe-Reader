package com.kindlevibe.reader.data.repo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.kindlevibe.reader.reader.ReadiumInit
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt
import org.readium.r2.shared.publication.services.cover
import org.readium.r2.shared.util.AbsoluteUrl
import org.readium.r2.shared.util.Try
import org.readium.r2.shared.util.toUrl

/**
 * Manages app-private local copies of imported EPUB/PDF files and cover thumbnails so
 * books remain readable even if external SAF URI permissions expire or files are moved.
 */
object BookStorage {

    fun localBookFile(context: Context, bookId: String, fileType: String): File {
        val ext = if (fileType == "pdf") "pdf" else "epub"
        return File(context.filesDir, "books/$bookId.$ext")
    }

    fun resolveReadableUri(context: Context, book: BookEntity): Uri {
        val local = localBookFile(context, book.id, book.fileType)
        return if (local.exists() && local.length() > 0L) {
            Uri.fromFile(local)
        } else {
            Uri.parse(book.uri)
        }
    }

    fun copyUriToLocal(context: Context, sourceUri: Uri, bookId: String, fileType: String): File? {
        val dest = localBookFile(context, bookId, fileType)
        dest.parentFile?.mkdirs()
        return try {
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return null
            if (dest.length() > 0L) dest else {
                dest.delete()
                null
            }
        } catch (_: Exception) {
            dest.delete()
            null
        }
    }

    suspend fun extractEpubCover(context: Context, uri: Uri, bookId: String): String? {
        return try {
            val absoluteUrl = uri.toUrl() as? AbsoluteUrl ?: return null
            val asset = (ReadiumInit.assetRetriever.retrieve(absoluteUrl) as? Try.Success)?.value
                ?: return null
            val publication = (ReadiumInit.publicationOpener.open(asset, allowUserInteraction = false)
                as? Try.Success)?.value ?: return null
            try {
                val bitmap = publication.cover() ?: return null
                saveCoverBitmap(context, bookId, bitmap)
            } finally {
                publication.close()
            }
        } catch (_: Exception) {
            null
        }
    }

    fun extractPdfCover(context: Context, uri: Uri, bookId: String): String? {
        return try {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return null
                    val page = renderer.openPage(0)
                    val targetWidth = 360f
                    val scale = targetWidth / page.width.coerceAtLeast(1)
                    val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                    val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    try {
                        bitmap.eraseColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        saveCoverBitmap(context, bookId, bitmap)
                    } finally {
                        bitmap.recycle()
                        page.close()
                    }
                }
            }
        } catch (_: Exception) {
            null
        } catch (_: LinkageError) {
            null
        }
    }

    fun deleteBookAssets(context: Context, bookId: String) {
        File(context.filesDir, "covers/$bookId.jpg").delete()
        File(context.filesDir, "books/$bookId.pdf").delete()
        File(context.filesDir, "books/$bookId.epub").delete()
        File(context.cacheDir, "pdf_render/$bookId").deleteRecursively()
    }

    private fun saveCoverBitmap(context: Context, bookId: String, bitmap: Bitmap): String {
        val file = File(context.filesDir, "covers/$bookId.jpg")
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        return file.absolutePath
    }
}
