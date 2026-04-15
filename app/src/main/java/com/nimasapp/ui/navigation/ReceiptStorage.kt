package com.nimasapp.ui.navigation

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

fun saveCompressedReceipt(
    context: Context,
    sourceUri: Uri,
    quality: Int
): String? {
    val input = context.contentResolver.openInputStream(sourceUri) ?: return null
    val bitmap = input.use { stream -> BitmapFactory.decodeStream(stream) } ?: return null

    val receiptsDir = File(context.filesDir, "receipts")
    if (!receiptsDir.exists()) {
        receiptsDir.mkdirs()
    }

    val target = File(receiptsDir, "receipt_${UUID.randomUUID()}.jpg")
    FileOutputStream(target).use { output ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(20, 100), output)
    }

    return target.absolutePath
}
