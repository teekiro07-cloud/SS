package com.yaseenlibrary.print.data.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PrinterDao {
    @Query("SELECT * FROM printers ORDER BY isDefault DESC, lastConnectedAt DESC, name ASC")
    fun observeAll(): Flow<List<PrinterEntity>>

    @Query("SELECT * FROM printers WHERE id = :id")
    suspend fun getById(id: Long): PrinterEntity?

    @Query("SELECT * FROM printers WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefaultPrinter(): PrinterEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PrinterEntity): Long

    @Update
    suspend fun update(entity: PrinterEntity)

    @Delete
    suspend fun delete(entity: PrinterEntity)

    @Query("UPDATE printers SET isDefault = 0")
    suspend fun clearDefault()

    @Transaction
    suspend fun setDefaultPrinter(printerId: Long) {
        clearDefault()
        val target = getById(printerId) ?: return
        update(target.copy(isDefault = true))
    }
}

@Dao
interface PrintingProfileDao {
    @Query("SELECT * FROM printing_profiles ORDER BY isDefault DESC, isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<PrintingProfileEntity>>

    @Query("SELECT COUNT(*) FROM printing_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PrintingProfileEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<PrintingProfileEntity>)

    @Update
    suspend fun update(entity: PrintingProfileEntity)

    @Delete
    suspend fun delete(entity: PrintingProfileEntity)

    @Query("UPDATE printing_profiles SET isDefault = 0")
    suspend fun clearDefault()

    @Query("UPDATE printing_profiles SET isDefault = 1 WHERE id = :id")
    suspend fun markDefault(id: Long)

    @Transaction
    suspend fun setDefaultProfile(id: Long) {
        clearDefault()
        markDefault(id)
    }
}

@Dao
interface PrintingJobDao {
    @Query("SELECT * FROM printing_jobs ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<PrintingJobEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PrintingJobEntity): Long

    @Update
    suspend fun update(entity: PrintingJobEntity)

    @Delete
    suspend fun delete(entity: PrintingJobEntity)

    @Query("DELETE FROM printing_jobs")
    suspend fun clearAll()
}

@Dao
interface CustomPaperSizeDao {
    @Query("SELECT * FROM custom_paper_sizes ORDER BY name ASC")
    fun observeAll(): Flow<List<CustomPaperSizeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CustomPaperSizeEntity): Long

    @Update
    suspend fun update(entity: CustomPaperSizeEntity)

    @Delete
    suspend fun delete(entity: CustomPaperSizeEntity)
}

@Dao
interface ApplicationSettingsDao {
    @Query("SELECT * FROM application_settings WHERE id = 1")
    fun observe(): Flow<ApplicationSettingsEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ApplicationSettingsEntity)
}
