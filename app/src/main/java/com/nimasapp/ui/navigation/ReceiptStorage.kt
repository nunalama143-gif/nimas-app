package com.nimasapp.ui.navigation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.UUID

private val ReceiptMonthFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

/**
 * Saves a compressed receipt image organised by year/month folder.
 * Returns the absolute path of the saved file, or null on failure.
 */
fun saveCompressedReceipt(
    context: Context,
    sourceUri: Uri,
    quality: Int
): String? {
    val input = context.contentResolver.openInputStream(sourceUri) ?: return null
    val bitmap = input.use { stream -> BitmapFactory.decodeStream(stream) } ?: return null

    val now = LocalDate.now()
    val monthFolder = now.format(ReceiptMonthFormatter)   // e.g. "2026-04"
    val receiptsDir = File(context.filesDir, "receipts/$monthFolder")
    if (!receiptsDir.exists()) receiptsDir.mkdirs()

    val target = File(receiptsDir, "receipt_${UUID.randomUUID()}.jpg")
    FileOutputStream(target).use { output ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(20, 100), output)
    }
    return target.absolutePath
}

/**
 * Removes only clearly disposable files from the receipts folder:
 * - Files with 0 bytes (broken / empty)
 * - Files in the cache/backups directory older than 30 days
 *
 * Receipt images under filesDir/receipts/ are NEVER deleted by this function.
 * The minimum retention policy is 1 year and must only be applied by explicit admin action.
 */
fun cleanupDisposableFiles(context: Context): Int {
    var removed = 0

    // Remove zero-byte (broken) receipt files only
    val receiptsRoot = File(context.filesDir, "receipts")
    if (receiptsRoot.exists()) {
        receiptsRoot.walkTopDown()
            .filter { it.isFile && it.length() == 0L }
            .forEach { broken ->
                if (broken.delete()) removed++
            }
    }

    // Remove stale backup cache files older than 30 days
    val backupsDir = File(context.cacheDir, "backups")
    val thirtyDaysMs = 30L * 24 * 60 * 60 * 1000
    if (backupsDir.exists()) {
        backupsDir.listFiles()
            ?.filter { it.isFile && System.currentTimeMillis() - it.lastModified() > thirtyDaysMs }
            ?.forEach { old -> if (old.delete()) removed++ }
    }

    return removed
}

