package com.gokcank.curalis.data.backup

import com.gokcank.curalis.data.local.entity.MedicationEntity
import com.gokcank.curalis.data.local.entity.MedicationPauseEntity
import com.gokcank.curalis.domain.model.PauseReason
import java.util.UUID

/**
 * Askı ve arşiv dönemi bilgisi olmayan (sürüm 3'ten eski) bir yedek geri yüklenince, askıdaki ve
 * arşivdeki ilaçlar için [now] anında açık dönemler (ADR-014). Gerçek başlangıç bilinmez.
 */
object MedicationPauseBackfill {
    fun openPeriodsFor(medications: List<MedicationEntity>, now: Long): List<MedicationPauseEntity> =
        medications.flatMap { medication ->
            listOfNotNull(
                PauseReason.SUSPENDED.takeIf { medication.isSuspended },
                PauseReason.ARCHIVED.takeIf { medication.isArchived }
            ).map { reason ->
                MedicationPauseEntity(UUID.randomUUID().toString(), medication.id, reason.name, now, null)
            }
        }
}
