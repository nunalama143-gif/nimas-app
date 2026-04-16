package com.nimasapp.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

private val BackupTimestampFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")
private val BackupIsoFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")

fun exportBackupToFile(context: Context, records: List<FinanceRecord>): File {
    val array = JSONArray()
    records.forEach { record ->
        val obj = JSONObject()
        obj.put("id", record.id)
        obj.put("userId", record.userId)
        obj.put("kind", record.kind.name)
        obj.put("paymentMethod", record.paymentMethod?.name ?: JSONObject.NULL)
        obj.put("amount", record.amount)
        obj.put("title", record.title)
        obj.put("category", record.category)
        obj.put("createdAt", record.createdAt.format(BackupIsoFormatter))
        obj.put("receiptPhotoPath", record.receiptPhotoPath ?: JSONObject.NULL)
        array.put(obj)
    }
    val root = JSONObject()
    root.put("appVersion", "2")
    root.put("exportedAt", LocalDateTime.now().format(BackupIsoFormatter))
    root.put("recordCount", records.size)
    root.put("records", array)

    val backupsDir = File(context.cacheDir, "backups")
    backupsDir.mkdirs()
    val timestamp = LocalDateTime.now().format(BackupTimestampFormatter)
    val file = File(backupsDir, "nimas_backup_$timestamp.json")
    file.writeText(root.toString(2))
    return file
}

fun shareBackupFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "application/json"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_SUBJECT, "Nima's App Backup — ${file.name}")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(
        Intent.createChooser(shareIntent, "Save or Share Backup").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    )
}
