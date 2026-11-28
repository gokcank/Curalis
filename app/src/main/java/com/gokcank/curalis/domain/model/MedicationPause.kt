package com.gokcank.curalis.domain.model

import java.util.UUID

/** Bir ilacın etkin olmadığı dönemin nedeni (ADR-014). */
enum class PauseReason { SUSPENDED, ARCHIVED }

/**
 * Bir ilacın askıda ya da arşivde olduğu dönem (ADR-014). [endMillis] null ise dönem sürüyor.
 * Bu dönemlere düşen dozlar hiçbir ekranda gösterilmez.
 */
data class MedicationPause(
    val id: String = UUID.randomUUID().toString(),
    val medicationId: String,
    val reason: PauseReason,
    val startMillis: Long,
    val endMillis: Long? = null
) {
    /** [timeMillis] bu dönemin içinde mi: [startMillis] dahil, [endMillis] hariç. */
    fun covers(timeMillis: Long): Boolean = timeMillis >= startMillis && (endMillis == null || timeMillis < endMillis)
}
