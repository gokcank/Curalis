package com.gokcank.curalis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Bir ilacın askıda ya da arşivde olduğu dönem (ADR-014). İlaç satırına yabancı anahtarla
 * bağlanmaz: ilaç kaydı "üzerine yaz" ile güncellendiği için silmeli bağ dönemleri de silerdi.
 * İlaç silinince dönemleri depo tarafında elle silinir.
 */
@Entity(tableName = "medication_pauses", indices = [Index(value = ["medicationId"])])
data class MedicationPauseEntity(
    @PrimaryKey
    val id: String,
    val medicationId: String,
    val reason: String,
    val startMillis: Long,
    val endMillis: Long?,
    val plannedEndMillis: Long? = null,
    val shiftDays: Int = 0,
    val shiftOnAutoResume: Boolean = false
)
