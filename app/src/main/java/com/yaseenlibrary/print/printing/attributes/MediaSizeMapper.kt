package com.yaseenlibrary.print.printing.attributes

import android.print.PrintAttributes
import com.yaseenlibrary.print.domain.models.PageOrientation
import com.yaseenlibrary.print.domain.models.PaperSize
import com.yaseenlibrary.print.domain.models.StandardPaperSizes
import kotlin.math.roundToInt

object MediaSizeMapper {
    fun toAndroidMediaSize(paperSize: PaperSize, orientation: PageOrientation): PrintAttributes.MediaSize {
        val base = when (paperSize.id.uppercase()) {
            "A3" -> PrintAttributes.MediaSize.ISO_A3
            "A4" -> PrintAttributes.MediaSize.ISO_A4
            "A5" -> PrintAttributes.MediaSize.ISO_A5
            "A6" -> PrintAttributes.MediaSize.ISO_A6
            "LETTER" -> PrintAttributes.MediaSize.NA_LETTER
            "LEGAL" -> PrintAttributes.MediaSize.NA_LEGAL
            else -> {
                val widthMils = ((paperSize.widthMm / 25.4f) * 1000f).roundToInt().coerceAtLeast(1000)
                val heightMils = ((paperSize.heightMm / 25.4f) * 1000f).roundToInt().coerceAtLeast(1000)
                PrintAttributes.MediaSize(paperSize.id, paperSize.nameEn, widthMils, heightMils)
            }
        }
        return if (orientation == PageOrientation.LANDSCAPE) base.asLandscape() else base.asPortrait()
    }

    fun toIppMediaKeyword(paperSize: PaperSize): String {
        if (paperSize.pwgMediaName.isNotBlank()) return paperSize.pwgMediaName
        return when (paperSize.id.uppercase()) {
            "A3" -> StandardPaperSizes.A3.pwgMediaName
            "A4" -> StandardPaperSizes.A4.pwgMediaName
            "A5" -> StandardPaperSizes.A5.pwgMediaName
            "A6" -> StandardPaperSizes.A6.pwgMediaName
            "LETTER" -> StandardPaperSizes.LETTER.pwgMediaName
            "LEGAL" -> StandardPaperSizes.LEGAL.pwgMediaName
            else -> "custom_${paperSize.id.lowercase()}_${paperSize.widthMm.toInt()}x${paperSize.heightMm.toInt()}mm"
        }
    }
}

object PageRangeParser {
    fun parse(rangeText: String, totalPages: Int): List<Int> {
        if (totalPages <= 0) return emptyList()
        val trimmed = rangeText.trim()
        if (trimmed.isEmpty() || trimmed.equals("All", ignoreCase = true)) {
            return (0 until totalPages).toList()
        }
        val pages = linkedSetOf<Int>()
        trimmed.split(",").forEach { part ->
            val token = part.trim()
            if (token.contains("-")) {
                val bounds = token.split("-")
                val start = bounds.getOrNull(0)?.trim()?.toIntOrNull()
                val end = bounds.getOrNull(1)?.trim()?.toIntOrNull()
                if (start != null && end != null) {
                    val s = start.coerceIn(1, totalPages)
                    val e = end.coerceIn(1, totalPages)
                    for (p in minOf(s, e)..maxOf(s, e)) {
                        pages.add(p - 1)
                    }
                }
            } else {
                val single = token.toIntOrNull()
                if (single != null && single in 1..totalPages) {
                    pages.add(single - 1)
                }
            }
        }
        return if (pages.isEmpty()) (0 until totalPages).toList() else pages.sorted()
    }
}
