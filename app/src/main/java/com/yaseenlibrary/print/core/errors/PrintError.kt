package com.yaseenlibrary.print.core.errors

enum class PrintErrorType {
    PRINTER_NOT_FOUND,
    PRINTER_OFFLINE,
    CONNECTION_FAILED,
    UNSUPPORTED_PRINTER,
    UNSUPPORTED_PROTOCOL,
    UNSUPPORTED_FILE_FORMAT,
    UNSUPPORTED_PAPER_SIZE,
    A5_NOT_SUPPORTED,
    PAPER_TRAY_UNAVAILABLE,
    OUT_OF_PAPER,
    PRINTER_ERROR,
    NETWORK_DISCONNECTED,
    USB_DEVICE_UNSUPPORTED,
    PERMISSION_DENIED,
    INSUFFICIENT_STORAGE,
    DOCUMENT_RENDERING_FAILED,
    PRINTING_JOB_FAILED,
    PRINTING_STATUS_UNKNOWN
}

data class PrintError(
    val type: PrintErrorType,
    val titleEn: String,
    val titleAr: String,
    val explanationEn: String,
    val explanationAr: String,
    val actionEn: String,
    val actionAr: String,
    val details: String? = null,
    val isRetryable: Boolean = true
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun explanation(isArabic: Boolean): String = if (isArabic) explanationAr else explanationEn
    fun correctiveAction(isArabic: Boolean): String = if (isArabic) actionAr else actionEn

    companion object {
        fun fromType(type: PrintErrorType, details: String? = null): PrintError = when (type) {
            PrintErrorType.PRINTER_NOT_FOUND -> PrintError(
                type = type,
                titleEn = "Printer Not Found",
                titleAr = "لم يتم العثور على الطابعة",
                explanationEn = "No compatible printer responded on the local network or USB port.",
                explanationAr = "لم تستجب أي طابعة متوافقة على الشبكة المحلية أو منفذ USB.",
                actionEn = "Verify the printer is powered on and on the same Wi-Fi network, or add it manually by IP.",
                actionAr = "تأكد من تشغيل الطابعة واتصالها بنفس شبكة الواي فاي، أو أضفها يدوياً عبر عنوان IP.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.PRINTER_OFFLINE -> PrintError(
                type = type,
                titleEn = "Printer Offline",
                titleAr = "الطابعة غير متصلة",
                explanationEn = "The selected printer is currently offline or in deep sleep mode.",
                explanationAr = "الطابعة المحددة غير متصلة حالياً أو في وضع السكون.",
                actionEn = "Wake the printer, check its network cable or Wi-Fi indicator, and reconnect.",
                actionAr = "قم بتنشيط الطابعة وتحقق من كابل الشبكة أو مؤشر الواي فاي ثم أعد الاتصال.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.CONNECTION_FAILED -> PrintError(
                type = type,
                titleEn = "Connection Failed",
                titleAr = "فشل الاتصال",
                explanationEn = "Could not establish a verified printing session with the printer.",
                explanationAr = "تعذر إنشاء جلسة طباعة موثقة مع الطابعة.",
                actionEn = "Check IP address, port (631 for IPP, 515 for LPD, 9100 for RAW), and firewall settings.",
                actionAr = "تحقق من عنوان IP والمنفذ (631 لـ IPP أو 515 لـ LPD أو 9100 لـ RAW) وإعدادات الشبكة.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.UNSUPPORTED_PRINTER -> PrintError(
                type = type,
                titleEn = "Unsupported Printer",
                titleAr = "طابعة غير مدعومة",
                explanationEn = "This printer does not expose a supported direct printing protocol (IPP/IPPS/LPD) or compatible format.",
                explanationAr = "لا تدعم هذه الطابعة بروتوكول طباعة مباشر مدعوم (IPP/IPPS/LPD) أو صيغة متوافقة.",
                actionEn = "Use the Android System Print Service option if a vendor plugin is installed.",
                actionAr = "استخدم خدمة طباعة أندرويد للنظام في حال توفر إضافة الشركة المصنعة.",
                details = details,
                isRetryable = false
            )
            PrintErrorType.UNSUPPORTED_PROTOCOL -> PrintError(
                type = type,
                titleEn = "Unsupported Protocol",
                titleAr = "بروتوكول غير مدعوم",
                explanationEn = "The printer rejected the selected communication protocol or document MIME type.",
                explanationAr = "رفضت الطابعة بروتوكول الاتصال المحدد أو نوع بيانات المستند.",
                actionEn = "Switch the printer protocol to IPP (port 631) or use Android Print Framework.",
                actionAr = "بدّل بروتوكول الطابعة إلى IPP (منفذ 631) أو استخدم إطار طباعة أندرويد.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.UNSUPPORTED_FILE_FORMAT -> PrintError(
                type = type,
                titleEn = "Unsupported File Format",
                titleAr = "صيغة ملف غير مدعومة",
                explanationEn = "The selected file format cannot be rendered locally or printed directly.",
                explanationAr = "لا يمكن معالجة صيغة الملف المحدد محلياً أو طباعتها مباشرة.",
                actionEn = "Convert legacy binary files (.doc/.xls/.ppt) to PDF or OOXML (.docx/.xlsx/.pptx) first.",
                actionAr = "حوّل الملفات القديمة (.doc/.xls/.ppt) إلى PDF أو OOXML (.docx/.xlsx/.pptx) أولاً.",
                details = details,
                isRetryable = false
            )
            PrintErrorType.UNSUPPORTED_PAPER_SIZE -> PrintError(
                type = type,
                titleEn = "Unsupported Paper Size",
                titleAr = "مقاس ورق غير مدعوم",
                explanationEn = "The printer's reported capabilities do not include the selected paper size.",
                explanationAr = "قدرات الطابعة المكتشفة لا تتضمن مقاس الورق المحدد.",
                actionEn = "Choose a supported paper size from Printer Capabilities or check the printer tray.",
                actionAr = "اختر مقاس ورق مدعوماً من قدرات الطابعة أو تحقق من درج الورق.",
                details = details,
                isRetryable = false
            )
            PrintErrorType.A5_NOT_SUPPORTED -> PrintError(
                type = type,
                titleEn = "A5 Paper Not Supported",
                titleAr = "ورق A5 غير مدعوم",
                explanationEn = "The selected printer did not report A5 (148 × 210 mm) in its supported media list.",
                explanationAr = "لم تُبلغ الطابعة المحددة عن دعم مقاس A5 (148 × 210 مم) في قائمة الوسائط المدعومة.",
                actionEn = "Load A5 paper in a supported tray (e.g., Bypass/MP Tray) and refresh capabilities, or print via Android Print Service.",
                actionAr = "ضع ورق A5 في درج مدعوم (مثل الدرج اليدوي) وحدّث القدرات، أو اطبع عبر خدمة طباعة أندرويد.",
                details = details,
                isRetryable = false
            )
            PrintErrorType.PAPER_TRAY_UNAVAILABLE -> PrintError(
                type = type,
                titleEn = "Paper Tray Unavailable",
                titleAr = "درج الورق غير متاح",
                explanationEn = "The selected paper tray is empty, open, or not installed on this printer.",
                explanationAr = "درج الورق المحدد فارغ أو مفتوح أو غير متاح على هذه الطابعة.",
                actionEn = "Select Automatic Tray or verify the physical tray is closed and loaded.",
                actionAr = "اختر الدرج التلقائي أو تأكد من إغلاق الدرج الفعلي وتعبئته بالورق.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.OUT_OF_PAPER -> PrintError(
                type = type,
                titleEn = "Out of Paper",
                titleAr = "نفاد الورق",
                explanationEn = "The printer reported an out-of-paper condition.",
                explanationAr = "أبلغت الطابعة عن نفاد الورق.",
                actionEn = "Load the requested paper size into the printer tray and tap Retry.",
                actionAr = "ضع الورق بالمقاس المطلوب في الدرج ثم اضغط إعادة المحاولة.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.PRINTER_ERROR -> PrintError(
                type = type,
                titleEn = "Printer Hardware Error",
                titleAr = "خطأ في الطابعة",
                explanationEn = "The printer reported an active hardware or consumable state error (jam, cover open, or toner).",
                explanationAr = "أبلغت الطابعة عن خطأ فعلي (انحشار ورق، غطاء مفتوح، أو حبر).",
                actionEn = "Inspect the printer display panel, clear any alert, and retry.",
                actionAr = "افحص شاشة الطابعة وأزل سبب التنبيه ثم أعد المحاولة.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.NETWORK_DISCONNECTED -> PrintError(
                type = type,
                titleEn = "Network Disconnected",
                titleAr = "الشبكة غير متصلة",
                explanationEn = "Wi-Fi or local network connectivity is unavailable on this Android device.",
                explanationAr = "اتصال الواي فاي أو الشبكة المحلية غير متاح على جهاز أندرويد.",
                actionEn = "Enable Wi-Fi and connect to the printer's local network, or use USB OTG.",
                actionAr = "فعّل الواي فاي واتصل بالشبكة المحلية للطابعة، أو استخدم كابل USB OTG.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.USB_DEVICE_UNSUPPORTED -> PrintError(
                type = type,
                titleEn = "USB Device Unsupported",
                titleAr = "جهاز USB غير مدعوم",
                explanationEn = "USB Host is unavailable or the connected USB printer does not expose a standard USB Printer Class (0x07) interface.",
                explanationAr = "مضيف USB غير متاح أو أن الطابعة المتصلة لا توفر واجهة طابعة USB قياسية (0x07).",
                actionEn = "Use an OTG adapter on a USB-Host capable device or connect over Wi-Fi/LAN.",
                actionAr = "استخدم محول OTG على جهاز داعم أو اتصل عبر الواي فاي/الشبكة المحلية.",
                details = details,
                isRetryable = false
            )
            PrintErrorType.PERMISSION_DENIED -> PrintError(
                type = type,
                titleEn = "Permission Denied",
                titleAr = "تم رفض الإذن",
                explanationEn = "Required Android permission for local network discovery, USB access, or file access was denied.",
                explanationAr = "تم رفض الإذن المطلوب لاكتشاف الشبكة أو الوصول لـ USB أو قراءة الملف.",
                actionEn = "Grant the requested permission in App Settings and try again.",
                actionAr = "امنح الإذن المطلوب من إعدادات التطبيق ثم أعد المحاولة.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.INSUFFICIENT_STORAGE -> PrintError(
                type = type,
                titleEn = "Insufficient Storage",
                titleAr = "مساحة التخزين غير كافية",
                explanationEn = "Not enough temporary storage space to render or spool the print document.",
                explanationAr = "لا توجد مساحة تخزين مؤقتة كافية لمعالجة المستند للطباعة.",
                actionEn = "Clear temporary files in Application Settings or free device storage.",
                actionAr = "امسح الملفات المؤقتة من إعدادات التطبيق أو وفر مساحة على الجهاز.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.DOCUMENT_RENDERING_FAILED -> PrintError(
                type = type,
                titleEn = "Document Rendering Failed",
                titleAr = "فشلت معالجة المستند",
                explanationEn = "The document could not be decoded or rendered (corrupted, password-protected, or unsupported encoding).",
                explanationAr = "تعذر فك تشفير المستند أو عرضه (تالف أو محمي بكلمة مرور أو ترميز غير مدعوم).",
                actionEn = "Verify the file opens cleanly in another viewer and is not password-protected.",
                actionAr = "تأكد من سلامة الملف وأنه غير محمي بكلمة مرور.",
                details = details,
                isRetryable = false
            )
            PrintErrorType.PRINTING_JOB_FAILED -> PrintError(
                type = type,
                titleEn = "Printing Job Failed",
                titleAr = "فشلت مهمة الطباعة",
                explanationEn = "The print job was rejected or aborted during transmission or processing.",
                explanationAr = "تم رفض مهمة الطباعة أو إيقافها أثناء الإرسال أو المعالجة.",
                actionEn = "Review the error log in Diagnostics, check printer readiness, and retry.",
                actionAr = "راجع سجل الأخطاء في التشخيص وتحقق من جاهزية الطابعة ثم أعد المحاولة.",
                details = details,
                isRetryable = true
            )
            PrintErrorType.PRINTING_STATUS_UNKNOWN -> PrintError(
                type = type,
                titleEn = "Printing Status Unknown",
                titleAr = "حالة الطباعة غير معروفة",
                explanationEn = "The job was submitted, but the selected protocol or printer does not report live completion confirmation.",
                explanationAr = "تم إرسال المهمة، لكن البروتوكول أو الطابعة لا توفر تأكيد اكتمال مباشر.",
                actionEn = "Check the physical printer output tray to confirm printing completed.",
                actionAr = "تحقق من درج الإخراج في الطابعة للتأكد من اكتمال الطباعة.",
                details = details,
                isRetryable = false
            )
        }
    }
}
