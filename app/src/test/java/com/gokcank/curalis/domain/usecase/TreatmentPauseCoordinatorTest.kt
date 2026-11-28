package com.gokcank.curalis.domain.usecase

import com.gokcank.curalis.domain.model.FrequencyType
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.MedicationPause
import com.gokcank.curalis.domain.model.PauseReason
import com.gokcank.curalis.domain.model.TreatmentGroup
import com.gokcank.curalis.domain.model.TreatmentGroupMember
import com.gokcank.curalis.domain.repository.MedicationPauseRepository
import com.gokcank.curalis.domain.repository.MedicationRepository
import com.gokcank.curalis.domain.repository.MedicationScheduling
import com.gokcank.curalis.domain.repository.TreatmentGroupRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

private class MemoryMedications(vararg initial: Medication) : MedicationRepository {
    val state = MutableStateFlow(initial.associateBy { it.id })
    override fun getAllMedications(): Flow<List<Medication>> = state.map { it.values.toList() }
    override fun getMedicationById(id: String): Flow<Medication?> = state.map { it[id] }
    override fun searchMedications(query: String): Flow<List<Medication>> = state.map { emptyList() }
    override suspend fun insertMedication(medication: Medication) { state.value = state.value + (medication.id to medication) }
    override suspend fun updateMedication(medication: Medication) { state.value = state.value + (medication.id to medication) }
    override suspend fun deleteMedication(medication: Medication) { state.value = state.value - medication.id }
    fun get(id: String) = state.value.getValue(id)
}

private class MemoryPauses : MedicationPauseRepository {
    val state = MutableStateFlow(listOf<MedicationPause>())
    override fun getAllPauses(): Flow<List<MedicationPause>> = state
    override suspend fun openPause(medicationId: String, reason: PauseReason, atMillis: Long, plannedEndMillis: Long?, shiftOnAutoResume: Boolean) {
        val open = state.value.find { it.medicationId == medicationId && it.reason == reason && it.endMillis == null }
        state.value = if (open != null) {
            state.value - open + open.copy(plannedEndMillis = plannedEndMillis, shiftOnAutoResume = shiftOnAutoResume)
        } else {
            state.value + MedicationPause(medicationId = medicationId, reason = reason, startMillis = atMillis,
                plannedEndMillis = plannedEndMillis, shiftOnAutoResume = shiftOnAutoResume)
        }
    }
    override suspend fun closePause(medicationId: String, reason: PauseReason, atMillis: Long) {
        state.value = state.value.map {
            if (it.medicationId == medicationId && it.reason == reason && it.endMillis == null) it.copy(endMillis = atMillis) else it
        }
    }
    override suspend fun setShiftDays(pauseId: String, days: Int) {
        state.value = state.value.map { if (it.id == pauseId) it.copy(shiftDays = days) else it }
    }
    fun open(medicationId: String) = state.value.filter { it.medicationId == medicationId && it.endMillis == null }.map { it.reason }.toSet()
}

private class MemoryGroups : TreatmentGroupRepository {
    val groups = MutableStateFlow(listOf<TreatmentGroup>())
    val members = MutableStateFlow(listOf<TreatmentGroupMember>())
    override fun getGroups(): Flow<List<TreatmentGroup>> = groups
    override fun getMembers(): Flow<List<TreatmentGroupMember>> = members
    override suspend fun getGroup(id: String) = groups.value.find { it.id == id }
    override suspend fun insertGroup(group: TreatmentGroup) { groups.value = groups.value + group }
    override suspend fun updateGroup(group: TreatmentGroup) { groups.value = groups.value.map { if (it.id == group.id) group else it } }
    override suspend fun deleteGroup(id: String) {
        groups.value = groups.value.filterNot { it.id == id }
        members.value = members.value.filterNot { it.groupId == id }
    }
    override suspend fun addMembers(groupId: String, medicationIds: Collection<String>) {
        members.value = (members.value + medicationIds.map { TreatmentGroupMember(groupId, it) }).distinct()
    }
    override suspend fun removeMember(groupId: String, medicationId: String) {
        members.value = members.value - TreatmentGroupMember(groupId, medicationId)
    }
}

