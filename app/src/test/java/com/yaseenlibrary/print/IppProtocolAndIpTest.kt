package com.yaseenlibrary.print

import com.yaseenlibrary.print.core.networking.IpValidator
import com.yaseenlibrary.print.printer.capabilities.PrinterCapabilityParser
import com.yaseenlibrary.print.printer.protocols.IppClient
import org.junit.Assert.*
import org.junit.Test

class IppProtocolAndIpTest {

    @Test
    fun ipValidatorChecksIpv4AndHostnames() {
        assertTrue(IpValidator.isValidIpv4("192.168.1.50"))
        assertFalse(IpValidator.isValidIpv4("999.168.1.1"))
        assertTrue(IpValidator.isValidIpOrHost("printer.local"))
        assertFalse(IpValidator.isValidIpOrHost(""))
        assertTrue(IpValidator.isValidPort(631))
        assertFalse(IpValidator.isValidPort(0))
    }

    @Test
    fun ippGetPrinterAttributesPayloadHasValidHeader() {
        val client = IppClient()
        val payload = client.buildGetPrinterAttributesPayload("ipp://192.168.1.50:631/ipp/print", 42)
        assertEquals(2.toByte(), payload[0]) // IPP major 2
        assertEquals(0.toByte(), payload[1]) // IPP minor 0
        assertEquals(0x00.toByte(), payload[2])
        assertEquals(0x0B.toByte(), payload[3]) // Get-Printer-Attributes
    }

    @Test
    fun capabilityParserDetectsA5AndColorAndDuplex() {
        val caps = PrinterCapabilityParser.fromIppAttributes(
            mapOf(
                "media-supported" to listOf("iso_a4_210x297mm", "iso_a5_148x210mm"),
                "color-supported" to listOf("true"),
                "sides-supported" to listOf("one-sided", "two-sided-long-edge"),
                "media-source-supported" to listOf("tray-1", "by-pass-tray")
            )
        )
        assertTrue(caps.isVerifiedFromPrinter)
        assertTrue(caps.supportsA4)
        assertTrue(caps.supportsA5)
        assertFalse(caps.supportsA3)
        assertTrue(caps.supportsColor)
        assertTrue(caps.supportsDuplex)
        assertNotNull(caps.a5TrayNote)
    }
}
