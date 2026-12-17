package com.yaseenlibrary.print.documents.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.yaseenlibrary.print.core.utilities.TempFileManager
import com.yaseenlibrary.print.domain.models.PageOrientation
import com.yaseenlibrary.print.domain.models.PrintJobConfig
import com.yaseenlibrary.print.domain.models.ScalingMode
import com.yaseenlibrary.print.printing.attributes.MediaSizeMapper
import com.yaseenlibrary.print.printing.attributes.PageRangeParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

class PdfProcessor(private val context: Context) {

    suspend fun getPageCount(uri: Uri): Int = withContext(Dispatchers.IO) {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext 0
            renderer = PdfRenderer(pfd)
            renderer.pageCount
        } catch (_: Exception) {
            0
        } finally {
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    suspend fun renderPageBitmap(uri: Uri, pageIndex: Int, maxWidthPx: Int = 1080): Bitmap? =
        withContext(Dispatchers.IO) {
            var pfd: ParcelFileDescriptor? = null
            var renderer: PdfRenderer? = null
            try {
                pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext null
                renderer = PdfRenderer(pfd)
                if (pageIndex !in 0 until renderer.pageCount) return@withContext null
                renderer.openPage(pageIndex).use { page ->
                    val scale = (maxWidthPx.toFloat() / page.width.coerceAtLeast(1)).coerceIn(0.3f, 2.5f)
                    val w = (page.width * scale).roundToInt().coerceAtLeast(1)
                    val h = (page.height * scale).roundToInt().coerceAtLeast(1)
                    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                    bmp.eraseColor(Color.WHITE)
                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bmp
                }
            } catch (_: Exception) {
                null
            } finally {
                runCatching { renderer?.close() }
                runCatching { pfd?.close() }
            }
        }

    /**
     * Produces a printable temporary PDF formatted to exact paper dimensions (e.g. A5 148x210mm),
     * preserving the original user PDF untouched.
     */
    suspend fun preparePrintablePdf(uri: Uri, config: PrintJobConfig): File? = withContext(Dispatchers.IO) {
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        val outFile = TempFileManager.createTempPdf(context, "pdf_print_")
        val pdfDoc = PdfDocument()
        try {
            pfd = context.contentResolver.openFileDescriptor(uri, "r") ?: return@withContext null
            renderer = PdfRenderer(pfd)
            val selectedPages = PageRangeParser.parse(config.pageRangeText, renderer.pageCount)
            if (selectedPages.isEmpty()) return@withContext null

            val widthPt = ((config.paperSize.effectiveWidthMm(config.orientation) / 25.4f) * 72f).roundToInt().coerceAtLeast(72)
            val heightPt = ((config.paperSize.effectiveHeightMm(config.orientation) / 25.4f) * 72f).roundToInt().coerceAtLeast(72)
            val marginPt = ((config.marginMm / 25.4f) * 72f).coerceAtLeast(0f)

            selectedPages.forEachIndexed { outIdx, srcIdx ->
                renderer.openPage(srcIdx).use { srcPage ->
                    val renderScale = 2f
                    val bmpW = (srcPage.width * renderScale).roundToInt().coerceAtLeast(1)
                    val bmpH = (srcPage.height * renderScale).roundToInt().coerceAtLeast(1)
                    val pageBmp = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    pageBmp.eraseColor(Color.WHITE)
                    srcPage.render(pageBmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

                    val pageInfo = PdfDocument.PageInfo.Builder(widthPt, heightPt, outIdx + 1).create()
                    val outPage = pdfDoc.startPage(pageInfo)
                    drawBitmapOntoPageCanvas(outPage.canvas, pageBmp, widthPt, heightPt, marginPt, config)
                    pdfDoc.finishPage(outPage)
                    pageBmp.recycle()
                }
            }
            outFile.outputStream().use { pdfDoc.writeTo(it) }
            outFile
        } catch (_: Exception) {
            outFile.delete()
            null
        } finally {
            runCatching { pdfDoc.close() }
            runCatching { renderer?.close() }
            runCatching { pfd?.close() }
        }
    }

    private fun drawBitmapOntoPageCanvas(
        canvas: Canvas,
        bmp: Bitmap,
        pageW: Int,
        pageH: Int,
        marginPt: Float,
        config: PrintJobConfig
    ) {
        val availW = (pageW - 2f * marginPt).coerceAtLeast(10f)
        val availH = (pageH - 2f * marginPt).coerceAtLeast(10f)
        val scale = when (config.scaling) {
            ScalingMode.FIT_TO_PAGE -> minOf(availW / bmp.width, availH / bmp.height)
            ScalingMode.FILL_PAGE -> maxOf(availW / bmp.width, availH / bmp.height)
            ScalingMode.ACTUAL_SIZE -> 0.5f // Compensate 2x render scale
        }
        val drawW = bmp.width * scale
        val drawH = bmp.height * scale
        val left = if (config.centerContent) marginPt + (availW - drawW) / 2f else marginPt
        val top = if (config.centerContent) marginPt + (availH - drawH) / 2f else marginPt

        val matrix = Matrix().apply {
            postScale(scale, scale)
            postTranslate(left, top)
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(bmp, matrix, paint)
    }
}