private class RecordingScheduling : MedicationScheduling {
    val events = mutableListOf<String>()
    override suspend fun disarm(medication: Medication, now: Long) { events += "off:${medication.id}" }
    override suspend fun arm(medication: Medication) { events += "on:${medication.id}" }
}

class TreatmentPauseCoordinatorTest {

    private fun at(day: Int, hour: Int = 12): Long =
        LocalDateTime.of(2026, 12, day, hour, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private val daily = Medication(id = "daily", name = "Günlük", frequencyType = FrequencyType.DAILY, startDate = at(1))
    private val other = Medication(id = "other", name = "Öteki", frequencyType = FrequencyType.DAILY, startDate = at(1))
    private val interval = Medication(id = "interval", name = "İki günde bir", frequencyType = FrequencyType.INTERVAL, intervalDays = 2, startDate = at(1))
    private val meds = MemoryMedications(daily, other, interval)
    private val pauses = MemoryPauses()
    private val groups = MemoryGroups()
    private val scheduling = RecordingScheduling()
    private val coordinator = TreatmentPauseCoordinator(meds, pauses, groups, scheduling)
    private val byCalendar = TreatmentPauseCoordinator.ShiftChoice { false }

    @Test
    fun `pausing a group stops its medications and resuming starts them again`() = runBlocking {
        val g = coordinator.createGroup("Kış kürü", listOf("daily"), at(1))
        coordinator.pauseGroup(g, at(2))
        assertTrue(meds.get("daily").isSuspended)
        assertFalse("not paused on its own", meds.get("daily").manuallySuspended)
        assertEquals(setOf(PauseReason.GROUP), pauses.open("daily"))
        assertFalse("not in the group", meds.get("other").isSuspended)

        coordinator.resumeGroup(g, at(4), byCalendar)
        assertFalse(meds.get("daily").isSuspended)
        assertTrue(pauses.open("daily").isEmpty())
        assertEquals(listOf("off:daily", "on:daily"), scheduling.events)
    }

    @Test
    fun `a medication in two groups runs while one of them runs`() = runBlocking {
        val a = coordinator.createGroup("A", listOf("daily"), at(1))
        val b = coordinator.createGroup("B", listOf("daily"), at(1))
        coordinator.pauseGroup(a, at(2))
        assertFalse(meds.get("daily").isSuspended)
        coordinator.pauseGroup(b, at(3))
        assertTrue(meds.get("daily").isSuspended)
        coordinator.resumeGroup(a, at(4), byCalendar)
        assertFalse(meds.get("daily").isSuspended)
        assertEquals(listOf("off:daily", "on:daily"), scheduling.events)
    }

    @Test
    fun `an own pause holds while the groups run, and a group pause holds after the own one ends`() = runBlocking {
        val g = coordinator.createGroup("A", listOf("daily"), at(1))
        coordinator.pauseMedications(listOf("daily"), at(2))
        coordinator.pauseGroup(g, at(3))
        coordinator.resumeGroup(g, at(4), byCalendar)
        assertTrue("own pause still holds", meds.get("daily").isSuspended)
        assertEquals(setOf(PauseReason.SUSPENDED), pauses.open("daily"))

        coordinator.pauseGroup(g, at(5))
        coordinator.resumeMedications(listOf("daily"), at(6), byCalendar)
        assertTrue("group still paused", meds.get("daily").isSuspended)
        assertEquals(setOf(PauseReason.GROUP), pauses.open("daily"))
        assertEquals(listOf("off:daily"), scheduling.events)
    }

    @Test
    fun `several medications are paused and resumed together`() = runBlocking {
        coordinator.pauseMedications(listOf("daily", "other"), at(2))
        assertTrue(meds.get("daily").isSuspended && meds.get("other").isSuspended)
        assertTrue(meds.get("daily").manuallySuspended)
        coordinator.resumeMedications(listOf("daily", "other"), at(3), byCalendar)
        assertFalse(meds.get("daily").isSuspended || meds.get("other").isSuspended)
        assertEquals(setOf("off:daily", "off:other", "on:daily", "on:other"), scheduling.events.toSet())
    }

    @Test
    fun `adding to and removing from a paused group follows the rule`() = runBlocking {
        val g = coordinator.createGroup("A", emptyList(), at(1))
        coordinator.pauseGroup(g, at(2))
        coordinator.addToGroup(g, listOf("other"), at(3))
        assertTrue(meds.get("other").isSuspended)
        coordinator.removeFromGroup(g, "other", at(4), byCalendar)
        assertFalse(meds.get("other").isSuspended)
    }

    @Test
    fun `deleting a paused group keeps its medications paused on their own`() = runBlocking {
        val a = coordinator.createGroup("A", listOf("daily", "other"), at(1))
        coordinator.createGroup("B", listOf("other"), at(1))
        coordinator.pauseGroup(a, at(2))
        assertFalse("other runs through B", meds.get("other").isSuspended)

        coordinator.deleteGroup(a, at(3))
        assertTrue(meds.get("daily").isSuspended)
        assertTrue(meds.get("daily").manuallySuspended)
        assertEquals(setOf(PauseReason.SUSPENDED), pauses.open("daily"))
        assertFalse(meds.get("other").isSuspended)
        assertEquals(1, groups.groups.value.size)
    }

    @Test
    fun `automatic resume of a group and of a medication on their dates`() = runBlocking {
        val g = coordinator.createGroup("A", listOf("daily"), at(1))
        coordinator.pauseGroup(g, at(2), plannedResumeMillis = at(5, 0))
        coordinator.pauseMedications(listOf("other"), at(2), plannedResumeMillis = at(4, 0))
        assertEquals(at(4, 0), coordinator.nextPlannedResume())

        assertEquals(emptyList<String>(), coordinator.resumeDue(at(3)))
        assertEquals(listOf("Öteki"), coordinator.resumeDue(at(4, 0)))
        assertEquals(at(5, 0), coordinator.nextPlannedResume())
        // Kaçırılmış dönüş sonradan yakalanır.
        assertEquals(listOf("Günlük"), coordinator.resumeDue(at(6)))
        assertFalse(meds.get("daily").isSuspended)
        assertNull(coordinator.nextPlannedResume())
    }

    @Test
    fun `continuing where it stopped records the whole days of the stop, by the calendar records none`() = runBlocking {
        coordinator.pauseMedications(listOf("interval", "daily"), at(2))
        coordinator.resumeMedications(listOf("interval", "daily"), at(5), TreatmentPauseCoordinator.ShiftChoice { true })
        val closed = pauses.state.value.associateBy { it.medicationId }
        assertEquals(3, closed.getValue("interval").shiftDays)
        assertEquals("a daily medication without a duration is never shifted", 0, closed.getValue("daily").shiftDays)

        coordinator.pauseMedications(listOf("interval"), at(6))
        coordinator.resumeMedications(listOf("interval"), at(8), byCalendar)
        assertEquals(listOf(3, 0), pauses.state.value.filter { it.medicationId == "interval" }.sortedBy { it.startMillis }.map { it.shiftDays })
    }

    @Test
    fun `an own pause and a group pause in a row count as one stop for the shift`() = runBlocking {
        val g = coordinator.createGroup("A", listOf("interval"), at(1))
        coordinator.pauseMedications(listOf("interval"), at(2))
        coordinator.pauseGroup(g, at(3))
        coordinator.resumeMedications(listOf("interval"), at(4), byCalendar) // grup hâlâ duruyor
        coordinator.resumeGroup(g, at(6), TreatmentPauseCoordinator.ShiftChoice { true })
        assertEquals(4, pauses.state.value.sumOf { it.shiftDays })
        val shifted = pauses.state.value.single { it.shiftDays > 0 }
        assertEquals(PauseReason.GROUP, shifted.reason)
    }

    @Test
    fun `archived medications are not touched by groups`() = runBlocking {
        meds.updateMedication(other.copy(isArchived = true))
        val g = coordinator.createGroup("A", listOf("other"), at(1))
        coordinator.pauseGroup(g, at(2))
        assertFalse(meds.get("other").isSuspended)
        assertTrue(scheduling.events.isEmpty())
    }
}
