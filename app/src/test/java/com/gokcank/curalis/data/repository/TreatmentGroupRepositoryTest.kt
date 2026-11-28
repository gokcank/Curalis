package com.gokcank.curalis.data.repository

import androidx.room.Room
import com.gokcank.curalis.data.local.CuralisDatabase
import com.gokcank.curalis.domain.model.Medication
import com.gokcank.curalis.domain.model.TreatmentGroup
import com.gokcank.curalis.domain.model.TreatmentGroupMember
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class TreatmentGroupRepositoryTest {

    private val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), CuralisDatabase::class.java)
        .allowMainThreadQueries()
        .build()
    private val groups = TreatmentGroupRepositoryImpl(db.treatmentGroupDao)
    private val medications = MedicationRepositoryImpl(db.medicationDao)

    @After
    fun tearDown() = db.close()

    @Test
    fun `groups, memberships and a medication in two groups`() = runBlocking {
        groups.insertGroup(TreatmentGroup(id = "a", name = "A", createdAt = 1))
        groups.insertGroup(TreatmentGroup(id = "b", name = "B", createdAt = 2))
        groups.addMembers("a", listOf("m1", "m2"))
        groups.addMembers("b", listOf("m1"))
        groups.addMembers("b", listOf("m1")) // ikinci kez eklemek bir şey değiştirmez

        assertEquals(listOf("A", "B"), groups.getGroups().first().map { it.name })
        assertEquals(
            setOf(TreatmentGroupMember("a", "m1"), TreatmentGroupMember("a", "m2"), TreatmentGroupMember("b", "m1")),
            groups.getMembers().first().toSet()
        )

        groups.updateGroup(groups.getGroup("a")!!.copy(pausedSince = 10, plannedResumeMillis = 20, shiftOnAutoResume = true))
        val paused = groups.getGroup("a")!!
        assertTrue(paused.isPaused)
        assertEquals(Triple(10L, 20L, true), Triple(paused.pausedSince, paused.plannedResumeMillis, paused.shiftOnAutoResume))

        groups.removeMember("a", "m2")
        groups.deleteGroup("b")
        assertEquals(listOf(TreatmentGroupMember("a", "m1")), groups.getMembers().first())
        assertEquals(listOf("a"), groups.getGroups().first().map { it.id })
    }

    @Test
    fun `deleting a medication removes its memberships, not the group`() = runBlocking {
        val medication = Medication(id = "m1", name = "Parol")
        medications.insertMedication(medication)
        groups.insertGroup(TreatmentGroup(id = "a", name = "A"))
        groups.addMembers("a", listOf("m1"))

        medications.deleteMedication(medication)

        assertTrue(groups.getMembers().first().isEmpty())
        assertEquals(listOf("a"), groups.getGroups().first().map { it.id })
    }

    @Test
    fun `the own-pause flag is stored with the medication`() = runBlocking {
        medications.insertMedication(Medication(id = "m1", name = "Parol", isSuspended = true, manuallySuspended = true))
        assertTrue(medications.getMedicationById("m1").first()!!.manuallySuspended)
    }
}
