package com.gokcank.curalis.domain.repository

import com.gokcank.curalis.domain.model.TreatmentGroup
import com.gokcank.curalis.domain.model.TreatmentGroupMember
import kotlinx.coroutines.flow.Flow

/** Tedavi grupları ve üyelikleri (ADR-015). Duraklatma mantığı bunun üstünde çalışır. */
interface TreatmentGroupRepository {
    fun getGroups(): Flow<List<TreatmentGroup>>
    fun getMembers(): Flow<List<TreatmentGroupMember>>
    suspend fun getGroup(id: String): TreatmentGroup?
    suspend fun insertGroup(group: TreatmentGroup)
    suspend fun updateGroup(group: TreatmentGroup)
    /** Grubu ve üyeliklerini siler; ilaçlara dokunmaz. */
    suspend fun deleteGroup(id: String)
    suspend fun addMembers(groupId: String, medicationIds: Collection<String>)
    suspend fun removeMember(groupId: String, medicationId: String)
}
