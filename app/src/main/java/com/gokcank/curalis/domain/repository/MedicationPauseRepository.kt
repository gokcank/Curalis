package com.gokcank.curalis.domain.repository

import com.gokcank.curalis.domain.model.MedicationPause
import com.gokcank.curalis.domain.model.PauseReason
import kotlinx.coroutines.flow.Flow

/** İlaçların askı ve arşiv dönemleri (ADR-014). */
interface MedicationPauseRepository {
    fun getAllPauses(): Flow<List<MedicationPause>>

    /** [reason] için açık dönem yoksa [atMillis] anında yeni bir dönem açar; varsa planlanan dönüşü günceller. */
    suspend fun openPause(
        medicationId: String,
        reason: PauseReason,
        atMillis: Long,
        plannedEndMillis: Long? = null,
        shiftOnAutoResume: Boolean = false
    )

    /** [reason] için açık dönemi [atMillis] anında kapatır; açık dönem yoksa bir şey yapmaz. */
    suspend fun closePause(medicationId: String, reason: PauseReason, atMillis: Long)

    /** "Kaldığı yerden" seçilince kapanan dönemin kaydığı gün sayısı (ADR-015). */
    suspend fun setShiftDays(pauseId: String, days: Int)
}
