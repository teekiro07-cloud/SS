package com.yaseenlibrary.print.data.datastore

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.yaseenlibrary.print.core.utilities.AppLanguage
import com.yaseenlibrary.print.core.utilities.AppThemeMode
import com.yaseenlibrary.print.domain.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "yaseen_print_settings")

data class UserPreferences(
    val language: AppLanguage = AppLanguage.ARABIC,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val defaultPaperSizeId: String = "A4",
    val defaultOrientation: PageOrientation = PageOrientation.PORTRAIT,
    val defaultColorMode: ColorMode = ColorMode.MONOCHROME,
    val defaultCopies: Int = 1,
    val defaultQuality: PrintQuality = PrintQuality.NORMAL,
    val defaultTray: String = "Auto",
    val defaultPageRange: String = "All",
    val defaultScaling: ScalingMode = ScalingMode.FIT_TO_PAGE,
    val defaultDuplex: DuplexMode = DuplexMode.SINGLE_SIDED,
    val defaultMarginMm: Float = 5f,
    val saveLastPrintConfig: Boolean = true,
    val autoReconnect: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val connectionTimeoutMs: Int = 5000,
    val connectionRetries: Int = 2,
    val documentSortBy: String = "DATE",
    val pdfDefaultZoom: Float = 1.0f
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val DEFAULT_PAPER_SIZE = stringPreferencesKey("default_paper_size")
        val DEFAULT_ORIENTATION = stringPreferencesKey("default_orientation")
        val DEFAULT_COLOR_MODE = stringPreferencesKey("default_color_mode")
        val DEFAULT_COPIES = intPreferencesKey("default_copies")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val DEFAULT_TRAY = stringPreferencesKey("default_tray")
        val DEFAULT_PAGE_RANGE = stringPreferencesKey("default_page_range")
        val DEFAULT_SCALING = stringPreferencesKey("default_scaling")
        val DEFAULT_DUPLEX = stringPreferencesKey("default_duplex")
        val DEFAULT_MARGIN_MM = floatPreferencesKey("default_margin_mm")
        val SAVE_LAST_CONFIG = booleanPreferencesKey("save_last_config")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val NOTIFICATIONS = booleanPreferencesKey("notifications")
        val TIMEOUT_MS = intPreferencesKey("connection_timeout_ms")
        val RETRIES = intPreferencesKey("connection_retries")
        val DOC_SORT = stringPreferencesKey("doc_sort")
        val PDF_ZOOM = floatPreferencesKey("pdf_zoom")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE] ?: "ar"),
            themeMode = AppThemeMode.fromKey(prefs[Keys.THEME] ?: "system"),
            defaultPaperSizeId = prefs[Keys.DEFAULT_PAPER_SIZE] ?: "A4",
            defaultOrientation = runCatching { PageOrientation.valueOf(prefs[Keys.DEFAULT_ORIENTATION] ?: "PORTRAIT") }
                .getOrDefault(PageOrientation.PORTRAIT),
            defaultColorMode = runCatching { ColorMode.valueOf(prefs[Keys.DEFAULT_COLOR_MODE] ?: "MONOCHROME") }
                .getOrDefault(ColorMode.MONOCHROME),
            defaultCopies = (prefs[Keys.DEFAULT_COPIES] ?: 1).coerceIn(1, 99),
            defaultQuality = runCatching { PrintQuality.valueOf(prefs[Keys.DEFAULT_QUALITY] ?: "NORMAL") }
                .getOrDefault(PrintQuality.NORMAL),
            defaultTray = prefs[Keys.DEFAULT_TRAY] ?: "Auto",
            defaultPageRange = prefs[Keys.DEFAULT_PAGE_RANGE] ?: "All",
            defaultScaling = runCatching { ScalingMode.valueOf(prefs[Keys.DEFAULT_SCALING] ?: "FIT_TO_PAGE") }
                .getOrDefault(ScalingMode.FIT_TO_PAGE),
            defaultDuplex = runCatching { DuplexMode.valueOf(prefs[Keys.DEFAULT_DUPLEX] ?: "SINGLE_SIDED") }
                .getOrDefault(DuplexMode.SINGLE_SIDED),
            defaultMarginMm = prefs[Keys.DEFAULT_MARGIN_MM] ?: 5f,
            saveLastPrintConfig = prefs[Keys.SAVE_LAST_CONFIG] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true,
            connectionTimeoutMs = prefs[Keys.TIMEOUT_MS] ?: 5000,
            connectionRetries = prefs[Keys.RETRIES] ?: 2,
            documentSortBy = prefs[Keys.DOC_SORT] ?: "DATE",
            pdfDefaultZoom = prefs[Keys.PDF_ZOOM] ?: 1.0f
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.key }
    }

    suspend fun updatePrintingDefaults(
        paperSizeId: String? = null,
        orientation: PageOrientation? = null,
        colorMode: ColorMode? = null,
        copies: Int? = null,
        quality: PrintQuality? = null,
        tray: String? = null,
        pageRange: String? = null,
        scaling: ScalingMode? = null,
        duplex: DuplexMode? = null,
        marginMm: Float? = null
    ) {
        context.dataStore.edit { prefs ->
            paperSizeId?.let { prefs[Keys.DEFAULT_PAPER_SIZE] = it }
            orientation?.let { prefs[Keys.DEFAULT_ORIENTATION] = it.name }
            colorMode?.let { prefs[Keys.DEFAULT_COLOR_MODE] = it.name }
            copies?.let { prefs[Keys.DEFAULT_COPIES] = it.coerceIn(1, 99) }
            quality?.let { prefs[Keys.DEFAULT_QUALITY] = it.name }
            tray?.let { prefs[Keys.DEFAULT_TRAY] = it }
            pageRange?.let { prefs[Keys.DEFAULT_PAGE_RANGE] = it }
            scaling?.let { prefs[Keys.DEFAULT_SCALING] = it.name }
            duplex?.let { prefs[Keys.DEFAULT_DUPLEX] = it.name }
            marginMm?.let { prefs[Keys.DEFAULT_MARGIN_MM] = it }
        }
    }

    suspend fun updateAdvancedSettings(
        autoReconnect: Boolean? = null,
        saveLastConfig: Boolean? = null,
        notifications: Boolean? = null,
        timeoutMs: Int? = null,
        retries: Int? = null,
        docSort: String? = null
    ) {
        context.dataStore.edit { prefs ->
            autoReconnect?.let { prefs[Keys.AUTO_RECONNECT] = it }
            saveLastConfig?.let { prefs[Keys.SAVE_LAST_CONFIG] = it }
            notifications?.let { prefs[Keys.NOTIFICATIONS] = it }
            timeoutMs?.let { prefs[Keys.TIMEOUT_MS] = it.coerceIn(1000, 30000) }
            retries?.let { prefs[Keys.RETRIES] = it.coerceIn(0, 5) }
            docSort?.let { prefs[Keys.DOC_SORT] = it }
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
