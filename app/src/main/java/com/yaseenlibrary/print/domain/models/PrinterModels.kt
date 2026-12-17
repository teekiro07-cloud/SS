package com.yaseenlibrary.print.domain.models

enum class ConnectionMethod(val labelEn: String, val labelAr: String, val defaultPort: Int) {
    WIFI_IPP("Wi-Fi / IPP", "واي فاي / IPP", 631),
    LAN_IPP("LAN / IPP", "شبكة محلية / IPP", 631),
    IPPS("Secure IPP (IPPS)", "IPP آمن (IPPS)", 443),
    LPD("LPD / LPR", "LPD / LPR", 515),
    RAW_TCP("RAW Socket (9100)", "منفذ RAW (9100)", 9100),
    WIFI_DIRECT("Wi-Fi Direct", "واي فاي مباشر", 631),
    USB_OTG("USB OTG", "كابل USB OTG", 0),
    ANDROID_PRINT_SERVICE("Android Print Service", "خدمة طباعة أندرويد", 0)
}

enum class ConnectionStatus {
    NOT_CONNECTED,
    SEARCHING,
    CONNECTING,
    CONNECTED,
    DISCONNECTED,
    CONNECTION_FAILED,
    UNSUPPORTED_PRINTER,
    UNKNOWN
}

data class PrinterCapabilities(
    val supportedMediaSizes: List<String> = emptyList(),
    val supportsA3: Boolean = false,
    val supportsA4: Boolean = false,
    val supportsA5: Boolean = false,
    val supportsA6: Boolean = false,
    val supportsLetter: Boolean = false,
    val supportsLegal: Boolean = false,
    val supportsColor: Boolean = false,
    val supportsDuplex: Boolean = false,
    val duplexModes: List<String> = emptyList(),
    val supportedTrays: List<String> = emptyList(),
    val supportedResolutionsDpi: List<Int> = emptyList(),
    val supportedMimeTypes: List<String> = emptyList(),
    val printerStateMessage: String? = null,
    val isVerifiedFromPrinter: Boolean = false,
    val a5TrayNote: String? = null
) {
    fun supportsPaperSize(paperSizeId: String): Boolean {
        if (!isVerifiedFromPrinter) return false
        return when (paperSizeId.uppercase()) {
            "A3" -> supportsA3
            "A4" -> supportsA4
            "A5" -> supportsA5
            "A6" -> supportsA6
            "LETTER" -> supportsLetter
            "LEGAL" -> supportsLegal
            else -> supportedMediaSizes.any { it.contains(paperSizeId, ignoreCase = true) }
        }
    }
}

data class PrinterInfo(
    val id: Long = 0,
    val name: String,
    val model: String = "",
    val ipAddress: String = "",
    val port: Int = 631,
    val resourcePath: String = "/ipp/print",
    val connectionMethod: ConnectionMethod = ConnectionMethod.WIFI_IPP,
    val status: ConnectionStatus = ConnectionStatus.NOT_CONNECTED,
    val isDefault: Boolean = false,
    val capabilities: PrinterCapabilities = PrinterCapabilities(),
    val lastConnectedAt: Long = 0L
)
