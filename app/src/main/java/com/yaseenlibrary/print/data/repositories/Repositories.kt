package com.yaseenlibrary.print.data.repositories

import com.yaseenlibrary.print.data.database.*
import com.yaseenlibrary.print.domain.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

class PrinterRepository(private val dao: PrinterDao) {
    val printersFlow: Flow<List<PrinterInfo>> = dao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun savePrinter(printer: PrinterInfo): Long {
        if (printer.isDefault) dao.clearDefault()
        return dao.insert(printer.toEntity())
    }

    suspend fun updatePrinter(printer: PrinterInfo) {
        dao.update(printer.toEntity())
    }

    suspend fun deletePrinter(printer: PrinterInfo) {
        dao.delete(printer.toEntity())
    }

    suspend fun setDefaultPrinter(id: Long) {
        dao.setDefaultPrinter(id)
    }

    private fun PrinterEntity.toDomain(): PrinterInfo {
        val caps = parseCapabilitiesJson(capabilitiesJson)
        return PrinterInfo(
            id = id,
            name = name,
            model = model,
            ipAddress = ipAddress,
            port = port,
            resourcePath = resourcePath,
            connectionMethod = runCatching { ConnectionMethod.valueOf(connectionMethod) }
                .getOrDefault(ConnectionMethod.WIFI_IPP),
            status = ConnectionStatus.NOT_CONNECTED,
            isDefault = isDefault,
            capabilities = caps,
            lastConnectedAt = lastConnectedAt
        )
    }

    private fun PrinterInfo.toEntity(): PrinterEntity {
        return PrinterEntity(
            id = id,
            name = name,
            model = model,
            ipAddress = ipAddress,
            port = port,
            resourcePath = resourcePath,
            connectionMethod = connectionMethod.name,
            isDefault = isDefault,
            capabilitiesJson = capabilitiesToJson(capabilities),
            lastConnectedAt = lastConnectedAt
        )
    }

    private fun capabilitiesToJson(c: PrinterCapabilities): String {
        return JSONObject().apply {
            put("media", JSONArray(c.supportedMediaSizes))
            put("a3", c.supportsA3)
            put("a4", c.supportsA4)
            put("a5", c.supportsA5)
            put("a6", c.supportsA6)
            put("letter", c.supportsLetter)
            put("legal", c.supportsLegal)
            put("color", c.supportsColor)
            put("duplex", c.supportsDuplex)
            put("duplexModes", JSONArray(c.duplexModes))
            put("trays", JSONArray(c.supportedTrays))
            put("dpi", JSONArray(c.supportedResolutionsDpi))
            put("mime", JSONArray(c.supportedMimeTypes))
            put("verified", c.isVerifiedFromPrinter)
            put("a5Note", c.a5TrayNote ?: "")
        }.toString()
    }

    private fun parseCapabilitiesJson(jsonStr: String): PrinterCapabilities {
        if (jsonStr.isBlank()) return PrinterCapabilities()
        return try {
            val obj = JSONObject(jsonStr)
            PrinterCapabilities(
                supportedMediaSizes = obj.optJSONArray("media")?.toStringList() ?: emptyList(),
                supportsA3 = obj.optBoolean("a3", false),
                supportsA4 = obj.optBoolean("a4", false),
                supportsA5 = obj.optBoolean("a5", false),
                supportsA6 = obj.optBoolean("a6", false),
                supportsLetter = obj.optBoolean("letter", false),
                supportsLegal = obj.optBoolean("legal", false),
                supportsColor = obj.optBoolean("color", false),
                supportsDuplex = obj.optBoolean("duplex", false),
                duplexModes = obj.optJSONArray("duplexModes")?.toStringList() ?: emptyList(),
                supportedTrays = obj.optJSONArray("trays")?.toStringList() ?: emptyList(),
                supportedResolutionsDpi = obj.optJSONArray("dpi")?.toIntList() ?: emptyList(),
                supportedMimeTypes = obj.optJSONArray("mime")?.toStringList() ?: emptyList(),
                isVerifiedFromPrinter = obj.optBoolean("verified", false),
                a5TrayNote = obj.optString("a5Note").ifBlank { null }
            )
        } catch (_: Exception) {
            PrinterCapabilities()
        }
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).map { optString(it) }.filter { it.isNotBlank() }

