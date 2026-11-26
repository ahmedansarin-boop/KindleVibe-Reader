package com.kindlevibe.reader.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

object Migrations {
    /**
     * Adds ForeignKey CASCADE from bookmarks.bookId -> books.id and drops orphaned bookmarks
     * without losing any user books or valid bookmarks.
     */
    val MIGRATION_8_9 = object : Migration(8, 9) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `bookmarks_new` (
                    `id` TEXT NOT NULL,
                    `bookId` TEXT NOT NULL,
                    `locatorJson` TEXT NOT NULL,
                    `highlightText` TEXT,
                    `highlightColor` TEXT,
                    `note` TEXT,
                    `chapterTitle` TEXT,
                    `createdAt` INTEGER NOT NULL,
                    PRIMARY KEY(`id`),
                    FOREIGN KEY(`bookId`) REFERENCES `books`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                INSERT INTO `bookmarks_new` (`id`, `bookId`, `locatorJson`, `highlightText`, `highlightColor`, `note`, `chapterTitle`, `createdAt`)
                SELECT `id`, `bookId`, `locatorJson`, `highlightText`, `highlightColor`, `note`, `chapterTitle`, `createdAt`
                FROM `bookmarks`
                WHERE `bookId` IN (SELECT `id` FROM `books`)
                """.trimIndent()
            )
            db.execSQL("DROP TABLE `bookmarks`")
            db.execSQL("ALTER TABLE `bookmarks_new` RENAME TO `bookmarks`")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_bookmarks_bookId` ON `bookmarks` (`bookId`)")
        }
    }
}
