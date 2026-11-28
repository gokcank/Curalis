package com.gokcank.curalis.domain.model

import java.util.UUID

/**
 * Bir kişinin ilaçlarından oluşan, birlikte duraklatılıp sürdürülen küme (ADR-015). Farklı
 * kişiler için değildir. Bir ilaç birden çok grupta olabilir.
 */
data class TreatmentGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    /** Grup duraklatıldıysa başlangıcı; çalışıyorsa null. */
    val pausedSince: Long? = null,
    /** Kendiliğinden devam edeceği günün başı; yoksa null. */
    val plannedResumeMillis: Long? = null,
    /** Kendiliğinden devam ederken "kaldığı yerden" mi sürsün (duraklatırken seçilir). */
    val shiftOnAutoResume: Boolean = false
) {
    val isPaused: Boolean get() = pausedSince != null
}

/** Bir ilacın bir gruptaki üyeliği. */
data class TreatmentGroupMember(val groupId: String, val medicationId: String)
