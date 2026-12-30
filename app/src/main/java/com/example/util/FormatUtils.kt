package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.example.R
import java.io.File
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormatUtils {
    private val ptBrLocale: Locale = Locale.forLanguageTag("pt-BR")
    private val sizeDecimal = object : ThreadLocal<DecimalFormat>() {
        override fun initialValue(): DecimalFormat =
            DecimalFormat("0.#", DecimalFormatSymbols(ptBrLocale))
    }
    private val dateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("dd/MM/yyyy HH:mm", ptBrLocale)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "—"
        if (bytes < 1024) return "$bytes B"
        val fmt = sizeDecimal.get() ?: return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return "${fmt.format(kb)} KB"
        val mb = kb / 1024.0
        if (mb < 1024) return "${fmt.format(mb)} MB"
        val gb = mb / 1024.0
        return "${fmt.format(gb)} GB"
    }

    fun formatDate(millis: Long): String {
        if (millis <= 0L) return ""
        return dateFormat.get()?.format(Date(millis)).orEmpty()
    }

    fun formatRelativeTime(millis: Long): String {
        val diff = (System.currentTimeMillis() - millis).coerceAtLeast(0L)
        val minutes = diff / 60_000L
        val hours = minutes / 60L
        val days = hours / 24L
        return when {
            minutes < 1 -> "Agora"
            minutes < 60 -> "Há $minutes min"
            hours < 24 -> "Há $hours h"
            days == 1L -> "Ontem"
            days < 7 -> "Há $days dias"
            else -> formatDate(millis)
        }
    }

    fun queryDisplayName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val name = cursor.getString(idx)
                            if (!name.isNullOrBlank()) return name
                        }
                    }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { "arquivo" } ?: "arquivo"
    }

    fun querySizeBytes(context: Context, uri: Uri): Long {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (idx >= 0 && !cursor.isNull(idx)) {
                            return cursor.getLong(idx)
                        }
                    }
                }
            }
        } else if (uri.scheme == "file") {
            val file = uri.path?.let { File(it) }
            if (file != null && file.exists()) {
                return file.length()
            }
        }
        return -1L
    }

    fun deduplicateRelativeName(desired: String, usedLower: MutableSet<String>): String {
        val clean = sanitizeEntryPath(desired).ifBlank { "arquivo" }
        if (usedLower.add(clean.lowercase(Locale.ROOT))) {
            return clean
        }
        val parent = parentDirOf(clean)
        val fileName = baseNameOf(clean)
        val dotIdx = fileName.lastIndexOf('.')
        val stem = if (dotIdx > 0) fileName.substring(0, dotIdx) else fileName
        val ext = if (dotIdx > 0) fileName.substring(dotIdx) else ""
        var counter = 1
        while (true) {
            val candidateName = "$stem ($counter)$ext"
            val candidatePath = if (parent.isEmpty()) candidateName else "$parent/$candidateName"
            if (usedLower.add(candidatePath.lowercase(Locale.ROOT))) {
                return candidatePath
            }
            counter++
        }
    }

    fun guessMimeType(fileName: String): String {
        val ext = fileName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (ext.isBlank()) return "application/octet-stream"
        return when (ext) {
            "zip" -> "application/zip"
            "7z" -> "application/x-7z-compressed"
            "rar" -> "application/vnd.rar"
            "tar" -> "application/x-tar"
            "gz", "gzip", "tgz" -> "application/gzip"
            "bz2", "bzip2" -> "application/x-bzip2"
            "xz" -> "application/x-xz"
            "lzma" -> "application/x-lzma"
            "lz4" -> "application/x-lz4"
            "cpio" -> "application/x-cpio"
            "ar" -> "application/x-archive"
            "iso" -> "application/x-iso9660-image"
            "md", "kt", "java", "py", "js", "ts", "json", "xml", "csv", "log" -> "text/plain"
            else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
        }
    }

    fun shareFiles(context: Context, files: List<File>, chooserTitle: String): Boolean {
        val validFiles = files.filter { it.exists() && it.isFile }
        if (validFiles.isEmpty()) return false
        val authority = "${context.packageName}.fileprovider"
        val intent = if (validFiles.size == 1) {
            val file = validFiles.first()
            val uri = FileProvider.getUriForFile(context, authority, file)
            Intent(Intent.ACTION_SEND).apply {
                type = guessMimeType(file.name)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        } else {
            val uris = ArrayList<Uri>(validFiles.map { FileProvider.getUriForFile(context, authority, it) })
            val commonMime = validFiles.map { guessMimeType(it.name) }.distinct().singleOrNull() ?: "*/*"
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = commonMime
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
        return try {
            context.startActivity(Intent.createChooser(intent, chooserTitle))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun openFileWith(context: Context, file: File): Boolean {
        if (!file.exists()) return false
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, guessMimeType(file.name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.inspector_open_with)))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun shareApp(context: Context) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.msg_share_app_text))
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.about_share_app)))
        }
    }

    fun sendFeedback(context: Context) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.msg_feedback_subject))
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.msg_feedback_body))
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.about_rate_app)))
        }
    }

    fun sanitizeEntryPath(rawPath: String): String {
        val normalized = rawPath.replace('\\', '/').trimStart('/')
        val parts = normalized.split('/').filter { it.isNotEmpty() && it != "." && it != ".." }
        return parts.joinToString("/")
    }

    fun parentDirOf(cleanPath: String): String {
        val trimmed = cleanPath.trimEnd('/')
        val idx = trimmed.lastIndexOf('/')
        return if (idx < 0) "" else trimmed.substring(0, idx)
    }

    fun baseNameOf(cleanPath: String): String {
        val trimmed = cleanPath.trimEnd('/')
        val idx = trimmed.lastIndexOf('/')
        return if (idx < 0) trimmed else trimmed.substring(idx + 1)
    }
}
