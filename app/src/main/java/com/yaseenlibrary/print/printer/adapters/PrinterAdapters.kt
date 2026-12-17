package com.yaseenlibrary.print.printer.adapters

import com.yaseenlibrary.print.core.errors.PrintError
import com.yaseenlibrary.print.core.errors.PrintErrorType
import com.yaseenlibrary.print.domain.models.*
import com.yaseenlibrary.print.printer.capabilities.PrinterCapabilityParser
import com.yaseenlibrary.print.printer.protocols.IppClient
import com.yaseenlibrary.print.printer.protocols.LpdClient
import com.yaseenlibrary.print.printer.protocols.RawSocketClient
import com.yaseenlibrary.print.printing.attributes.MediaSizeMapper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class AdapterResult<out T> {
    data class Success<T>(val data: T) : AdapterResult<T>()
    data class Failure(val error: PrintError) : AdapterResult<Nothing>()
}

interface PrinterAdapter {
    val supportedMethod: ConnectionMethod
    suspend fun connectAndQueryCapabilities(printer: PrinterInfo, timeoutMs: Int): AdapterResult<PrinterInfo>
    suspend fun submitPdfJob(
        printer: PrinterInfo,
        pdfBytes: ByteArray,
        config: PrintJobConfig,
        timeoutMs: Int
    ): AdapterResult<PrintJobSubmissionResult>
}

data class PrintJobSubmissionResult(
    val status: PrintJobStatus,
    val remoteJobId: Int? = null,
    val statusNote: String = ""
)

class IppPrinterAdapter(
    override val supportedMethod: ConnectionMethod = ConnectionMethod.WIFI_IPP
) : PrinterAdapter {
    override suspend fun connectAndQueryCapabilities(printer: PrinterInfo, timeoutMs: Int): AdapterResult<PrinterInfo> =
        withContext(Dispatchers.IO) {
            try {
                val useTls = printer.connectionMethod == ConnectionMethod.IPPS
                val client = IppClient(timeoutMs)
                val response = client.getPrinterAttributes(
                    host = printer.ipAddress,
                    port = printer.port,
                    resourcePath = printer.resourcePath,
                    useTls = useTls
                )
                if (!response.isSuccess) {
                    return@withContext AdapterResult.Failure(
                        PrintError.fromType(PrintErrorType.CONNECTION_FAILED, "IPP status 0x${response.statusCode.toString(16)}")
                    )
                }
                val caps = PrinterCapabilityParser.fromIppAttributes(response.attributes)
                val model = response.attributes["printer-make-and-model"]?.firstOrNull() ?: printer.model
                val updated = printer.copy(
                    model = model,
                    status = ConnectionStatus.CONNECTED,
                    capabilities = caps,
                    lastConnectedAt = System.currentTimeMillis()
                )
                AdapterResult.Success(updated)
            } catch (e: Exception) {
                AdapterResult.Failure(
                    PrintError.fromType(PrintErrorType.CONNECTION_FAILED, e.localizedMessage)
                )
            }
        }

    override suspend fun submitPdfJob(
        printer: PrinterInfo,
        pdfBytes: ByteArray,
        config: PrintJobConfig,
        timeoutMs: Int
    ): AdapterResult<PrintJobSubmissionResult> = withContext(Dispatchers.IO) {
        try {
            val useTls = printer.connectionMethod == ConnectionMethod.IPPS
            val client = IppClient(timeoutMs)
            val mediaKeyword = MediaSizeMapper.toIppMediaKeyword(config.paperSize)
            val sidesKeyword = when (config.duplex) {
                DuplexMode.SINGLE_SIDED -> "one-sided"
                DuplexMode.LONG_EDGE -> "two-sided-long-edge"
                DuplexMode.SHORT_EDGE -> "two-sided-short-edge"
            }
            val colorKeyword = if (config.colorMode == ColorMode.COLOR) "color" else "monochrome"
            val orientationEnum = if (config.orientation == PageOrientation.LANDSCAPE) 4 else 3

            val response = client.printJob(
                host = printer.ipAddress,
                port = printer.port,
                resourcePath = printer.resourcePath,
                useTls = useTls,
                jobName = config.documentName,
                documentFormat = "application/pdf",
                documentBytes = pdfBytes,
                copies = config.copies,
                mediaKeyword = mediaKeyword,
                sidesKeyword = sidesKeyword,
                colorModeKeyword = colorKeyword,
                orientationEnum = orientationEnum
            )
            if (response.isSuccess) {
                val jobId = response.attributes["job-id"]?.firstOrNull()?.toIntOrNull()
                AdapterResult.Success(
                    PrintJobSubmissionResult(
                        status = PrintJobStatus.SUBMITTED,
                        remoteJobId = jobId,
                        statusNote = "Job accepted by IPP printer (job-id=${jobId ?: "N/A"})."
                    )
                )
            } else {
                AdapterResult.Failure(
                    PrintError.fromType(PrintErrorType.PRINTING_JOB_FAILED, "IPP status 0x${response.statusCode.toString(16)}")
                )
            }
        } catch (e: Exception) {
            AdapterResult.Failure(PrintError.fromType(PrintErrorType.PRINTING_JOB_FAILED, e.localizedMessage))
        }
    }
}

