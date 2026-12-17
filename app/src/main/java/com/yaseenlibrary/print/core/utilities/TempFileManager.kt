package com.yaseenlibrary.print.core.utilities

import android.content.Context
import java.io.File

object TempFileManager {
    private const val TEMP_DIR = "print_temp"

    fun getTempDir(context: Context): File {
        val dir = File(context.cacheDir, TEMP_DIR)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createTempPdf(context: Context, prefix: String = "yaseen_print_"): File {
        return File.createTempFile(prefix, ".pdf", getTempDir(context))
    }

    fun getTempCacheSizeBytes(context: Context): Long {
        val dir = getTempDir(context)
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    fun clearTempFiles(context: Context): Int {
        val dir = getTempDir(context)
        var count = 0
        dir.listFiles()?.forEach {
            if (it.deleteRecursively()) count++
        }
        return count
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format("%.1f KB", kb)
        val mb = kb / 1024.0
        return String.format("%.2f MB", mb)
    }
}
