package com.yaseenlibrary.print.documents.office

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.util.Xml
import com.yaseenlibrary.print.core.utilities.TempFileManager
import com.yaseenlibrary.print.domain.models.DocumentType
import com.yaseenlibrary.print.domain.models.PrintJobConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.File
import java.io.InputStream
import java.util.zip.ZipInputStream
import kotlin.math.roundToInt

data class ParsedOfficeContent(
    val title: String,
    val sections: List<String>,
    val isSupported: Boolean,
    val warningMessage: String? = null
)

class OfficeDocumentParser(private val context: Context) {

    suspend fun parseDocument(uri: Uri, type: DocumentType, displayName: String): ParsedOfficeContent =
        withContext(Dispatchers.IO) {
            try {
                when (type) {
                    DocumentType.TEXT -> {
                        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                        ParsedOfficeContent(displayName, text.lines().chunked(40).map { it.joinToString("
") }, true)
                    }
                    DocumentType.OFFICE_DOCX -> parseDocx(uri, displayName)
                    DocumentType.OFFICE_XLSX -> parseXlsx(uri, displayName)
                    DocumentType.OFFICE_PPTX -> parsePptx(uri, displayName)
                    DocumentType.OFFICE_LEGACY -> ParsedOfficeContent(
                        title = displayName,
                        sections = emptyList(),
                        isSupported = false,
                        warningMessage = "Legacy binary Office formats (.doc, .xls, .ppt) cannot be rendered offline without conversion. Please save as .docx/.xlsx/.pptx or PDF."
                    )
                    else -> ParsedOfficeContent(displayName, emptyList(), false, "Unsupported format")
                }
            } catch (e: Exception) {
                ParsedOfficeContent(displayName, emptyList(), false, e.localizedMessage)
            }
        }

    private fun parseDocx(uri: Uri, name: String): ParsedOfficeContent {
        val paragraphs = mutableListOf<String>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "word/document.xml") {
                        paragraphs.addAll(extractXmlTextBlocks(zis, paragraphTag = "p", textTag = "t"))
                        break
                    }
                    entry = zis.nextEntry
                }
            }
        }
        return ParsedOfficeContent(name, paragraphs.ifEmpty { listOf("(Empty DOCX document)") }, true)
    }

    private fun parseXlsx(uri: Uri, name: String): ParsedOfficeContent {
        val sharedStrings = mutableListOf<String>()
        val sheetRows = mutableListOf<String>()
        val xmlEntries = linkedMapOf<String, ByteArray>()

        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name == "xl/sharedStrings.xml" || entry.name.startsWith("xl/worksheets/sheet")) {
                        xmlEntries[entry.name] = zis.readBytes()
                    }
                    entry = zis.nextEntry
                }
            }
        }

        xmlEntries["xl/sharedStrings.xml"]?.inputStream()?.use { inp ->
            sharedStrings.addAll(extractXmlTextBlocks(inp, paragraphTag = "si", textTag = "t"))
        }

        xmlEntries.filterKeys { it.startsWith("xl/worksheets/sheet") }.toSortedMap().forEach { (sheetName, bytes) ->
            sheetRows.add("--- $sheetName ---")
            bytes.inputStream().use { inp ->
                val parser = Xml.newPullParser()
                parser.setInput(inp, "UTF-8")
                var event = parser.eventType
                var currentRow = mutableListOf<String>()
                var isSharedString = false
                var inValue = false
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            when (parser.name) {
                                "row" -> currentRow = mutableListOf()
                                "c" -> isSharedString = parser.getAttributeValue(null, "t") == "s"
                                "v" -> inValue = true
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inValue) {
                                val raw = parser.text.orEmpty()
                                val cellVal = if (isSharedString) {
                                    raw.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: raw
                                } else raw
                                currentRow.add(cellVal)
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name == "v") inValue = false
                            if (parser.name == "row" && currentRow.isNotEmpty()) {
                                sheetRows.add(currentRow.joinToString(" | "))
                            }
                        }
                    }
                    event = parser.next()
                }
            }
        }
        return ParsedOfficeContent(name, sheetRows.ifEmpty { listOf("(Empty XLSX workbook)") }, true)
    }

    private fun parsePptx(uri: Uri, name: String): ParsedOfficeContent {
        val slides = linkedMapOf<String, ByteArray>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ZipInputStream(stream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (entry.name.startsWith("ppt/slides/slide") && entry.name.endsWith(".xml")) {
                        slides[entry.name] = zis.readBytes()
                    }
                    entry = zis.nextEntry
                }
            }
        }
        val sections = slides.toSortedMap().entries.mapIndexed { idx, (_, bytes) ->
            val texts = bytes.inputStream().use { extractXmlTextBlocks(it, paragraphTag = "p", textTag = "t") }
            "Slide ${idx + 1}
" + texts.joinToString("
")
        }
        return ParsedOfficeContent(name, sections.ifEmpty { listOf("(Empty PPTX presentation)") }, true)
    }

    private fun extractXmlTextBlocks(input: InputStream, paragraphTag: String, textTag: String): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(input, "UTF-8")
        var event = parser.eventType
        val sb = StringBuilder()
        var inText = false
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    if (parser.name == paragraphTag) sb.clear()
                    if (parser.name == textTag) inText = true
                }
                XmlPullParser.TEXT -> {
                    if (inText) sb.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == textTag) inText = false
                    if (parser.name == paragraphTag) {
                        val line = sb.toString().trim()
                        if (line.isNotEmpty()) result.add(line)
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    suspend fun renderOfficeContentToPdf(content: ParsedOfficeContent, config: PrintJobConfig): File? =
        withContext(Dispatchers.IO) {
            if (!content.isSupported) return@withContext null
            val outFile = TempFileManager.createTempPdf(context, "office_print_")
            val pdfDoc = PdfDocument()
            try {
                val widthPt = ((config.paperSize.effectiveWidthMm(config.orientation) / 25.4f) * 72f).roundToInt().coerceAtLeast(72)
                val heightPt = ((config.paperSize.effectiveHeightMm(config.orientation) / 25.4f) * 72f).roundToInt().coerceAtLeast(72)
                val marginPt = ((config.marginMm / 25.4f) * 72f).coerceAtLeast(24f)
                val maxLineWidth = widthPt - 2f * marginPt

                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    textSize = if (config.paperSize.id == "A5") 10.5f else 11.5f
                    typeface = Typeface.SANS_SERIF
                }

                val wrappedLines = mutableListOf<String>()
                content.sections.forEach { block ->
                    block.lines().forEach { rawLine ->
                        var remaining = rawLine
                        while (remaining.isNotEmpty()) {
                            val count = paint.breakText(remaining, true, maxLineWidth, null).coerceAtLeast(1)
                            wrappedLines.add(remaining.substring(0, count))
                            remaining = remaining.substring(count)
                        }
                    }
                    wrappedLines.add("")
                }

                val lineHeight = paint.fontSpacing + 2f
                val linesPerPage = ((heightPt - 2f * marginPt) / lineHeight).toInt().coerceAtLeast(10)
                val pages = wrappedLines.chunked(linesPerPage).ifEmpty { listOf(listOf("")) }

                pages.forEachIndexed { pageIdx, lines ->
                    val pageInfo = PdfDocument.PageInfo.Builder(widthPt, heightPt, pageIdx + 1).create()
                    val page = pdfDoc.startPage(pageInfo)
                    page.canvas.drawColor(Color.WHITE)
                    var y = marginPt + paint.textSize
                    lines.forEach { line ->
                        page.canvas.drawText(line, marginPt, y, paint)
                        y += lineHeight
                    }
                    pdfDoc.finishPage(page)
                }
                outFile.outputStream().use { pdfDoc.writeTo(it) }
                outFile
            } catch (_: Exception) {
                outFile.delete()
                null
            } finally {
                runCatching { pdfDoc.close() }
            }
        }
}
