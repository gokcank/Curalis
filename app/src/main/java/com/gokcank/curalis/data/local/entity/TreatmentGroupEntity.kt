package com.gokcank.curalis.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Tedavi grubu (ADR-015). */
@Entity(tableName = "treatment_groups")
data class TreatmentGroupEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val createdAt: Long,
    val pausedSince: Long?,
    val plannedResumeMillis: Long?,
    val shiftOnAutoResume: Boolean
)

/**
 * İlacın bir gruptaki üyeliği. İlaç tablosuna yabancı anahtarla bağlanmaz (ilaç "üzerine yaz" ile
 * kaydedilir, bkz. ADR-014); ilaç silinince üyelikleri depo tarafında silinir.
 */
@Entity(
    tableName = "treatment_group_members",
    primaryKeys = ["groupId", "medicationId"],
    indices = [Index(value = ["medicationId"])]
)
data class TreatmentGroupMemberEntity(
    val groupId: String,
    val medicationId: String
)
