package com.gokcank.curalis.core.notification

import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnansweredDoseActionsTest {

    private val minute = 60_000L
    private val now = 1_800_000_000_000L

    private fun dose(
        id: String,
        time: Long,
        state: ReminderState = ReminderState.DELIVERED,
        rescheduledTo: Long? = null
    ) = Reminder(id = id, medicationId = "m1", timeInMillis = time, state = state, rescheduledToMillis = rescheduledTo)

    private fun actions(vararg reminders: Reminder, attempts: Int = 3, interval: Int = 10) =
        unansweredDoseActions(reminders.toList(), now, attempts, interval).associateBy { it.reminder.id }

    @Test
    fun `a dose past its reminder window is marked missed`() {
        val result = actions(
            dose("days-ago", now - 3 * 24 * 60 * minute),
            dose("just-over", now - 30 * minute),
            dose("never-rang", now - 2 * 60 * minute, ReminderState.SCHEDULED)
        )
        assertEquals(3, result.size)
        assertTrue(result.values.all { it is UnansweredDoseAction.MarkMissed })
    }

    @Test
    fun `a dose still inside its window gets the next check where it left off`() {
        val result = actions(dose("a", now - 25 * minute), dose("b", now - 4 * minute))
        assertEquals(UnansweredDoseAction.Rearm(dose("a", now - 25 * minute), 3, now + 5 * minute), result["a"])
        assertEquals(UnansweredDoseAction.Rearm(dose("b", now - 4 * minute), 1, now + 6 * minute), result["b"])
    }

    @Test
    fun `the window follows the reminder settings`() {
        // 1 bildirim, 5 dakika: dozdan 5 dakika sonra kaçırıldı.
        val short = actions(dose("a", now - 6 * minute), attempts = 1, interval = 5)
        assertTrue(short["a"] is UnansweredDoseAction.MarkMissed)
        // 5 bildirim, 30 dakika: 2 saat sonra hâlâ beklenir (5. kontrol 150. dakikada).
        val long = actions(dose("a", now - 120 * minute), attempts = 5, interval = 30)
        assertEquals(UnansweredDoseAction.Rearm(dose("a", now - 120 * minute), 5, now + 30 * minute), long["a"])
    }

    @Test
    fun `answered, future and future-rescheduled doses are left alone`() {
        val result = actions(
            dose("taken", now - 60 * minute, ReminderState.TAKEN),
            dose("skipped", now - 60 * minute, ReminderState.SKIPPED),
            dose("missed", now - 60 * minute, ReminderState.MISSED),
            dose("snoozed", now - 60 * minute, ReminderState.SNOOZED),
            dose("future", now + 60 * minute, ReminderState.SCHEDULED),
            dose("moved-later", now - 60 * minute, ReminderState.SCHEDULED, rescheduledTo = now + 60 * minute)
        )
        assertTrue(result.isEmpty())
    }

    @Test
    fun `a rescheduled dose is judged from its new time`() {
        val result = actions(dose("moved", now - 5 * 60 * minute, rescheduledTo = now - 15 * minute))
        assertEquals(
            UnansweredDoseAction.Rearm(dose("moved", now - 5 * 60 * minute, rescheduledTo = now - 15 * minute), 2, now + 5 * minute),
            result["moved"]
        )
    }

    @Test
    fun `excluded doses are skipped`() {
        val result = unansweredDoseActions(
            listOf(dose("paused", now - 60 * minute), dose("normal", now - 60 * minute)),
            now, 3, 10
        ) { it.id == "paused" }
        assertEquals(listOf("normal"), result.map { it.reminder.id })
    }
}
