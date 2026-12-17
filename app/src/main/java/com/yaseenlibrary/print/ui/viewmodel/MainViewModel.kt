package com.yaseenlibrary.print.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yaseenlibrary.print.core.errors.PrintError
import com.yaseenlibrary.print.core.errors.PrintErrorType
import com.yaseenlibrary.print.core.networking.IpValidator
import com.yaseenlibrary.print.core.networking.NetworkMonitor
import com.yaseenlibrary.print.core.networking.NetworkStatusInfo
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.core.utilities.AppThemeMode
import com.yaseenlibrary.print.core.utilities.LocaleHelper
import com.yaseenlibrary.print.core.utilities.TempFileManager
import com.yaseenlibrary.print.data.database.AppDatabase
import com.yaseenlibrary.print.data.database.PrintingJobEntity
import com.yaseenlibrary.print.data.datastore.SettingsDataStore
import com.yaseenlibrary.print.data.datastore.UserPreferences
import com.yaseenlibrary.print.data.repositories.*
import com.yaseenlibrary.print.documents.browser.DocumentBrowserManager
import com.yaseenlibrary.print.documents.images.ImageProcessor
import com.yaseenlibrary.print.documents.office.OfficeDocumentParser
import com.yaseenlibrary.print.documents.office.ParsedOfficeContent
import com.yaseenlibrary.print.documents.pdf.PdfProcessor
import com.yaseenlibrary.print.domain.models.*
import com.yaseenlibrary.print.printer.adapters.*
import com.yaseenlibrary.print.printer.connection.UsbPrinterDevice
import com.yaseenlibrary.print.printer.connection.UsbPrinterManager
import com.yaseenlibrary.print.printer.discovery.NsdPrinterDiscovery
import com.yaseenlibrary.print.printing.engine.PrintingEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getInstance(application)
    private val settingsStore = SettingsDataStore(application)
    private val printerRepo = PrinterRepository(db.printerDao())
    private val profileRepo = ProfileRepository(db.profileDao())
    private val jobHistoryRepo = JobHistoryRepository(db.jobDao())
    private val paperSizeRepo = PaperSizeRepository(db.customPaperSizeDao())

    private val networkMonitor = NetworkMonitor(application)
    private val nsdDiscovery = NsdPrinterDiscovery(application)
    val usbPrinterManager = UsbPrinterManager(application)
    private val printingEngine = PrintingEngine(application)
    private val docBrowser = DocumentBrowserManager(application)
    private val pdfProcessor = PdfProcessor(application)
    private val imageProcessor = ImageProcessor(application)
    private val officeParser = OfficeDocumentParser(application)

    val preferences: StateFlow<UserPreferences> = settingsStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val savedPrinters: StateFlow<List<PrinterInfo>> = printerRepo.printersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val profiles: StateFlow<List<PrintingProfile>> = profileRepo.profilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val jobHistory: StateFlow<List<PrintingJobEntity>> = jobHistoryRepo.jobsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val customPaperSizes: StateFlow<List<PaperSize>> = paperSizeRepo.customSizesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val networkStatus: StateFlow<NetworkStatusInfo> = networkMonitor.observeNetwork()
        .stateIn(viewModelScope, SharingStarted.Eagerly, networkMonitor.currentNetworkInfo())

    private val _selectedPrinter = MutableStateFlow<PrinterInfo?>(null)
    val selectedPrinter: StateFlow<PrinterInfo?> = _selectedPrinter.asStateFlow()

    private val _discoveredPrinters = MutableStateFlow<List<PrinterInfo>>(emptyList())
    val discoveredPrinters: StateFlow<List<PrinterInfo>> = _discoveredPrinters.asStateFlow()

    private val _isDiscovering = MutableStateFlow(false)
    val isDiscovering: StateFlow<Boolean> = _isDiscovering.asStateFlow()

    private val _usbPrinters = MutableStateFlow<List<UsbPrinterDevice>>(emptyList())
    val usbPrinters: StateFlow<List<UsbPrinterDevice>> = _usbPrinters.asStateFlow()

    private val _recentDocuments = MutableStateFlow<List<DocumentItem>>(emptyList())
    val recentDocuments: StateFlow<List<DocumentItem>> = _recentDocuments.asStateFlow()

    private val _activeDocument = MutableStateFlow<DocumentItem?>(null)
    val activeDocument: StateFlow<DocumentItem?> = _activeDocument.asStateFlow()

    private val _selectedImageUris = MutableStateFlow<List<Uri>>(emptyList())
    val selectedImageUris: StateFlow<List<Uri>> = _selectedImageUris.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _previewPdfPageIndex = MutableStateFlow(0)
    val previewPdfPageIndex: StateFlow<Int> = _previewPdfPageIndex.asStateFlow()

    private val _previewPdfTotalPages = MutableStateFlow(1)
    val previewPdfTotalPages: StateFlow<Int> = _previewPdfTotalPages.asStateFlow()

    private val _officeContent = MutableStateFlow<ParsedOfficeContent?>(null)
    val officeContent: StateFlow<ParsedOfficeContent?> = _officeContent.asStateFlow()

    private val _printConfig = MutableStateFlow(
        PrintJobConfig(
            documentUri = "",
            documentName = "",
            documentType = DocumentType.PDF
        )
    )
    val printConfig: StateFlow<PrintJobConfig> = _printConfig.asStateFlow()

    private val _activeError = MutableStateFlow<PrintError?>(null)
    val activeError: StateFlow<PrintError?> = _activeError.asStateFlow()

    private val _currentJobStatus = MutableStateFlow(PrintJobStatus.QUEUED)
    val currentJobStatus: StateFlow<PrintJobStatus> = _currentJobStatus.asStateFlow()

    private val _currentJobMessage = MutableStateFlow("")
    val currentJobMessage: StateFlow<String> = _currentJobMessage.asStateFlow()

    private val _diagnosticsLogs = MutableStateFlow<List<DiagnosticsLogEntry>>(emptyList())
    val diagnosticsLogs: StateFlow<List<DiagnosticsLogEntry>> = _diagnosticsLogs.asStateFlow()

    private var discoveryJob: Job? = null

    init {
        viewModelScope.launch {
            savedPrinters.collect { list ->
                if (_selectedPrinter.value == null && list.isNotEmpty()) {
                    _selectedPrinter.value = list.firstOrNull { it.isDefault } ?: list.first()
                }
            }
        }
        logDiag("INFO", "App", "Yaseen Library Print initialized (minSdk=29)")
    }

    fun logDiag(level: String, source: String, message: String) {
        _diagnosticsLogs.update { listOf(DiagnosticsLogEntry(level = level, source = source, message = message)) + it.take(199) }
    }

    fun dismissError() {
        _activeError.value = null
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsStore.setLanguage(language)
            LocaleHelper.applyLanguage(language)
            logDiag("INFO", "Settings", "Language changed to ${language.code}")
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            settingsStore.setThemeMode(mode)
        }
    }

    fun startPrinterDiscovery() {
        if (!networkStatus.value.isConnected) {
            _activeError.value = PrintError.fromType(PrintErrorType.NETWORK_DISCONNECTED)
            return
        }
        discoveryJob?.cancel()
        _isDiscovering.value = true
        _discoveredPrinters.value = emptyList()
        logDiag("INFO", "Discovery", "Starting NSD/mDNS discovery (_ipp._tcp, _ipps._tcp, _printer._tcp, _pdl-datastream._tcp)")
        discoveryJob = viewModelScope.launch {
            nsdDiscovery.discoverPrinters().collect { list ->
                _discoveredPrinters.value = list
            }
        }
    }

    fun stopPrinterDiscovery() {
        discoveryJob?.cancel()
        _isDiscovering.value = false
    }

    fun refreshUsbPrinters() {
        _usbPrinters.value = usbPrinterManager.discoverUsbPrinters()
    }

    fun selectAndConnectPrinter(printer: PrinterInfo) {
        _selectedPrinter.value = printer.copy(status = ConnectionStatus.CONNECTING)
        viewModelScope.launch {
            val timeout = preferences.value.connectionTimeoutMs
            val result = when (printer.connectionMethod) {
                ConnectionMethod.WIFI_IPP, ConnectionMethod.LAN_IPP, ConnectionMethod.WIFI_DIRECT ->
                    IppPrinterAdapter(printer.connectionMethod).connectAndQueryCapabilities(printer, timeout)
                ConnectionMethod.IPPS ->
                    IppPrinterAdapter(ConnectionMethod.IPPS).connectAndQueryCapabilities(printer, timeout)
                ConnectionMethod.LPD ->
                    LpdPrinterAdapter().connectAndQueryCapabilities(printer, timeout)
                ConnectionMethod.RAW_TCP ->
                    RawPrinterAdapter().connectAndQueryCapabilities(printer, timeout)
                ConnectionMethod.ANDROID_PRINT_SERVICE ->
                    AdapterResult.Success(printer.copy(status = ConnectionStatus.CONNECTED))
                ConnectionMethod.USB_OTG ->
                    AdapterResult.Failure(PrintError.fromType(PrintErrorType.USB_DEVICE_UNSUPPORTED))
            }
            when (result) {
                is AdapterResult.Success -> {
                    _selectedPrinter.value = result.data
                    val savedId = printerRepo.savePrinter(result.data)
                    _selectedPrinter.value = result.data.copy(id = savedId)
                    logDiag("INFO", "Connection", "Connected to ${result.data.name} (${result.data.ipAddress})")
                }
                is AdapterResult.Failure -> {
                    _selectedPrinter.value = printer.copy(status = ConnectionStatus.CONNECTION_FAILED)
                    _activeError.value = result.error
                    logDiag("ERROR", "Connection", "Failed connecting to ${printer.ipAddress}: ${result.error.details}")
                }
            }
        }
    }

    fun addManualPrinter(
        name: String,
        ip: String,
        port: Int,
        method: ConnectionMethod,
        resourcePath: String,
        setAsDefault: Boolean
    ): Boolean {
        if (!IpValidator.isValidIpOrHost(ip) || !IpValidator.isValidPort(port)) {
            _activeError.value = PrintError.fromType(PrintErrorType.CONNECTION_FAILED, "Invalid IP/host or port")
            return false
        }
        val printer = PrinterInfo(
            name = name.ifBlank { "Printer $ip" },
            ipAddress = ip.trim(),
            port = port,
            resourcePath = resourcePath.ifBlank { "/ipp/print" },
            connectionMethod = method,
            isDefault = setAsDefault
        )
        selectAndConnectPrinter(printer)
        return true
    }

    fun removePrinter(printer: PrinterInfo) {
        viewModelScope.launch {
            printerRepo.deletePrinter(printer)
            if (_selectedPrinter.value?.id == printer.id) _selectedPrinter.value = null
        }
    }

    fun setDefaultPrinter(printer: PrinterInfo) {
        viewModelScope.launch {
            printerRepo.setDefaultPrinter(printer.id)
            _selectedPrinter.value = printer.copy(isDefault = true)
        }
    }

    fun openDocument(uri: Uri) {
        viewModelScope.launch {
            val item = docBrowser.inspectUri(uri) ?: run {
                _activeError.value = PrintError.fromType(PrintErrorType.DOCUMENT_RENDERING_FAILED)
                return@launch
            }
            _activeDocument.value = item
            _recentDocuments.update { list -> (listOf(item) + list.filterNot { it.uriString == item.uriString }).take(15) }

            val prefs = preferences.value
            val defaultPaper = StandardPaperSizes.findById(prefs.defaultPaperSizeId)
                ?: customPaperSizes.value.firstOrNull { it.id == prefs.defaultPaperSizeId }
                ?: StandardPaperSizes.A4

            _printConfig.value = PrintJobConfig(
                documentUri = item.uriString,
                documentName = item.displayName,
                documentType = item.documentType,
                paperSize = defaultPaper,
                orientation = prefs.defaultOrientation,
                colorMode = prefs.defaultColorMode,
                copies = prefs.defaultCopies,
                quality = prefs.defaultQuality,
                scaling = prefs.defaultScaling,
                duplex = prefs.defaultDuplex,
                paperTray = prefs.defaultTray,
                marginMm = prefs.defaultMarginMm
            )

            when (item.documentType) {
                DocumentType.PDF -> {
                    val count = pdfProcessor.getPageCount(uri)
                    _previewPdfTotalPages.value = count.coerceAtLeast(1)
                    _previewPdfPageIndex.value = 0
                    _printConfig.update { it.copy(totalPages = count.coerceAtLeast(1)) }
                    _previewBitmap.value = pdfProcessor.renderPageBitmap(uri, 0)
                }
                DocumentType.IMAGE -> {
                    _selectedImageUris.value = listOf(uri)
                    _previewBitmap.value = imageProcessor.decodeSampledBitmap(uri)
                }
                else -> {
                    val parsed = officeParser.parseDocument(uri, item.documentType, item.displayName)
                    _officeContent.value = parsed
                    if (!parsed.isSupported) {
                        _activeError.value = PrintError.fromType(PrintErrorType.UNSUPPORTED_FILE_FORMAT, parsed.warningMessage)
                    }
                }
            }
        }
    }

    fun openMultipleImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _selectedImageUris.value = uris
        openDocument(uris.first())
    }

    fun loadPdfPage(index: Int) {
        val uriStr = _activeDocument.value?.uriString ?: return
        val clamped = index.coerceIn(0, (_previewPdfTotalPages.value - 1).coerceAtLeast(0))
        _previewPdfPageIndex.value = clamped
        viewModelScope.launch {
            _previewBitmap.value = pdfProcessor.renderPageBitmap(Uri.parse(uriStr), clamped)
        }
    }

    fun updatePrintConfig(transform: (PrintJobConfig) -> PrintJobConfig) {
        _printConfig.update(transform)
    }

    fun applyProfile(profile: PrintingProfile) {
        val paper = StandardPaperSizes.findById(profile.paperSizeId)
            ?: customPaperSizes.value.firstOrNull { it.id == profile.paperSizeId }
            ?: StandardPaperSizes.A4
        _printConfig.update {
            it.copy(
                paperSize = paper,
                orientation = profile.orientation,
                colorMode = profile.colorMode,
                copies = profile.copies,
                duplex = profile.duplex,
                quality = profile.quality,
                scaling = profile.scaling,
                marginMm = profile.marginMm,
                paperTray = profile.paperTray
            )
        }
    }

    fun saveProfile(profile: PrintingProfile) {
        viewModelScope.launch { profileRepo.saveProfile(profile) }
    }

    fun deleteProfile(profile: PrintingProfile) {
        viewModelScope.launch { profileRepo.deleteProfile(profile) }
    }

    fun addCustomPaperSize(name: String, width: Float, height: Float, unit: PaperUnit): Boolean {
        if (!StandardPaperSizes.validateCustomDimensions(width, height, unit)) return false
        val wMm = if (unit == PaperUnit.INCH) width * 25.4f else width
        val hMm = if (unit == PaperUnit.INCH) height * 25.4f else height
        viewModelScope.launch {
            paperSizeRepo.addCustomSize(name.trim(), wMm, hMm, unit)
        }
        return true
    }

    fun executePrintJob(activityContext: Context, useAndroidPrintServiceFallback: Boolean = false) {
        val config = _printConfig.value
        val printer = _selectedPrinter.value

        if (!useAndroidPrintServiceFallback) {
            val validationError = printingEngine.validateBeforePrint(printer, config)
            if (validationError != null) {
                _activeError.value = validationError
                return
            }
        }

        _currentJobStatus.value = PrintJobStatus.PROCESSING
        _currentJobMessage.value = "Preparing ${config.documentName} (${config.paperSize.nameEn} ${config.orientation.labelEn})…"

        viewModelScope.launch {
            val docUri = Uri.parse(config.documentUri)
            val printablePdf = when (config.documentType) {
                DocumentType.PDF -> pdfProcessor.preparePrintablePdf(docUri, config)
                DocumentType.IMAGE -> imageProcessor.preparePrintableImagePdf(
                    _selectedImageUris.value.ifEmpty { listOf(docUri) },
                    0f,
                    config
                )
                else -> {
                    val parsed = _officeContent.value
                    if (parsed != null && parsed.isSupported) {
                        officeParser.renderOfficeContentToPdf(parsed, config)
                    } else null
                }
            }

            if (printablePdf == null) {
                _currentJobStatus.value = PrintJobStatus.FAILED
                val err = PrintError.fromType(PrintErrorType.DOCUMENT_RENDERING_FAILED)
                _activeError.value = err
                recordJobToHistory(config, printer, PrintJobStatus.FAILED, err.explanationEn)
                return@launch
            }

            if (useAndroidPrintServiceFallback || printer == null || printer.connectionMethod == ConnectionMethod.ANDROID_PRINT_SERVICE) {
                printingEngine.launchAndroidPrintFramework(activityContext, printablePdf, config)
                _currentJobStatus.value = PrintJobStatus.SUBMITTED
                _currentJobMessage.value = "Handed off to Android System Print Service."
                recordJobToHistory(config, printer, PrintJobStatus.SUBMITTED, "Submitted to Android Print Framework")
                return@launch
            }

            when (val res = printingEngine.submitDirectNetworkPrint(printer, printablePdf, config, preferences.value.connectionTimeoutMs)) {
                is AdapterResult.Success -> {
                    _currentJobStatus.value = res.data.status
                    _currentJobMessage.value = res.data.statusNote
                    recordJobToHistory(config, printer, res.data.status, res.data.statusNote)
                    logDiag("INFO", "PrintEngine", res.data.statusNote)
                }
                is AdapterResult.Failure -> {
                    _currentJobStatus.value = PrintJobStatus.FAILED
                    _currentJobMessage.value = res.error.explanationEn
                    _activeError.value = res.error
                    recordJobToHistory(config, printer, PrintJobStatus.FAILED, res.error.explanationEn)
                    logDiag("ERROR", "PrintEngine", res.error.details ?: res.error.explanationEn)
                }
            }
        }
    }

    private suspend fun recordJobToHistory(
        config: PrintJobConfig,
        printer: PrinterInfo?,
        status: PrintJobStatus,
        note: String
    ) {
        jobHistoryRepo.recordJob(
            PrintingJobEntity(
                documentName = config.documentName,
                documentUri = config.documentUri,
                printerName = printer?.name ?: "Android Print Service",
                printerModel = printer?.model ?: "",
                timestamp = System.currentTimeMillis(),
                pageCount = config.totalPages,
                copies = config.copies,
                paperSizeId = config.paperSize.nameEn,
                orientation = config.orientation.name,
                colorMode = config.colorMode.name,
                settingsSummary = "${config.paperSize.nameEn} • ${config.orientation.labelEn} • ${config.colorMode.labelEn} • x${config.copies}",
                status = status.name,
                statusMessage = note
            )
        )
    }

    fun updatePrintingDefaults(
        paperSizeId: String? = null,
        orientation: PageOrientation? = null,
        colorMode: ColorMode? = null,
        copies: Int? = null,
        quality: PrintQuality? = null,
        scaling: ScalingMode? = null,
        duplex: DuplexMode? = null
    ) {
        viewModelScope.launch {
            settingsStore.updatePrintingDefaults(
                paperSizeId = paperSizeId,
                orientation = orientation,
                colorMode = colorMode,
                copies = copies,
                quality = quality,
                scaling = scaling,
                duplex = duplex
            )
        }
    }

    fun updateAdvancedSettings(autoReconnect: Boolean? = null, timeoutMs: Int? = null, retries: Int? = null) {
        viewModelScope.launch {
            settingsStore.updateAdvancedSettings(autoReconnect = autoReconnect, timeoutMs = timeoutMs, retries = retries)
        }
    }

    fun clearTempCache(): Int = TempFileManager.clearTempFiles(getApplication())

    fun resetAllPreferences() {
        viewModelScope.launch { settingsStore.resetAll() }
    }

    fun deleteHistoryJob(job: PrintingJobEntity) {
        viewModelScope.launch { jobHistoryRepo.deleteJob(job) }
    }

    fun clearHistory() {
        viewModelScope.launch { jobHistoryRepo.clearHistory() }
    }
}
