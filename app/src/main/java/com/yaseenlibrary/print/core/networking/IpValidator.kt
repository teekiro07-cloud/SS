package com.yaseenlibrary.print.core.networking

import java.net.Inet4Address
import java.net.InetAddress

object IpValidator {
    private val IPV4_REGEX = Regex(
        "^((25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)\.){3}(25[0-5]|2[0-4]\d|1\d\d|[1-9]?\d)$"
    )

    fun isValidIpOrHost(input: String): Boolean {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return false
        if (IPV4_REGEX.matches(trimmed)) return true
        // Basic hostname check (e.g. printer.local)
        val hostRegex = Regex("^[a-zA-Z0-9]([a-zA-Z0-9\-]{0,61}[a-zA-Z0-9])?(\.[a-zA-Z0-9]([a-zA-Z0-9\-]{0,61}[a-zA-Z0-9])?)*$")
        return hostRegex.matches(trimmed)
    }

    fun isValidIpv4(ip: String): Boolean = IPV4_REGEX.matches(ip.trim())

    fun isValidPort(port: Int): Boolean = port in 1..65535

    fun isLocalAddress(host: String): Boolean {
        return try {
            val addr = InetAddress.getByName(host)
            addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isLoopbackAddress
        } catch (_: Exception) {
            false
        }
    }
}
