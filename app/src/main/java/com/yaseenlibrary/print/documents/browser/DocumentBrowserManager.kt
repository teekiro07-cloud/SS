package com.yaseenlibrary.print.documents.browser

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.yaseenlibrary.print.domain.models.DocumentItem
import com.yaseenlibrary.print.domain.models.DocumentType
import java.io.File

class DocumentBrowserManager(private val context: Context) {

    fun inspectUri(uri: Uri): DocumentItem? {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: guessMimeFromPath(uri.toString())
        var name = "Document"
        var size = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
            }
        }

        val docType = classifyDocument(name, mime)
        return DocumentItem(
            uriString = uri.toString(),
            displayName = name,
            mimeType = mime,
            sizeBytes = size,
            lastModified = System.currentTimeMillis(),
            documentType = docType
        )
    }

    fun classifyDocument(name: String, mime: String): DocumentType {
        val lowerName = name.lowercase()
        val lowerMime = mime.lowercase()
        return when {
            lowerName.endsWith(".pdf") || lowerMime == "application/pdf" -> DocumentType.PDF
            lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png") ||
                lowerMime.startsWith("image/") -> DocumentType.IMAGE
            lowerName.endsWith(".docx") || lowerMime.contains("wordprocessingml") -> DocumentType.OFFICE_DOCX
            lowerName.endsWith(".xlsx") || lowerMime.contains("spreadsheetml") -> DocumentType.OFFICE_XLSX
            lowerName.endsWith(".pptx") || lowerMime.contains("presentationml") -> DocumentType.OFFICE_PPTX
            lowerName.endsWith(".doc") || lowerName.endsWith(".xls") || lowerName.endsWith(".ppt") -> DocumentType.OFFICE_LEGACY
            lowerName.endsWith(".txt") || lowerMime.startsWith("text/") -> DocumentType.TEXT
            else -> DocumentType.TEXT
        }
    }

    private fun guessMimeFromPath(path: String): String {
        val lower = path.lowercase()
        return when {
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            lower.endsWith(".xlsx") -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            lower.endsWith(".pptx") -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            lower.endsWith(".txt") -> "text/plain"
            else -> "application/octet-stream"
        }
    }

    fun copyUriToTempFile(uri: Uri, targetFile: File): Boolean {
        return try {
            context.contentResolver.openInputStream(uri)?.use { inp ->
                targetFile.outputStream().use { out ->
                    inp.copyTo(out)
                }
            } != null
        } catch (_: Exception) {
            false
        }
    }
}
