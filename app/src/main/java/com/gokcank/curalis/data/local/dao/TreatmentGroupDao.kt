package com.gokcank.curalis.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.gokcank.curalis.data.local.entity.TreatmentGroupEntity
import com.gokcank.curalis.data.local.entity.TreatmentGroupMemberEntity
import kotlinx.coroutines.flow.Flow

/** Tedavi grupları ve üyelikleri (ADR-015). */
@Dao
interface TreatmentGroupDao {

    @Query("SELECT * FROM treatment_groups ORDER BY createdAt ASC")
    fun getAllGroups(): Flow<List<TreatmentGroupEntity>>

    @Query("SELECT * FROM treatment_groups WHERE id = :id")
    suspend fun getGroup(id: String): TreatmentGroupEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertGroup(group: TreatmentGroupEntity)

    @Update
    suspend fun updateGroup(group: TreatmentGroupEntity)

    @Query("DELETE FROM treatment_groups WHERE id = :id")
    suspend fun deleteGroup(id: String)

    @Query("SELECT * FROM treatment_group_members")
    fun getAllMembers(): Flow<List<TreatmentGroupMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMembers(members: List<TreatmentGroupMemberEntity>)

    @Query("DELETE FROM treatment_group_members WHERE groupId = :groupId AND medicationId = :medicationId")
    suspend fun deleteMember(groupId: String, medicationId: String)

    @Query("DELETE FROM treatment_group_members WHERE groupId = :groupId")
    suspend fun deleteMembersOfGroup(groupId: String)

    @Query("DELETE FROM treatment_group_members WHERE medicationId = :medicationId")
    suspend fun deleteMembershipsOf(medicationId: String)
}
