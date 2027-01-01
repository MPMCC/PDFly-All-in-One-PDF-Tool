package com.example.data.pdf

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.model.StorageStats
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object PdflyPaths {
    fun pdfsDir(context: Context): File = File(context.filesDir, "pdfs").apply { mkdirs() }
    fun thumbsDir(context: Context): File = File(context.filesDir, "thumbs").apply { mkdirs() }
    fun signaturesDir(context: Context): File = File(context.filesDir, "signatures").apply { mkdirs() }
    fun exportsDir(context: Context): File = File(context.filesDir, "exports").apply { mkdirs() }
    fun scansDir(context: Context): File = File(context.filesDir, "scans").apply { mkdirs() }

    fun uniquePdfFile(context: Context, baseName: String): File {
        val clean = sanitizeFileName(baseName).removeSuffix(".pdf")
        val dir = pdfsDir(context)
        var candidate = File(dir, "$clean.pdf")
        var idx = 1
        while (candidate.exists()) {
            candidate = File(dir, "$clean ($idx).pdf")
            idx++
        }
        return candidate
    }

    fun sanitizeFileName(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9._() -]"), "_").trim('_', ' ')
        return if (cleaned.isBlank()) "Document" else cleaned.take(72)
    }

    fun calculateStorage(context: Context, documentCount: Int): StorageStats = StorageStats(
        pdfBytes = dirSize(pdfsDir(context)) + dirSize(scansDir(context)),
        thumbnailBytes = dirSize(thumbsDir(context)),
        exportBytes = dirSize(exportsDir(context)),
        signatureBytes = dirSize(signaturesDir(context)),
        documentCount = documentCount,
    )

    fun dirSize(dir: File): Long {
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }
}

object FileShareHelper {
    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String = "Share with") {
        if (!file.exists()) return
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareMultipleFiles(context: Context, files: List<File>, mimeType: String, chooserTitle: String = "Share files") {
        val valid = files.filter { it.exists() }
        if (valid.isEmpty()) return
        if (valid.size == 1) {
            shareFile(context, valid.first(), mimeType, chooserTitle)
            return
        }
        val uris = ArrayList(valid.map {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it)
        })
        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = mimeType
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB")
        val digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(digitGroups.toDouble())
        return if (digitGroups == 0) "$bytes B" else String.format(Locale.getDefault(), "%.1f %s", value, units[digitGroups])
    }

    fun formatRelativeDate(timestampMs: Long): String {
        val diff = System.currentTimeMillis() - timestampMs
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1 -> "Just now"
            minutes < 60 -> "${minutes}m ago"
            hours < 24 -> "${hours}h ago"
            days < 7 -> "${days}d ago"
            else -> SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMs))
        }
    }
}
