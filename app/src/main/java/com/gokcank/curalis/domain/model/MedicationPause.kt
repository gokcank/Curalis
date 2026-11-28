package com.gokcank.curalis.domain.model

import java.util.UUID

/** Bir ilacın etkin olmadığı dönemin nedeni (ADR-014). */
enum class PauseReason {
    /** İlacın kendisi "Askıya Al" ile durduruldu. */
    SUSPENDED,
    ARCHIVED,
    /** Bütün tedavi grupları duraklatıldığı için durdu (ADR-015). */
    GROUP
}

/**
 * Bir ilacın askıda ya da arşivde olduğu dönem (ADR-014). [endMillis] null ise dönem sürüyor.
 * Bu dönemlere düşen dozlar hiçbir ekranda gösterilmez.
 */
data class MedicationPause(
    val id: String = UUID.randomUUID().toString(),
    val medicationId: String,
    val reason: PauseReason,
    val startMillis: Long,
    val endMillis: Long? = null,
    /** Kendiliğinden devam edeceği günün başı (ADR-015); yoksa null. */
    val plannedEndMillis: Long? = null,
    /** Devam ederken "kaldığı yerden" seçildiyse düzenin kaydığı tam gün sayısı; takvime göre ise 0. */
    val shiftDays: Int = 0,
    /** Kendiliğinden devam ederken "kaldığı yerden" mi sürsün (duraklatırken seçilir). */
    val shiftOnAutoResume: Boolean = false
) {
    /** [timeMillis] bu dönemin içinde mi: [startMillis] dahil, [endMillis] hariç. */
    fun covers(timeMillis: Long): Boolean = timeMillis >= startMillis && (endMillis == null || timeMillis < endMillis)
}