class LpdPrinterAdapter : PrinterAdapter {
    override val supportedMethod = ConnectionMethod.LPD

    override suspend fun connectAndQueryCapabilities(printer: PrinterInfo, timeoutMs: Int): AdapterResult<PrinterInfo> =
        withContext(Dispatchers.IO) {
            try {
                val ok = LpdClient(timeoutMs).testConnection(printer.ipAddress, printer.port)
                if (!ok) return@withContext AdapterResult.Failure(PrintError.fromType(PrintErrorType.CONNECTION_FAILED))
                AdapterResult.Success(
                    printer.copy(
                        status = ConnectionStatus.CONNECTED,
                        capabilities = PrinterCapabilities(
                            isVerifiedFromPrinter = false,
                            printerStateMessage = "LPD port ${printer.port} reachable; LPD does not expose capability queries."
                        ),
                        lastConnectedAt = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                AdapterResult.Failure(PrintError.fromType(PrintErrorType.CONNECTION_FAILED, e.localizedMessage))
            }
        }

    override suspend fun submitPdfJob(
        printer: PrinterInfo,
        pdfBytes: ByteArray,
        config: PrintJobConfig,
        timeoutMs: Int
    ): AdapterResult<PrintJobSubmissionResult> = withContext(Dispatchers.IO) {
        try {
            LpdClient(timeoutMs).sendPrintJob(
                host = printer.ipAddress,
                port = printer.port,
                queue = "lp",
                jobName = config.documentName,
                data = pdfBytes
            )
            AdapterResult.Success(
                PrintJobSubmissionResult(
                    status = PrintJobStatus.UNKNOWN,
                    statusNote = "Submitted via LPD; LPD does not provide completion confirmation."
                )
            )
        } catch (e: Exception) {
            AdapterResult.Failure(PrintError.fromType(PrintErrorType.PRINTING_JOB_FAILED, e.localizedMessage))
        }
    }
}

class RawPrinterAdapter : PrinterAdapter {
    override val supportedMethod = ConnectionMethod.RAW_TCP

    override suspend fun connectAndQueryCapabilities(printer: PrinterInfo, timeoutMs: Int): AdapterResult<PrinterInfo> =
        withContext(Dispatchers.IO) {
            try {
                RawSocketClient(timeoutMs).testConnection(printer.ipAddress, printer.port)
                AdapterResult.Success(
                    printer.copy(
                        status = ConnectionStatus.CONNECTED,
                        capabilities = PrinterCapabilities(
                            isVerifiedFromPrinter = false,
                            printerStateMessage = "RAW port ${printer.port} reachable. Only PJL/PDF-capable printers accept direct PDF over RAW."
                        ),
                        lastConnectedAt = System.currentTimeMillis()
                    )
                )
            } catch (e: Exception) {
                AdapterResult.Failure(PrintError.fromType(PrintErrorType.CONNECTION_FAILED, e.localizedMessage))
            }
        }

    override suspend fun submitPdfJob(
        printer: PrinterInfo,
        pdfBytes: ByteArray,
        config: PrintJobConfig,
        timeoutMs: Int
    ): AdapterResult<PrintJobSubmissionResult> = withContext(Dispatchers.IO) {
        try {
            RawSocketClient(timeoutMs).sendPjlWrappedPdfOrPostScript(
                host = printer.ipAddress,
                port = printer.port,
                payload = pdfBytes,
                formatHeader = "PDF"
            )
            AdapterResult.Success(
                PrintJobSubmissionResult(
                    status = PrintJobStatus.UNKNOWN,
                    statusNote = "Sent via RAW 9100 with PJL PDF header; printer completion is not reported over RAW."
                )
            )
        } catch (e: Exception) {
            AdapterResult.Failure(PrintError.fromType(PrintErrorType.PRINTING_JOB_FAILED, e.localizedMessage))
        }
    }
}
