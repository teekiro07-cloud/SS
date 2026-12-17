package com.yaseenlibrary.print.documents.images

import android.content.Context
import android.graphics.*
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.yaseenlibrary.print.core.utilities.TempFileManager
import com.yaseenlibrary.print.domain.models.ColorMode
import com.yaseenlibrary.print.domain.models.PrintJobConfig
import com.yaseenlibrary.print.domain.models.ScalingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

class ImageProcessor(private val context: Context) {

    suspend fun decodeSampledBitmap(uri: Uri, maxDimPx: Int = 1600): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sampleSize = 1
            val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxSide / sampleSize > maxDimPx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun preparePrintableImagePdf(
        imageUris: List<Uri>,
        rotationDegrees: Float,
        config: PrintJobConfig
    ): File? = withContext(Dispatchers.IO) {
        if (imageUris.isEmpty()) return@withContext null
        val outFile = TempFileManager.createTempPdf(context, "img_print_")
        val pdfDoc = PdfDocument()
        try {
            val widthPt = ((config.paperSize.effectiveWidthMm(config.orientation) / 25.4f) * 72f).roundToInt().coerceAtLeast(72)
            val heightPt = ((config.paperSize.effectiveHeightMm(config.orientation) / 25.4f) * 72f).roundToInt().coerceAtLeast(72)
            val marginPt = ((config.marginMm / 25.4f) * 72f).coerceAtLeast(0f)

            imageUris.forEachIndexed { idx, uri ->
                val raw = decodeSampledBitmap(uri, 2000) ?: return@forEachIndexed
                val rotated = if (rotationDegrees % 360f != 0f) {
                    val m = Matrix().apply { postRotate(rotationDegrees) }
                    Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true).also {
                        if (it !== raw) raw.recycle()
                    }
                } else raw

                val pageInfo = PdfDocument.PageInfo.Builder(widthPt, heightPt, idx + 1).create()
                val page = pdfDoc.startPage(pageInfo)
                val availW = (widthPt - 2f * marginPt).coerceAtLeast(10f)
                val availH = (heightPt - 2f * marginPt).coerceAtLeast(10f)
                val scale = when (config.scaling) {
                    ScalingMode.FIT_TO_PAGE -> minOf(availW / rotated.width, availH / rotated.height)
                    ScalingMode.FILL_PAGE -> maxOf(availW / rotated.width, availH / rotated.height)
                    ScalingMode.ACTUAL_SIZE -> minOf(1f, minOf(availW / rotated.width, availH / rotated.height))
                }
                val drawW = rotated.width * scale
                val drawH = rotated.height * scale
                val left = if (config.centerContent) marginPt + (availW - drawW) / 2f else marginPt
                val top = if (config.centerContent) marginPt + (availH - drawH) / 2f else marginPt

                val matrix = Matrix().apply {
                    postScale(scale, scale)
                    postTranslate(left, top)
                }
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    if (config.colorMode == ColorMode.MONOCHROME) {
                        val cm = ColorMatrix().apply { setSaturation(0f) }
                        colorFilter = ColorMatrixColorFilter(cm)
                    }
                }
                page.canvas.drawColor(Color.WHITE)
                page.canvas.drawBitmap(rotated, matrix, paint)
                pdfDoc.finishPage(page)
                rotated.recycle()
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
