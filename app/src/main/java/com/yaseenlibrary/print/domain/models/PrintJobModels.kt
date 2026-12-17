package com.yaseenlibrary.print.domain.models

enum class ColorMode(val labelEn: String, val labelAr: String) {
    MONOCHROME("Black & White", "أبيض وأسود"),
    COLOR("Color", "ملون")
}

enum class PrintQuality(val labelEn: String, val labelAr: String) {
    DRAFT("Draft", "مسودة"),
    NORMAL("Normal", "عادي"),
    HIGH("High", "عالية")
}

enum class ScalingMode(val labelEn: String, val labelAr: String) {
    FIT_TO_PAGE("Fit to Page", "ملاءمة للصفحة"),
    FILL_PAGE("Fill Page", "ملء الصفحة"),
    ACTUAL_SIZE("Actual Size", "الحجم الفعلي")
}

enum class DuplexMode(val labelEn: String, val labelAr: String) {
    SINGLE_SIDED("Single-Sided", "وجه واحد"),
    LONG_EDGE("Double-Sided (Long Edge)", "وجهين (الحافة الطويلة)"),
    SHORT_EDGE("Double-Sided (Short Edge)", "وجهين (الحافة القصيرة)")
}

enum class PrintJobStatus(val labelEn: String, val labelAr: String) {
    QUEUED("Queued", "في الانتظار"),
    SUBMITTED("Submitted", "تم الإرسال"),
    PROCESSING("Processing", "قيد المعالجة"),
    COMPLETED("Completed", "مكتمل"),
    FAILED("Failed", "فشل"),
    CANCELLED("Cancelled", "ملغى"),
    UNKNOWN("Unknown", "غير معروف")
}

enum class DocumentType(val labelEn: String, val labelAr: String) {
    PDF("PDF", "PDF"),
    IMAGE("Image", "صورة"),
    OFFICE_DOCX("Word (DOCX)", "مستند Word"),
    OFFICE_XLSX("Excel (XLSX)", "جدول Excel"),
    OFFICE_PPTX("PowerPoint (PPTX)", "عرض PowerPoint"),
    OFFICE_LEGACY("Legacy Office", "مستند Office قديم"),
    TEXT("Text (TXT)", "ملف نصي")
}

data class DocumentItem(
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val documentType: DocumentType
)

data class PrintJobConfig(
    val documentUri: String,
    val documentName: String,
    val documentType: DocumentType,
    val totalPages: Int = 1,
    val pageRangeText: String = "All",
    val paperSize: PaperSize = StandardPaperSizes.A4,
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val colorMode: ColorMode = ColorMode.MONOCHROME,
    val copies: Int = 1,
    val quality: PrintQuality = PrintQuality.NORMAL,
    val scaling: ScalingMode = ScalingMode.FIT_TO_PAGE,
    val duplex: DuplexMode = DuplexMode.SINGLE_SIDED,
    val paperTray: String = "Auto",
    val marginMm: Float = 5f,
    val centerContent: Boolean = true,
    val maintainAspectRatio: Boolean = true
)

data class PrintingProfile(
    val id: Long = 0,
    val name: String,
    val paperSizeId: String = "A4",
    val orientation: PageOrientation = PageOrientation.PORTRAIT,
    val colorMode: ColorMode = ColorMode.MONOCHROME,
    val copies: Int = 1,
    val duplex: DuplexMode = DuplexMode.SINGLE_SIDED,
    val quality: PrintQuality = PrintQuality.NORMAL,
    val scaling: ScalingMode = ScalingMode.FIT_TO_PAGE,
    val marginMm: Float = 5f,
    val paperTray: String = "Auto",
    val isDefault: Boolean = false,
    val isBuiltIn: Boolean = false
)

data class DiagnosticsLogEntry(
    val timestamp: Long = System.currentTimeMillis(),
    val level: String,
    val source: String,
    val message: String
)
