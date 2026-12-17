package com.yaseenlibrary.print.domain.models

enum class PaperUnit(val labelEn: String, val labelAr: String) {
    MM("mm", "مم"),
    INCH("in", "بوصة")
}

enum class PageOrientation(val labelEn: String, val labelAr: String) {
    PORTRAIT("Portrait", "عمودي"),
    LANDSCAPE("Landscape", "أفقي")
}

data class PaperSize(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val widthMm: Float,
    val heightMm: Float,
    val isCustom: Boolean = false,
    val pwgMediaName: String = ""
) {
    fun effectiveWidthMm(orientation: PageOrientation): Float =
        if (orientation == PageOrientation.PORTRAIT) minOf(widthMm, heightMm) else maxOf(widthMm, heightMm)

    fun effectiveHeightMm(orientation: PageOrientation): Float =
        if (orientation == PageOrientation.PORTRAIT) maxOf(widthMm, heightMm) else minOf(widthMm, heightMm)

    fun aspectRatio(orientation: PageOrientation): Float {
        val w = effectiveWidthMm(orientation)
        val h = effectiveHeightMm(orientation)
        return if (h > 0f) w / h else 0.707f
    }

    fun dimensionsText(orientation: PageOrientation): String {
        val w = effectiveWidthMm(orientation)
        val h = effectiveHeightMm(orientation)
        return "${formatDim(w)} × ${formatDim(h)} mm"
    }

    private fun formatDim(v: Float): String {
        return if (v % 1f == 0f) v.toInt().toString() else String.format("%.1f", v)
    }
}

object StandardPaperSizes {
    val A3 = PaperSize("A3", "A3", "A3", 297f, 420f, false, "iso_a3_297x420mm")
    val A4 = PaperSize("A4", "A4", "A4", 210f, 297f, false, "iso_a4_210x297mm")
    val A5 = PaperSize("A5", "A5", "A5", 148f, 210f, false, "iso_a5_148x210mm")
    val A6 = PaperSize("A6", "A6", "A6", 105f, 148f, false, "iso_a6_105x148mm")
    val LETTER = PaperSize("LETTER", "Letter", "رسالة (Letter)", 215.9f, 279.4f, false, "na_letter_8.5x11in")
    val LEGAL = PaperSize("LEGAL", "Legal", "قانوني (Legal)", 215.9f, 355.6f, false, "na_legal_8.5x14in")

    val ALL_STANDARD = listOf(A3, A4, A5, A6, LETTER, LEGAL)

    fun findById(id: String): PaperSize? = ALL_STANDARD.firstOrNull { it.id.equals(id, ignoreCase = true) }

    fun validateCustomDimensions(width: Float, height: Float, unit: PaperUnit): Boolean {
        val wMm = if (unit == PaperUnit.INCH) width * 25.4f else width
        val hMm = if (unit == PaperUnit.INCH) height * 25.4f else height
        return wMm in 50f..1200f && hMm in 50f..1800f
    }
}
