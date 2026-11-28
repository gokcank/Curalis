package com.gokcank.curalis.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gokcank.curalis.data.local.entity.MedicationEntity
import com.gokcank.curalis.data.local.entity.MedicationPauseEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicationDao {

    // --- Askı ve arşiv dönemleri (ADR-014) ---

    @Query("SELECT * FROM medication_pauses")
    fun getAllPauses(): Flow<List<MedicationPauseEntity>>

    @Query("SELECT * FROM medication_pauses WHERE medicationId = :medicationId AND reason = :reason AND endMillis IS NULL LIMIT 1")
    suspend fun getOpenPause(medicationId: String, reason: String): MedicationPauseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPause(pause: MedicationPauseEntity)

    @Query("UPDATE medication_pauses SET endMillis = :endMillis WHERE medicationId = :medicationId AND reason = :reason AND endMillis IS NULL")
    suspend fun closeOpenPauses(medicationId: String, reason: String, endMillis: Long)

    @Query("DELETE FROM medication_pauses WHERE medicationId = :medicationId")
    suspend fun deletePauses(medicationId: String)

    @Query("UPDATE medication_pauses SET shiftDays = :days WHERE id = :pauseId")
    suspend fun setPauseShiftDays(pauseId: String, days: Int)

    /** "Kaldığı yerden" seçilerek kapanmış dönemler (ADR-015). */
    @Query("SELECT * FROM medication_pauses WHERE medicationId = :medicationId AND shiftDays > 0 AND endMillis IS NOT NULL")
    suspend fun getShiftedPauses(medicationId: String): List<MedicationPauseEntity>

    @Query("DELETE FROM treatment_group_members WHERE medicationId = :medicationId")
    suspend fun deleteGroupMemberships(medicationId: String)

    @Query("SELECT * FROM medications ORDER BY name ASC")
    fun getAllMedications(): Flow<List<MedicationEntity>>

    @Query("SELECT * FROM medications WHERE id = :id")
    fun getMedicationById(id: String): Flow<MedicationEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedication(medication: MedicationEntity)

    @Update
    suspend fun updateMedication(medication: MedicationEntity)

    @Delete
    suspend fun deleteMedication(medication: MedicationEntity)

    @Query("SELECT * FROM medication_days WHERE medicationId = :medicationId")
    fun getMedicationDays(medicationId: String): Flow<List<com.gokcank.curalis.data.local.entity.MedicationDaysEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicationDays(days: List<com.gokcank.curalis.data.local.entity.MedicationDaysEntity>)

    @Query("DELETE FROM medication_days WHERE medicationId = :medicationId")
    suspend fun deleteMedicationDays(medicationId: String)

    @Query("SELECT * FROM medication_times WHERE medicationId = :medicationId")
    fun getMedicationTimes(medicationId: String): Flow<List<com.gokcank.curalis.data.local.entity.MedicationTimeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMedicationTimes(times: List<com.gokcank.curalis.data.local.entity.MedicationTimeEntity>)

    @Query("DELETE FROM medication_times WHERE medicationId = :medicationId")
    suspend fun deleteMedicationTimes(medicationId: String)
}
