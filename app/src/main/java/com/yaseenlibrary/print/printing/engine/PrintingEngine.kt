package com.yaseenlibrary.print.printing.engine

import android.content.Context
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.yaseenlibrary.print.core.errors.PrintError
import com.yaseenlibrary.print.core.errors.PrintErrorType
import com.yaseenlibrary.print.domain.models.*
import com.yaseenlibrary.print.printer.adapters.*
import com.yaseenlibrary.print.printing.attributes.MediaSizeMapper
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

class PrintingEngine(private val context: Context) {

    fun validateBeforePrint(printer: PrinterInfo?, config: PrintJobConfig): PrintError? {
        if (printer == null) {
            return PrintError.fromType(PrintErrorType.PRINTER_NOT_FOUND)
        }
        if (printer.connectionMethod == ConnectionMethod.ANDROID_PRINT_SERVICE) {
            return null
        }
        if (printer.status != ConnectionStatus.CONNECTED) {
            return PrintError.fromType(PrintErrorType.PRINTER_OFFLINE, "Status: ${printer.status.name}")
        }
        if (printer.capabilities.isVerifiedFromPrinter) {
            if (config.paperSize.id.equals("A5", ignoreCase = true) && !printer.capabilities.supportsA5) {
                return PrintError.fromType(
                    PrintErrorType.A5_NOT_SUPPORTED,
                    printer.capabilities.a5TrayNote ?: "A5 (148 × 210 mm) not reported by ${printer.name}"
                )
            }
            if (!config.paperSize.isCustom && !printer.capabilities.supportsPaperSize(config.paperSize.id)) {
                return PrintError.fromType(
                    PrintErrorType.UNSUPPORTED_PAPER_SIZE,
                    "${config.paperSize.nameEn} not supported by ${printer.name}"
                )
            }
        }
        return null
    }

    suspend fun submitDirectNetworkPrint(
        printer: PrinterInfo,
        pdfFile: File,
        config: PrintJobConfig,
        timeoutMs: Int
    ): AdapterResult<PrintJobSubmissionResult> {
        val adapter: PrinterAdapter = when (printer.connectionMethod) {
            ConnectionMethod.WIFI_IPP, ConnectionMethod.LAN_IPP, ConnectionMethod.WIFI_DIRECT ->
                IppPrinterAdapter(printer.connectionMethod)
            ConnectionMethod.IPPS -> IppPrinterAdapter(ConnectionMethod.IPPS)
            ConnectionMethod.LPD -> LpdPrinterAdapter()
            ConnectionMethod.RAW_TCP -> RawPrinterAdapter()
            ConnectionMethod.USB_OTG, ConnectionMethod.ANDROID_PRINT_SERVICE -> {
                return AdapterResult.Failure(PrintError.fromType(PrintErrorType.UNSUPPORTED_PROTOCOL))
            }
        }
        val bytes = pdfFile.readBytes()
        return adapter.submitPdfJob(printer, bytes, config, timeoutMs)
    }

    fun launchAndroidPrintFramework(
        activityContext: Context,
        pdfFile: File,
        config: PrintJobConfig
    ) {
        val printManager = activityContext.getSystemService(Context.PRINT_SERVICE) as PrintManager
        val mediaSize = MediaSizeMapper.toAndroidMediaSize(config.paperSize, config.orientation)
        val colorMode = if (config.colorMode == ColorMode.COLOR) {
            PrintAttributes.COLOR_MODE_COLOR
        } else {
            PrintAttributes.COLOR_MODE_MONOCHROME
        }
        val duplexMode = when (config.duplex) {
            DuplexMode.SINGLE_SIDED -> PrintAttributes.DUPLEX_MODE_NONE
            DuplexMode.LONG_EDGE -> PrintAttributes.DUPLEX_MODE_LONG_EDGE
            DuplexMode.SHORT_EDGE -> PrintAttributes.DUPLEX_MODE_SHORT_EDGE
        }

        val attributes = PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setColorMode(colorMode)
            .setDuplexMode(duplexMode)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(config.documentName)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(config.totalPages.coerceAtLeast(1))
                    .build()
                callback.onLayoutFinished(info, newAttributes != oldAttributes)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                }
            }
        }
        printManager.print(config.documentName, adapter, attributes)
    }
}
