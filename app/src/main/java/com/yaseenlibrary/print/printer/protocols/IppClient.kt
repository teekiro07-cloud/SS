package com.yaseenlibrary.print.printer.protocols

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import javax.net.ssl.HttpsURLConnection

data class IppResponse(
    val versionMajor: Int,
    val versionMinor: Int,
    val statusCode: Int,
    val requestId: Int,
    val attributes: Map<String, List<String>>
) {
    val isSuccess: Boolean get() = statusCode in 0x0000..0x00FF
}

class IppClient(
    private val timeoutMs: Int = 5000
) {
    companion object {
        const val OP_PRINT_JOB: Short = 0x0002
        const val OP_CANCEL_JOB: Short = 0x0008
        const val OP_GET_JOB_ATTRIBUTES: Short = 0x0009
        const val OP_GET_PRINTER_ATTRIBUTES: Short = 0x000B

        const val TAG_OPERATION_ATTR: Byte = 0x01
        const val TAG_JOB_ATTR: Byte = 0x02
        const val TAG_END_OF_ATTR: Byte = 0x03
        const val TAG_INTEGER: Byte = 0x21
        const val TAG_BOOLEAN: Byte = 0x22
        const val TAG_ENUM: Byte = 0x23
        const val TAG_NAME_WITHOUT_LANG: Byte = 0x42
        const val TAG_KEYWORD: Byte = 0x44
        const val TAG_URI: Byte = 0x45
        const val TAG_CHARSET: Byte = 0x47
        const val TAG_NATURAL_LANGUAGE: Byte = 0x48
        const val TAG_MIME_MEDIA_TYPE: Byte = 0x49
    }

    fun buildPrinterUri(host: String, port: Int, resourcePath: String, useTls: Boolean): String {
        val scheme = if (useTls) "ipps" else "ipp"
        val path = if (resourcePath.startsWith("/")) resourcePath else "/$resourcePath"
        return "$scheme://$host:$port$path"
    }

    fun buildHttpUrl(host: String, port: Int, resourcePath: String, useTls: Boolean): String {
        val scheme = if (useTls) "https" else "http"
        val path = if (resourcePath.startsWith("/")) resourcePath else "/$resourcePath"
        return "$scheme://$host:$port$path"
    }

    fun getPrinterAttributes(
        host: String,
        port: Int,
        resourcePath: String,
        useTls: Boolean = false
    ): IppResponse {
        val printerUri = buildPrinterUri(host, port, resourcePath, useTls)
        val payload = buildGetPrinterAttributesPayload(printerUri)
        val httpUrl = buildHttpUrl(host, port, resourcePath, useTls)
        return sendIppRequest(httpUrl, payload, useTls)
    }

    fun printJob(
        host: String,
        port: Int,
        resourcePath: String,
        useTls: Boolean,
        jobName: String,
        documentFormat: String,
        documentBytes: ByteArray,
        copies: Int,
        mediaKeyword: String,
        sidesKeyword: String,
        colorModeKeyword: String,
        orientationEnum: Int
    ): IppResponse {
        val printerUri = buildPrinterUri(host, port, resourcePath, useTls)
        val header = buildPrintJobPayload(
            printerUri = printerUri,
            jobName = jobName,
            documentFormat = documentFormat,
            copies = copies,
            mediaKeyword = mediaKeyword,
            sidesKeyword = sidesKeyword,
            colorModeKeyword = colorModeKeyword,
            orientationEnum = orientationEnum
        )
        val fullBody = ByteArray(header.size + documentBytes.size)
        System.arraycopy(header, 0, fullBody, 0, header.size)
        System.arraycopy(documentBytes, 0, fullBody, header.size, documentBytes.size)
        val httpUrl = buildHttpUrl(host, port, resourcePath, useTls)
        return sendIppRequest(httpUrl, fullBody, useTls)
    }

    fun cancelJob(
        host: String,
        port: Int,
        resourcePath: String,
        useTls: Boolean,
        jobId: Int
    ): IppResponse {
        val printerUri = buildPrinterUri(host, port, resourcePath, useTls)
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeByte(2)
            out.writeByte(0)
            out.writeShort(OP_CANCEL_JOB.toInt())
            out.writeInt(3)
            out.writeByte(TAG_OPERATION_ATTR.toInt())
            writeStringAttr(out, TAG_CHARSET, "attributes-charset", "utf-8")
            writeStringAttr(out, TAG_NATURAL_LANGUAGE, "attributes-natural-language", "en")
            writeStringAttr(out, TAG_URI, "printer-uri", printerUri)
            writeIntAttr(out, TAG_INTEGER, "job-id", jobId)
            out.writeByte(TAG_END_OF_ATTR.toInt())
        }
        return sendIppRequest(buildHttpUrl(host, port, resourcePath, useTls), baos.toByteArray(), useTls)
    }

    fun buildGetPrinterAttributesPayload(printerUri: String, requestId: Int = 1): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeByte(2) // IPP 2.0
            out.writeByte(0)
            out.writeShort(OP_GET_PRINTER_ATTRIBUTES.toInt())
            out.writeInt(requestId)
            out.writeByte(TAG_OPERATION_ATTR.toInt())
            writeStringAttr(out, TAG_CHARSET, "attributes-charset", "utf-8")
            writeStringAttr(out, TAG_NATURAL_LANGUAGE, "attributes-natural-language", "en")
            writeStringAttr(out, TAG_URI, "printer-uri", printerUri)
            writeStringAttr(out, TAG_KEYWORD, "requested-attributes", "printer-name")
            writeAdditionalValue(out, TAG_KEYWORD, "printer-make-and-model")
            writeAdditionalValue(out, TAG_KEYWORD, "printer-state")
            writeAdditionalValue(out, TAG_KEYWORD, "printer-state-reasons")
            writeAdditionalValue(out, TAG_KEYWORD, "media-supported")
            writeAdditionalValue(out, TAG_KEYWORD, "media-source-supported")
            writeAdditionalValue(out, TAG_KEYWORD, "color-supported")
            writeAdditionalValue(out, TAG_KEYWORD, "sides-supported")
            writeAdditionalValue(out, TAG_KEYWORD, "printer-resolution-supported")
            writeAdditionalValue(out, TAG_KEYWORD, "document-format-supported")
            out.writeByte(TAG_END_OF_ATTR.toInt())
        }
        return baos.toByteArray()
    }

    fun buildPrintJobPayload(
        printerUri: String,
        jobName: String,
        documentFormat: String,
        copies: Int,
        mediaKeyword: String,
        sidesKeyword: String,
        colorModeKeyword: String,
        orientationEnum: Int,
        requestId: Int = 2
    ): ByteArray {
        val baos = ByteArrayOutputStream()
        DataOutputStream(baos).use { out ->
            out.writeByte(2)
            out.writeByte(0)
            out.writeShort(OP_PRINT_JOB.toInt())
            out.writeInt(requestId)

            out.writeByte(TAG_OPERATION_ATTR.toInt())
            writeStringAttr(out, TAG_CHARSET, "attributes-charset", "utf-8")
            writeStringAttr(out, TAG_NATURAL_LANGUAGE, "attributes-natural-language", "en")
            writeStringAttr(out, TAG_URI, "printer-uri", printerUri)
            writeStringAttr(out, TAG_NAME_WITHOUT_LANG, "requesting-user-name", "yaseen-android")
            writeStringAttr(out, TAG_NAME_WITHOUT_LANG, "job-name", jobName.take(127))
            writeStringAttr(out, TAG_MIME_MEDIA_TYPE, "document-format", documentFormat)

            out.writeByte(TAG_JOB_ATTR.toInt())
            writeIntAttr(out, TAG_INTEGER, "copies", copies.coerceIn(1, 99))
            if (mediaKeyword.isNotBlank()) {
                writeStringAttr(out, TAG_KEYWORD, "media", mediaKeyword)
            }
            if (sidesKeyword.isNotBlank()) {
                writeStringAttr(out, TAG_KEYWORD, "sides", sidesKeyword)
            }
            if (colorModeKeyword.isNotBlank()) {
                writeStringAttr(out, TAG_KEYWORD, "print-color-mode", colorModeKeyword)
            }
            writeIntAttr(out, TAG_ENUM, "orientation-requested", orientationEnum)

            out.writeByte(TAG_END_OF_ATTR.toInt())
        }
        return baos.toByteArray()
    }

    private fun writeStringAttr(out: DataOutputStream, tag: Byte, name: String, value: String) {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        val valBytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(tag.toInt())
        out.writeShort(nameBytes.size)
        out.write(nameBytes)
        out.writeShort(valBytes.size)
        out.write(valBytes)
    }

    private fun writeAdditionalValue(out: DataOutputStream, tag: Byte, value: String) {
        val valBytes = value.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(tag.toInt())
        out.writeShort(0)
        out.writeShort(valBytes.size)
        out.write(valBytes)
    }

    private fun writeIntAttr(out: DataOutputStream, tag: Byte, name: String, value: Int) {
        val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
        out.writeByte(tag.toInt())
        out.writeShort(nameBytes.size)
        out.write(nameBytes)
        out.writeShort(4)
        out.writeInt(value)
    }

    private fun sendIppRequest(httpUrl: String, body: ByteArray, useTls: Boolean): IppResponse {
        val url = URL(httpUrl)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = timeoutMs
            readTimeout = timeoutMs * 2
            requestMethod = "POST"
            doOutput = true
            doInput = true
            setRequestProperty("Content-Type", "application/ipp")
            setRequestProperty("Accept", "application/ipp")
            setFixedLengthStreamingMode(body.size)
        }
        if (useTls && conn is HttpsURLConnection) {
            // Uses system default TrustManager for IPPS
        }
        conn.outputStream.use { it.write(body) }
        val responseBytes = (if (conn.responseCode in 200..299) conn.inputStream else conn.errorStream)
            ?.use { readAllBytesCompat(it) } ?: ByteArray(0)
        conn.disconnect()
        return parseIppResponse(responseBytes)
    }

    private fun readAllBytesCompat(input: InputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val data = ByteArray(8192)
        var n: Int
        while (input.read(data, 0, data.size).also { n = it } != -1) {
            buffer.write(data, 0, n)
        }
        return buffer.toByteArray()
    }

    fun parseIppResponse(bytes: ByteArray): IppResponse {
        if (bytes.size < 8) {
            return IppResponse(2, 0, 0x0500, 0, emptyMap())
        }
        val buf = ByteBuffer.wrap(bytes)
        val major = buf.get().toInt() and 0xFF
        val minor = buf.get().toInt() and 0xFF
        val statusCode = buf.short.toInt() and 0xFFFF
        val requestId = buf.int

        val attrs = linkedMapOf<String, MutableList<String>>()
        var currentAttrName: String? = null

        while (buf.hasRemaining()) {
            val tag = buf.get()
            if (tag == TAG_END_OF_ATTR) break
            if (tag in 0x00..0x0F) {
                currentAttrName = null
                continue
            }
            if (buf.remaining() < 2) break
            val nameLen = buf.short.toInt() and 0xFFFF
            if (buf.remaining() < nameLen) break
            val nameBytes = ByteArray(nameLen)
            buf.get(nameBytes)
            val name = if (nameLen > 0) String(nameBytes, StandardCharsets.UTF_8) else currentAttrName
            if (nameLen > 0) currentAttrName = name

            if (buf.remaining() < 2) break
            val valLen = buf.short.toInt() and 0xFFFF
            if (buf.remaining() < valLen) break
            val valBytes = ByteArray(valLen)
            buf.get(valBytes)

            val parsedValue = when (tag) {
                TAG_INTEGER, TAG_ENUM -> {
                    if (valLen == 4) ByteBuffer.wrap(valBytes).int.toString() else ""
                }
                TAG_BOOLEAN -> {
                    if (valLen == 1) (valBytes[0].toInt() != 0).toString() else "false"
                }
                else -> String(valBytes, StandardCharsets.UTF_8)
            }
            if (!name.isNullOrBlank() && parsedValue.isNotBlank()) {
                attrs.getOrPut(name) { mutableListOf() }.add(parsedValue)
            }
        }
        return IppResponse(major, minor, statusCode, requestId, attrs)
    }
}
