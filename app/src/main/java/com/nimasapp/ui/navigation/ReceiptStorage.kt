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

    return saveCompressedReceiptBitmap(
        context = context,
        bitmap = bitmap,
        quality = quality
    )
}

fun saveCompressedReceiptBitmap(
    context: Context,
    bitmap: Bitmap?,
    quality: Int
): String? {
    if (bitmap == null) return null

    return try {
        val now = LocalDate.now()
        val monthFolder = now.format(ReceiptMonthFormatter)   // e.g. "2026-04"
        val receiptsDir = File(context.filesDir, "receipts/$monthFolder")
        if (!receiptsDir.exists()) receiptsDir.mkdirs()

        val target = File(receiptsDir, "receipt_${UUID.randomUUID()}.jpg")
        FileOutputStream(target).use { output ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(20, 100), output)
        }
        target.absolutePath
    } catch (e: Exception) {
        // File system or compression error
        null
    }
}

fun createTempReceiptCaptureFile(context: Context): File {
    val tempDir = File(context.cacheDir, "receipts-temp")
    if (!tempDir.exists()) tempDir.mkdirs()
    return File(tempDir, "capture_${UUID.randomUUID()}.jpg")
}

fun decodeReceiptBitmapFromUri(context: Context, uri: Uri): Bitmap? {
    return try {
        val input = context.contentResolver.openInputStream(uri) ?: return null
        input.use { stream -> BitmapFactory.decodeStream(stream) }
    } catch (e: Exception) {
        // Safely handle any decode errors without crashing
        null
    }
}

fun suggestReceiptCrop(bitmap: Bitmap?): Bitmap? {
    if (bitmap == null) return null

    return try {
        val srcWidth = bitmap.width
        val srcHeight = bitmap.height
        if (srcWidth <= 0 || srcHeight <= 0) return bitmap

        // Scan for bright document pixels to estimate receipt bounds, then crop tightly.
        val sampleStep = (minOf(srcWidth, srcHeight) / 220).coerceAtLeast(2)
        var minX = srcWidth
        var minY = srcHeight
        var maxX = 0
        var maxY = 0
        var brightCount = 0

        var y = 0
        while (y < srcHeight) {
            var x = 0
            while (x < srcWidth) {
                val pixel = bitmap.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                val luma = (r * 299 + g * 587 + b * 114) / 1000

                if (luma >= 175) {
                    brightCount += 1
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
                x += sampleStep
            }
            y += sampleStep
        }

        val hasBounds = brightCount > 120 && minX < maxX && minY < maxY
        if (hasBounds) {
            val marginX = (srcWidth * 0.03f).toInt().coerceAtLeast(4)
            val marginY = (srcHeight * 0.03f).toInt().coerceAtLeast(4)
            val left = (minX - marginX).coerceAtLeast(0)
            val top = (minY - marginY).coerceAtLeast(0)
            val right = (maxX + marginX).coerceAtMost(srcWidth - 1)
            val bottom = (maxY + marginY).coerceAtMost(srcHeight - 1)
            val width = (right - left).coerceAtLeast(1)
            val height = (bottom - top).coerceAtLeast(1)
            Bitmap.createBitmap(bitmap, left, top, width, height)
        } else {
            // Fallback when detection is weak: centered document-like crop.
            val targetAspect = 0.72f
            val currentAspect = srcWidth.toFloat() / srcHeight.toFloat()
            val (cropWidth, cropHeight) = if (currentAspect > targetAspect) {
                val height = (srcHeight * 0.92f).toInt().coerceAtLeast(1)
                val width = (height * targetAspect).toInt().coerceAtLeast(1)
                width to height
            } else {
                val width = (srcWidth * 0.92f).toInt().coerceAtLeast(1)
                val height = (width / targetAspect).toInt().coerceAtLeast(1).coerceAtMost(srcHeight)
                width to height
            }
            val safeWidth = cropWidth.coerceAtMost(srcWidth)
            val safeHeight = cropHeight.coerceAtMost(srcHeight)
            val left = ((srcWidth - safeWidth) / 2).coerceAtLeast(0)
            val top = ((srcHeight - safeHeight) / 2).coerceAtLeast(0)
            Bitmap.createBitmap(bitmap, left, top, safeWidth, safeHeight)
        }
    } catch (e: Exception) {
        // Fallback: return original if crop fails (OOM, invalid params, etc)
        bitmap
    }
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

