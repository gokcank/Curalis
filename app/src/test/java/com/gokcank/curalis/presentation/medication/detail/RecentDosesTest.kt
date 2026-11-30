package com.gokcank.curalis.presentation.medication.detail

import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentDosesTest {

    private val hour = 60 * 60 * 1000L
    private val now = 1_800_000_000_000L

    private fun reminder(id: String, time: Long, state: ReminderState, medicationId: String = "m", rescheduledTo: Long? = null) =
        Reminder(id = id, medicationId = medicationId, timeInMillis = time, state = state, rescheduledToMillis = rescheduledTo)

    @Test
    fun `only this medication's past doses, newest first`() {
        val doses = recentDoses(
            listOf(
                reminder("old", now - 5 * hour, ReminderState.TAKEN),
                reminder("other", now - hour, ReminderState.TAKEN, medicationId = "x"),
                reminder("new", now - hour, ReminderState.MISSED),
                reminder("future", now + hour, ReminderState.SCHEDULED)
            ),
            medicationId = "m",
            nowMillis = now
        )
        assertEquals(listOf("new", "old"), doses.map { it.id })
    }

    @Test
    fun `snoozed originals and cancelled doses are left out`() {
        val doses = recentDoses(
            listOf(
                reminder("snoozed", now - 2 * hour, ReminderState.SNOOZED),
                reminder("follow-up", now - hour, ReminderState.TAKEN),
                reminder("cancelled", now - 3 * hour, ReminderState.CANCELLED)
            ),
            medicationId = "m",
            nowMillis = now
        )
        assertEquals(listOf("follow-up"), doses.map { it.id })
    }

    @Test
    fun `a dose moved to a later time is not past yet`() {
        val doses = recentDoses(
            listOf(reminder("moved", now - hour, ReminderState.SCHEDULED, rescheduledTo = now + hour)),
            medicationId = "m",
            nowMillis = now
        )
        assertEquals(emptyList<String>(), doses.map { it.id })
    }

    @Test
    fun `the list is capped`() {
        val many = (1..10).map { reminder("d$it", now - it * hour, ReminderState.TAKEN) }
        assertEquals(RECENT_DOSE_LIMIT, recentDoses(many, "m", now).size)
    }
}
