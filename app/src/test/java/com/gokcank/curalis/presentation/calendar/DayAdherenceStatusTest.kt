package com.gokcank.curalis.presentation.calendar

import com.gokcank.curalis.domain.model.Reminder
import com.gokcank.curalis.domain.model.ReminderState
import org.junit.Assert.assertEquals
import org.junit.Test

class DayAdherenceStatusTest {

    private val hour = 60 * 60 * 1000L
    private val now = 1_800_000_000_000L
    private val threshold = 60

    private fun reminder(time: Long, state: ReminderState, takenAt: Long? = null, rescheduledTo: Long? = null) =
        Reminder(
            id = "$time-$state",
            medicationId = "m",
            timeInMillis = time,
            state = state,
            takenAtMillis = takenAt,
            rescheduledToMillis = rescheduledTo
        )

    @Test
    fun `no doses means no doses scheduled`() {
        assertEquals(DayAdherenceStatus.NO_DOSES, dayAdherenceStatus(emptyList(), now, threshold))
    }

    @Test
    fun `doses not due yet are not judged`() {
        val status = dayAdherenceStatus(
            listOf(reminder(now + hour, ReminderState.SCHEDULED), reminder(now + 2 * hour, ReminderState.SCHEDULED)),
            now,
            threshold
        )
        assertEquals(DayAdherenceStatus.NOT_DUE_YET, status)
    }

    @Test
    fun `today with the morning dose taken and the evening dose pending is all taken`() {
        val status = dayAdherenceStatus(
            listOf(
                reminder(now - 4 * hour, ReminderState.TAKEN, takenAt = now - 4 * hour),
                reminder(now + 6 * hour, ReminderState.SCHEDULED)
            ),
            now,
            threshold
        )
        assertEquals(DayAdherenceStatus.PERFECT, status)
    }

    @Test
    fun `a past-due dose still waiting for an answer makes the day partial`() {
        val status = dayAdherenceStatus(
            listOf(
                reminder(now - 4 * hour, ReminderState.TAKEN, takenAt = now - 4 * hour),
                reminder(now - hour, ReminderState.DELIVERED),
                reminder(now + 6 * hour, ReminderState.SCHEDULED)
            ),
            now,
            threshold
        )
        assertEquals(DayAdherenceStatus.PARTIAL, status)
    }

    @Test
    fun `a dose rescheduled to later is not due yet`() {
        val status = dayAdherenceStatus(
            listOf(reminder(now - hour, ReminderState.SCHEDULED, rescheduledTo = now + hour)),
            now,
            threshold
        )
        assertEquals(DayAdherenceStatus.NOT_DUE_YET, status)
    }

    @Test
    fun `a missed dose shows as missed even with later doses pending`() {
        val status = dayAdherenceStatus(
            listOf(
                reminder(now - 4 * hour, ReminderState.MISSED),
                reminder(now + 6 * hour, ReminderState.SCHEDULED)
            ),
            now,
            threshold
        )
        assertEquals(DayAdherenceStatus.MISSED, status)
    }

    @Test
    fun `a late dose keeps the day from being perfect`() {
        val status = dayAdherenceStatus(
            listOf(reminder(now - 4 * hour, ReminderState.TAKEN, takenAt = now - 2 * hour)),
            now,
            threshold
        )
        assertEquals(DayAdherenceStatus.PARTIAL, status)
    }
}
