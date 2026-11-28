package com.gokcank.curalis.domain.repository

import com.gokcank.curalis.domain.model.MedicationPause
import com.gokcank.curalis.domain.model.PauseReason
import kotlinx.coroutines.flow.Flow

/** İlaçların askı ve arşiv dönemleri (ADR-014). */
interface MedicationPauseRepository {
    fun getAllPauses(): Flow<List<MedicationPause>>

    /** [reason] için açık dönem yoksa [atMillis] anında yeni bir dönem açar. */
    suspend fun openPause(medicationId: String, reason: PauseReason, atMillis: Long)

    /** [reason] için açık dönemi [atMillis] anında kapatır; açık dönem yoksa bir şey yapmaz. */
    suspend fun closePause(medicationId: String, reason: PauseReason, atMillis: Long)
}
