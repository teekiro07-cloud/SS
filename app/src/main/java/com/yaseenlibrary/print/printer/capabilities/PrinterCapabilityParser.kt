package com.yaseenlibrary.print.printer.capabilities

import com.yaseenlibrary.print.domain.models.PrinterCapabilities

object PrinterCapabilityParser {
    fun fromIppAttributes(attrs: Map<String, List<String>>): PrinterCapabilities {
        val media = attrs["media-supported"] ?: emptyList()
        val trays = attrs["media-source-supported"] ?: emptyList()
        val sides = attrs["sides-supported"] ?: emptyList()
        val mime = attrs["document-format-supported"] ?: emptyList()
        val colorSupported = attrs["color-supported"]?.firstOrNull()?.equals("true", ignoreCase = true) ?: false
        val stateReasons = attrs["printer-state-reasons"]?.joinToString(", ")

        val lowerMedia = media.map { it.lowercase() }
        val supportsA3 = lowerMedia.any { it.contains("a3") || it.contains("297x420") }
        val supportsA4 = lowerMedia.any { it.contains("a4") || it.contains("210x297") }
        val supportsA5 = lowerMedia.any { it.contains("a5") || it.contains("148x210") }
        val supportsA6 = lowerMedia.any { it.contains("a6") || it.contains("105x148") }
        val supportsLetter = lowerMedia.any { it.contains("letter") || it.contains("8.5x11") }
        val supportsLegal = lowerMedia.any { it.contains("legal") || it.contains("8.5x14") }

        val supportsDuplex = sides.any { it.contains("two-sided", ignoreCase = true) }

        val a5TrayNote = if (supportsA5 && trays.any { it.contains("manual", true) || it.contains("by-pass", true) || it.contains("tray", true) }) {
            "A5 supported; verify physical tray or bypass/MP tray is loaded with A5 (148 × 210 mm)."
        } else if (!supportsA5) {
            "Printer did not advertise A5 (iso_a5_148x210mm) in media-supported."
        } else null

        val resolutions = attrs["printer-resolution-supported"]?.mapNotNull { raw ->
            Regex("(\d{3,4})").find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
        }?.distinct()?.sorted() ?: emptyList()

        return PrinterCapabilities(
            supportedMediaSizes = media,
            supportsA3 = supportsA3,
            supportsA4 = supportsA4,
            supportsA5 = supportsA5,
            supportsA6 = supportsA6,
            supportsLetter = supportsLetter,
            supportsLegal = supportsLegal,
            supportsColor = colorSupported,
            supportsDuplex = supportsDuplex,
            duplexModes = sides,
            supportedTrays = trays,
            supportedResolutionsDpi = resolutions,
            supportedMimeTypes = mime,
            printerStateMessage = stateReasons,
            isVerifiedFromPrinter = true,
            a5TrayNote = a5TrayNote
        )
    }
}