    private fun JSONArray.toIntList(): List<Int> =
        (0 until length()).mapNotNull { optInt(it, -1).takeIf { v -> v > 0 } }
}

class ProfileRepository(private val dao: PrintingProfileDao) {
    val profilesFlow: Flow<List<PrintingProfile>> = dao.observeAll().map { list ->
        list.map {
            PrintingProfile(
                id = it.id,
                name = it.name,
                paperSizeId = it.paperSizeId,
                orientation = runCatching { PageOrientation.valueOf(it.orientation) }.getOrDefault(PageOrientation.PORTRAIT),
                colorMode = runCatching { ColorMode.valueOf(it.colorMode) }.getOrDefault(ColorMode.MONOCHROME),
                copies = it.copies,
                duplex = runCatching { DuplexMode.valueOf(it.duplex) }.getOrDefault(DuplexMode.SINGLE_SIDED),
                quality = runCatching { PrintQuality.valueOf(it.quality) }.getOrDefault(PrintQuality.NORMAL),
                scaling = runCatching { ScalingMode.valueOf(it.scaling) }.getOrDefault(ScalingMode.FIT_TO_PAGE),
                marginMm = it.marginMm,
                paperTray = it.paperTray,
                isDefault = it.isDefault,
                isBuiltIn = it.isBuiltIn
            )
        }
    }

    suspend fun saveProfile(profile: PrintingProfile): Long {
        if (profile.isDefault) dao.clearDefault()
        return dao.insert(
            PrintingProfileEntity(
                id = profile.id,
                name = profile.name,
                paperSizeId = profile.paperSizeId,
                orientation = profile.orientation.name,
                colorMode = profile.colorMode.name,
                copies = profile.copies,
                duplex = profile.duplex.name,
                quality = profile.quality.name,
                scaling = profile.scaling.name,
                marginMm = profile.marginMm,
                paperTray = profile.paperTray,
                isDefault = profile.isDefault,
                isBuiltIn = profile.isBuiltIn
            )
        )
    }

    suspend fun deleteProfile(profile: PrintingProfile) {
        dao.delete(
            PrintingProfileEntity(
                id = profile.id,
                name = profile.name,
                paperSizeId = profile.paperSizeId,
                orientation = profile.orientation.name,
                colorMode = profile.colorMode.name,
                copies = profile.copies,
                duplex = profile.duplex.name,
                quality = profile.quality.name,
                scaling = profile.scaling.name,
                marginMm = profile.marginMm,
                paperTray = profile.paperTray,
                isDefault = profile.isDefault,
                isBuiltIn = profile.isBuiltIn
            )
        )
    }

    suspend fun setDefaultProfile(id: Long) = dao.setDefaultProfile(id)
}

class JobHistoryRepository(private val dao: PrintingJobDao) {
    val jobsFlow: Flow<List<PrintingJobEntity>> = dao.observeAll()

    suspend fun recordJob(job: PrintingJobEntity): Long = dao.insert(job)
    suspend fun updateJob(job: PrintingJobEntity) = dao.update(job)
    suspend fun deleteJob(job: PrintingJobEntity) = dao.delete(job)
    suspend fun clearHistory() = dao.clearAll()
}

class PaperSizeRepository(private val dao: CustomPaperSizeDao) {
    val customSizesFlow: Flow<List<PaperSize>> = dao.observeAll().map { list ->
        list.map {
            PaperSize(
                id = "CUSTOM_${it.id}",
                nameEn = it.name,
                nameAr = it.name,
                widthMm = it.widthMm,
                heightMm = it.heightMm,
                isCustom = true,
                pwgMediaName = "custom_${it.name.lowercase().replace(" ", "_")}_${it.widthMm.toInt()}x${it.heightMm.toInt()}mm"
            )
        }
    }

    suspend fun addCustomSize(name: String, widthMm: Float, heightMm: Float, unit: PaperUnit): Long {
        return dao.insert(CustomPaperSizeEntity(name = name, widthMm = widthMm, heightMm = heightMm, unit = unit.name))
    }

    suspend fun deleteCustomSize(idNum: Long, name: String, widthMm: Float, heightMm: Float) {
        dao.delete(CustomPaperSizeEntity(id = idNum, name = name, widthMm = widthMm, heightMm = heightMm, unit = "MM"))
    }
}
