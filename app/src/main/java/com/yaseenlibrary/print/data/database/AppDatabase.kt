package com.yaseenlibrary.print.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        PrinterEntity::class,
        PrintingProfileEntity::class,
        PrintingJobEntity::class,
        CustomPaperSizeEntity::class,
        ApplicationSettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun printerDao(): PrinterDao
    abstract fun profileDao(): PrintingProfileDao
    abstract fun jobDao(): PrintingJobDao
    abstract fun customPaperSizeDao(): CustomPaperSizeDao
    abstract fun appSettingsDao(): ApplicationSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "yaseen_library_print.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            CoroutineScope(Dispatchers.IO).launch {
                                INSTANCE?.let { seedDefaults(it) }
                            }
                        }
                    })
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun seedDefaults(db: AppDatabase) {
            if (db.profileDao().count() == 0) {
                db.profileDao().insertAll(
                    listOf(
                        PrintingProfileEntity(
                            name = "A4 Black & White",
                            paperSizeId = "A4",
                            orientation = "PORTRAIT",
                            colorMode = "MONOCHROME",
                            copies = 1,
                            duplex = "SINGLE_SIDED",
                            quality = "NORMAL",
                            scaling = "FIT_TO_PAGE",
                            marginMm = 5f,
                            paperTray = "Auto",
                            isDefault = true,
                            isBuiltIn = true
                        ),
                        PrintingProfileEntity(
                            name = "A4 Color",
                            paperSizeId = "A4",
                            orientation = "PORTRAIT",
                            colorMode = "COLOR",
                            copies = 1,
                            duplex = "SINGLE_SIDED",
                            quality = "HIGH",
                            scaling = "FIT_TO_PAGE",
                            marginMm = 5f,
                            paperTray = "Auto",
                            isDefault = false,
                            isBuiltIn = true
                        ),
                        PrintingProfileEntity(
                            name = "A5 Black & White",
                            paperSizeId = "A5",
                            orientation = "PORTRAIT",
                            colorMode = "MONOCHROME",
                            copies = 1,
                            duplex = "SINGLE_SIDED",
                            quality = "NORMAL",
                            scaling = "FIT_TO_PAGE",
                            marginMm = 4f,
                            paperTray = "Auto",
                            isDefault = false,
                            isBuiltIn = true
                        ),
                        PrintingProfileEntity(
                            name = "A5 Color",
                            paperSizeId = "A5",
                            orientation = "PORTRAIT",
                            colorMode = "COLOR",
                            copies = 1,
                            duplex = "SINGLE_SIDED",
                            quality = "HIGH",
                            scaling = "FIT_TO_PAGE",
                            marginMm = 4f,
                            paperTray = "Auto",
                            isDefault = false,
                            isBuiltIn = true
                        ),
                        PrintingProfileEntity(
                            name = "A3 Black & White",
                            paperSizeId = "A3",
                            orientation = "PORTRAIT",
                            colorMode = "MONOCHROME",
                            copies = 1,
                            duplex = "SINGLE_SIDED",
                            quality = "NORMAL",
                            scaling = "FIT_TO_PAGE",
                            marginMm = 6f,
                            paperTray = "Auto",
                            isDefault = false,
                            isBuiltIn = true
                        ),
                        PrintingProfileEntity(
                            name = "A3 Color",
                            paperSizeId = "A3",
                            orientation = "PORTRAIT",
                            colorMode = "COLOR",
                            copies = 1,
                            duplex = "SINGLE_SIDED",
                            quality = "HIGH",
                            scaling = "FIT_TO_PAGE",
                            marginMm = 6f,
                            paperTray = "Auto",
                            isDefault = false,
                            isBuiltIn = true
                        )
                    )
                )
            }
            db.appSettingsDao().upsert(ApplicationSettingsEntity())
        }
    }
}
