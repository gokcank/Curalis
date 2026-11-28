package com.gokcank.curalis.data.repository

import com.gokcank.curalis.data.local.dao.TreatmentGroupDao
import com.gokcank.curalis.data.local.entity.TreatmentGroupEntity
import com.gokcank.curalis.data.local.entity.TreatmentGroupMemberEntity
import com.gokcank.curalis.domain.model.TreatmentGroup
import com.gokcank.curalis.domain.model.TreatmentGroupMember
import com.gokcank.curalis.domain.repository.TreatmentGroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class TreatmentGroupRepositoryImpl @Inject constructor(
    private val dao: TreatmentGroupDao
) : TreatmentGroupRepository {

    override fun getGroups(): Flow<List<TreatmentGroup>> = dao.getAllGroups().map { rows -> rows.map { it.toDomain() } }

    override fun getMembers(): Flow<List<TreatmentGroupMember>> =
        dao.getAllMembers().map { rows -> rows.map { TreatmentGroupMember(it.groupId, it.medicationId) } }

    override suspend fun getGroup(id: String): TreatmentGroup? = dao.getGroup(id)?.toDomain()

    override suspend fun insertGroup(group: TreatmentGroup) = dao.insertGroup(group.toEntity())

    override suspend fun updateGroup(group: TreatmentGroup) = dao.updateGroup(group.toEntity())

    override suspend fun deleteGroup(id: String) {
        dao.deleteMembersOfGroup(id)
        dao.deleteGroup(id)
    }

    override suspend fun addMembers(groupId: String, medicationIds: Collection<String>) =
        dao.insertMembers(medicationIds.map { TreatmentGroupMemberEntity(groupId, it) })

    override suspend fun removeMember(groupId: String, medicationId: String) = dao.deleteMember(groupId, medicationId)
}

fun TreatmentGroupEntity.toDomain() =
    TreatmentGroup(id, name, createdAt, pausedSince, plannedResumeMillis, shiftOnAutoResume)

fun TreatmentGroup.toEntity() =
    TreatmentGroupEntity(id, name, createdAt, pausedSince, plannedResumeMillis, shiftOnAutoResume)
