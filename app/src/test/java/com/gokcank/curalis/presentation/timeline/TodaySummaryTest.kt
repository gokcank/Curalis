package com.gokcank.curalis.presentation.timeline

import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TodaySummaryTest {

    private val hour = 60 * 60 * 1000L
    private val base = 1_800_000_000_000L

    private fun item(
        id: String,
        time: Long,
        state: ReminderState,
        placebo: Boolean = false,
        rescheduledTo: Long? = null
    ) = TimelineItem(
        reminder = Reminder(
            id = id, medicationId = "m", timeInMillis = time, state = state,
            isPlacebo = placebo, rescheduledToMillis = rescheduledTo
        ),
        medication = null,
        slot = TimeSlot.MORNING
    )

    @Test
    fun `summary counts taken doses and leaves placebo doses out`() {
        val summary = daySummary(
            listOf(
                item("a", base, ReminderState.TAKEN),
                item("b", base + hour, ReminderState.MISSED),
                item("c", base + 2 * hour, ReminderState.SCHEDULED),
                item("p", base + 3 * hour, ReminderState.TAKEN, placebo = true)
            )
        )
        assertEquals(DaySummary(taken = 1, total = 3), summary)
    }

    @Test
    fun `a snoozed dose is counted once, through its follow-up dose`() {
        val summary = daySummary(
            listOf(
                item("original", base, ReminderState.SNOOZED),
                item("follow-up", base + hour / 6, ReminderState.TAKEN)
            )
        )
        assertEquals(DaySummary(taken = 1, total = 1), summary)
    }

    @Test
    fun `next dose is the earliest dose still waiting, by its rescheduled time`() {
        val items = listOf(
            item("taken", base, ReminderState.TAKEN),
            item("later", base + 3 * hour, ReminderState.SCHEDULED),
            item("moved", base + hour, ReminderState.SCHEDULED, rescheduledTo = base + 5 * hour),
            item("rang", base + 2 * hour, ReminderState.DELIVERED)
        )
        assertEquals("rang", nextDose(items)?.reminder?.id)
    }

    @Test
    fun `snoozed and answered doses are never next`() {
        val items = listOf(
            item("snoozed", base, ReminderState.SNOOZED),
            item("missed", base + hour, ReminderState.MISSED),
            item("skipped", base + 2 * hour, ReminderState.SKIPPED)
        )
        assertNull(nextDose(items))
    }

    @Test
    fun `pending, reschedulable and correctable states`() {
        assertTrue(ReminderState.SNOOZED.isPending)
        assertFalse(ReminderState.SNOOZED.canReschedule)
        assertTrue(ReminderState.DELIVERED.canReschedule)
        assertTrue(ReminderState.MISSED.isCorrectable)
        assertTrue(ReminderState.SKIPPED.isCorrectable)
        assertFalse(ReminderState.TAKEN.isPending)
        assertFalse(ReminderState.TAKEN.isCorrectable)
    }
}
