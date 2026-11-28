package com.gokcank.curalis.data.repository

import com.gokcank.curalis.data.local.dao.MedicationDao
import com.gokcank.curalis.data.local.entity.MedicationPauseEntity
import com.gokcank.curalis.domain.model.MedicationPause
import com.gokcank.curalis.domain.model.PauseReason
import com.gokcank.curalis.domain.repository.MedicationPauseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class MedicationPauseRepositoryImpl @Inject constructor(
    private val dao: MedicationDao
) : MedicationPauseRepository {

    override fun getAllPauses(): Flow<List<MedicationPause>> =
        dao.getAllPauses().map { rows -> rows.mapNotNull { it.toDomain() } }

    override suspend fun openPause(medicationId: String, reason: PauseReason, atMillis: Long) {
        if (dao.getOpenPause(medicationId, reason.name) != null) return
        dao.insertPause(
            MedicationPauseEntity(
                id = UUID.randomUUID().toString(),
                medicationId = medicationId,
                reason = reason.name,
                startMillis = atMillis,
                endMillis = null
            )
        )
    }

    override suspend fun closePause(medicationId: String, reason: PauseReason, atMillis: Long) {
        dao.closeOpenPauses(medicationId, reason.name, atMillis)
    }
}

fun MedicationPauseEntity.toDomain(): MedicationPause? {
    val parsedReason = PauseReason.entries.find { it.name == reason } ?: return null
    return MedicationPause(id, medicationId, parsedReason, startMillis, endMillis, plannedEndMillis, shiftDays, shiftOnAutoResume)
}

fun MedicationPause.toEntity() =
    MedicationPauseEntity(id, medicationId, reason.name, startMillis, endMillis, plannedEndMillis, shiftDays, shiftOnAutoResume)
