package com.yaseenlibrary.print

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.yaseenlibrary.print.data.database.AppDatabase
import com.yaseenlibrary.print.data.database.PrinterEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DatabaseAndSettingsTest {
    private lateinit var db: AppDatabase

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun printerInsertAndDefaultSelectionPersists() = runBlocking {
        val id = db.printerDao().insert(
            PrinterEntity(
                name = "TA/UTAX Office",
                model = "UTAX P-4020 MFP",
                ipAddress = "192.168.1.100",
                port = 631,
                resourcePath = "/ipp/print",
                connectionMethod = "WIFI_IPP",
                isDefault = false,
                capabilitiesJson = "",
                lastConnectedAt = System.currentTimeMillis()
            )
        )
        db.printerDao().setDefaultPrinter(id)
        val saved = db.printerDao().getDefaultPrinter()
        assertEquals("TA/UTAX Office", saved?.name)
    }
}
