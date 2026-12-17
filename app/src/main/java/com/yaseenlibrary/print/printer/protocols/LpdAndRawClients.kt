package com.yaseenlibrary.print.printer.protocols

import java.io.ByteArrayOutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.nio.charset.StandardCharsets

class LpdClient(private val timeoutMs: Int = 5000) {
    fun testConnection(host: String, port: Int = 515): Boolean {
        return Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            true
        }
    }

    fun sendPrintJob(
        host: String,
        port: Int = 515,
        queue: String = "lp",
        jobName: String,
        data: ByteArray
    ) {
        Socket().use { socket ->
            socket.soTimeout = timeoutMs * 2
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            val out = socket.getOutputStream()
            val inp = socket.getInputStream()

            // Receive printer job command: 0x02 <queue>\n
            out.write(0x02)
            out.write("$queue\n".toByteArray(StandardCharsets.US_ASCII))
            out.flush()
            checkAck(inp.read(), "LPD queue command rejected")

            val jobNum = "001"
            val hostName = "yaseen"
            val cfName = "cfA$jobNum$hostName"
            val dfName = "dfA$jobNum$hostName"
            val controlFile = "H$hostName\nPyaseen\nJ${jobName.take(31)}\nl$dfName\nU$dfName\n"
                .toByteArray(StandardCharsets.US_ASCII)

            // Control file (0x02)
            out.write(0x02)
            out.write("${controlFile.size} $cfName\n".toByteArray(StandardCharsets.US_ASCII))
            out.flush()
            checkAck(inp.read(), "LPD control header rejected")
            out.write(controlFile)
            out.write(0)
            out.flush()
            checkAck(inp.read(), "LPD control file rejected")

            // Data file (0x03)
            out.write(0x03)
            out.write("${data.size} $dfName\n".toByteArray(StandardCharsets.US_ASCII))
            out.flush()
            checkAck(inp.read(), "LPD data header rejected")
            out.write(data)
            out.write(0)
            out.flush()
            checkAck(inp.read(), "LPD data file rejected")
        }
    }

    private fun checkAck(byteVal: Int, errorMsg: String) {
        if (byteVal != 0) throw IllegalStateException("$errorMsg (code=$byteVal)")
    }
}

class RawSocketClient(private val timeoutMs: Int = 5000) {
    fun testConnection(host: String, port: Int = 9100): Boolean {
        return Socket().use { socket ->
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            true
        }
    }

    fun sendPjlWrappedPdfOrPostScript(
        host: String,
        port: Int = 9100,
        payload: ByteArray,
        formatHeader: String = "PDF"
    ) {
        Socket().use { socket ->
            socket.soTimeout = timeoutMs * 2
            socket.connect(InetSocketAddress(host, port), timeoutMs)
            val out = socket.getOutputStream()
            val pjlStart = "\u001B%-12345X@PJL ENTER LANGUAGE=$formatHeader\r\n"
                .toByteArray(StandardCharsets.US_ASCII)
            val pjlEnd = "\r\n\u001B%-12345X".toByteArray(StandardCharsets.US_ASCII)
            val stream = ByteArrayOutputStream(pjlStart.size + payload.size + pjlEnd.size)
            stream.write(pjlStart)
            stream.write(payload)
            stream.write(pjlEnd)
            out.write(stream.toByteArray())
            out.flush()
        }
    }
}
