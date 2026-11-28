package com.gokcank.curalis.domain.repository

import com.gokcank.curalis.domain.model.Medication

/**
 * Bir ilacın hatırlatmalarını ve alarmlarını kapatan ya da yeniden kuran kapı (ADR-015).
 * Duraklatma mantığı Android'den bağımsız kalsın diye alarm ve bildirim işleri burada soyutlanır.
 */
interface MedicationScheduling {
    /** İlaç durdu: alarmları, bekleyen bildirimleri ve [now] sonrası planlanmış dozları kaldırır. */
    suspend fun disarm(medication: Medication, now: Long)

    /** İlaç yeniden başladı: ileriye dozları üretir ve alarmları kurar. */
    suspend fun arm(medication: Medication)
}
