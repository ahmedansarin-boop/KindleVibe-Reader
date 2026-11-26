package com.kindlevibe.reader.data.db.entities

import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "books",
    indices = [Index(value = ["uri"], unique = true)]
)
data class BookEntity(
    @PrimaryKey val id: String,           // UUID string
    val uri: String,                       // Original or local file URI
    val title: String?,
    val author: String?,
    val lastReadAt: Long = 0L,
    val addedAt: Long = System.currentTimeMillis(),
    val progress: Double = 0.0,
    val readingTimeSeconds: Long = 0L,
    val lastOpenedAt: Long? = null,
    val lastLocatorJson: String? = null,
    val lastProgress: Double? = null,
    val fileType: String = "epub",         // "epub" or "pdf"
    val lastReadPage: Int = 0,            // PDF: 0 = never opened
    val lastFontSize: Float = 0f,          // 0f = use default
    val lastTheme: String = "",            // "" = use default
) {
    @Ignore
    var coverPath: String? = null
}
