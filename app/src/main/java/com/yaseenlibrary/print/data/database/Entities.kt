package com.yaseenlibrary.print.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "printers")
data class PrinterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val model: String,
    val ipAddress: String,
    val port: Int,
    val resourcePath: String,
    val connectionMethod: String,
    val isDefault: Boolean,
    val capabilitiesJson: String,
    val lastConnectedAt: Long
)

@Entity(tableName = "printing_profiles")
data class PrintingProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val paperSizeId: String,
    val orientation: String,
    val colorMode: String,
    val copies: Int,
    val duplex: String,
    val quality: String,
    val scaling: String,
    val marginMm: Float,
    val paperTray: String,
    val isDefault: Boolean,
    val isBuiltIn: Boolean
)

@Entity(tableName = "printing_jobs")
data class PrintingJobEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val documentName: String,
    val documentUri: String,
    val printerName: String,
    val printerModel: String,
    val timestamp: Long,
    val pageCount: Int,
    val copies: Int,
    val paperSizeId: String,
    val orientation: String,
    val colorMode: String,
    val settingsSummary: String,
    val status: String,
    val statusMessage: String
)

@Entity(tableName = "custom_paper_sizes")
data class CustomPaperSizeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val widthMm: Float,
    val heightMm: Float,
    val unit: String
)

@Entity(tableName = "application_settings")
data class ApplicationSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val languageCode: String = "ar",
    val themeMode: String = "system",
    val defaultPaperSizeId: String = "A4",
    val defaultOrientation: String = "PORTRAIT",
    val defaultColorMode: String = "MONOCHROME",
    val defaultCopies: Int = 1,
    val autoReconnect: Boolean = true,
    val connectionTimeoutMs: Int = 5000,
    val connectionRetries: Int = 2
)
