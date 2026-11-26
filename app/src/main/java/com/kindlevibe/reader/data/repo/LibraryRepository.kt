package com.kindlevibe.reader.data.repo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import com.kindlevibe.reader.core.Result
import com.kindlevibe.reader.data.db.BookDao
import com.kindlevibe.reader.data.db.entities.BookEntity
import com.tom_roush.pdfbox.pdmodel.PDDocument
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class LibraryRepository(
    private val bookDao: BookDao,
    private val context: Context
) {
    fun observeBooks(): Flow<List<BookEntity>> = bookDao.getAllBooks()

    suspend fun importBook(uri: Uri): Result<BookEntity> {
        return try {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }

            val uriStr = uri.toString()
            val existing = bookDao.getByUri(uriStr)
            if (existing != null) return Result.Success(existing)

            val displayName = resolveDisplayName(uri)
            val fileType = detectFileType(uri, displayName)
                ?: return Result.Error(
                    IllegalArgumentException("Unsupported file format. Please choose an EPUB or PDF file.")
                )

            val bookId = UUID.randomUUID().toString()
            val localFile = BookStorage.copyUriToLocal(context, uri, bookId, fileType)
                ?: return Result.Error(IllegalStateException("Couldn't read the selected file."))
            val readableUri = Uri.fromFile(localFile)

            val (title, author) = if (fileType == "pdf") {
                extractPdfMetadata(readableUri, displayName)
            } else {
                (displayName?.removeSuffix(".epub") ?: "Untitled Book") to null
            }

            val book = BookEntity(
                id = bookId,
                uri = uriStr,
                title = title,
                author = author,
                lastReadAt = 0L,
                addedAt = System.currentTimeMillis(),
                progress = 0.0,
                readingTimeSeconds = 0L,
                lastOpenedAt = null,
                lastLocatorJson = null,
                lastProgress = null,
                fileType = fileType
            )
            bookDao.insert(book)
            book.coverPath = if (fileType == "pdf") {
                BookStorage.extractPdfCover(context, readableUri, bookId)
            } else {
                BookStorage.extractEpubCover(context, readableUri, bookId)
            }
            Result.Success(book)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    suspend fun relinkBook(bookId: String, newUri: Uri): Result<BookEntity> {
        return try {
            val existing = bookDao.getById(bookId)
                ?: return Result.Error(IllegalStateException("Book record not found."))
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    newUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val localFile = BookStorage.copyUriToLocal(context, newUri, existing.id, existing.fileType)
                ?: return Result.Error(IllegalStateException("Couldn't read the selected file."))
            val readableUri = Uri.fromFile(localFile)
            val newUriStr = newUri.toString()
            if (bookDao.getByUri(newUriStr) == null) {
                bookDao.updateUri(existing.id, newUriStr)
            } else {
                bookDao.updateUri(existing.id, readableUri.toString())
            }
            val coverPath = if (existing.fileType == "pdf") {
                BookStorage.extractPdfCover(context, readableUri, existing.id)
            } else {
                BookStorage.extractEpubCover(context, readableUri, existing.id)
            }
            val updated = bookDao.getById(existing.id) ?: existing
            updated.coverPath = coverPath
            Result.Success(updated)
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    suspend fun removeBook(id: String) {
        bookDao.deleteById(id)
        BookStorage.deleteBookAssets(context, id)
    }

    suspend fun markOpened(id: String) {
        bookDao.updateLastRead(id, System.currentTimeMillis())
    }

    private fun detectFileType(uri: Uri, displayName: String?): String? {
        val mime = context.contentResolver.getType(uri)?.lowercase()
        val ext = displayName?.substringAfterLast('.', "")?.lowercase()
        return when {
            mime == "application/pdf" || ext == "pdf" -> "pdf"
            mime == "application/epub+zip" || ext == "epub" -> "epub"
            else -> null
        }
    }

    private fun extractPdfMetadata(uri: Uri, displayName: String?): Pair<String, String?> {
        var pdfTitle = (displayName ?: "document.pdf").removeSuffix(".pdf")
        var pdfAuthor: String? = null
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                PDDocument.load(stream).use { doc ->
                    val info = doc.documentInformation
                    info?.title?.takeIf { it.isNotBlank() }?.let { pdfTitle = it }
                    pdfAuthor = info?.author?.takeIf { it.isNotBlank() }
                }
            }
        } catch (_: Exception) {
            // Fallback to filename when PDF metadata cannot be parsed
        }
        return pdfTitle to pdfAuthor
    }

    private fun resolveDisplayName(uri: Uri): String? {
        val queried = context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        return queried ?: uri.lastPathSegment?.substringAfterLast('/')
    }
}
