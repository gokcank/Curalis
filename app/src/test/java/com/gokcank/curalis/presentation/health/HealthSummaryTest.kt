package com.gokcank.curalis.presentation.health

import com.gokcank.curalis.domain.model.Appointment
import com.gokcank.curalis.domain.model.Vital
import com.gokcank.curalis.domain.model.VitalType
import com.gokcank.curalis.presentation.vital.valueText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HealthSummaryTest {

    private val now = 1_800_000_000_000L
    private val hour = 60 * 60 * 1000L

    @Test
    fun `next appointment is the earliest upcoming one not yet visited`() {
        val list = listOf(
            Appointment(id = "past", title = "a", timeInMillis = now - hour),
            Appointment(id = "visited", title = "b", timeInMillis = now + hour, isVisited = true),
            Appointment(id = "later", title = "c", timeInMillis = now + 5 * hour),
            Appointment(id = "soon", title = "d", timeInMillis = now + 2 * hour)
        )
        assertEquals("soon", nextAppointment(list, now)?.id)
        assertNull(nextAppointment(list.take(2), now))
    }

    @Test
    fun `latest vital is the most recent entry of any type`() {
        val list = listOf(
            Vital(id = "old", type = VitalType.WEIGHT, value1 = 70.0, unit = "kg", timeInMillis = now - hour),
            Vital(id = "new", type = VitalType.BLOOD_PRESSURE, value1 = 120.0, value2 = 80.0, unit = "mmHg", timeInMillis = now)
        )
        assertEquals("new", latestVital(list)?.id)
        assertNull(latestVital(emptyList()))
    }

    @Test
    fun `vital value text shows both numbers for two-value measurements`() {
        assertEquals("120/80 mmHg", Vital(type = VitalType.BLOOD_PRESSURE, value1 = 120.0, value2 = 80.0, unit = "mmHg").valueText())
        assertEquals("72.5 kg", Vital(type = VitalType.WEIGHT, value1 = 72.5, unit = "kg").valueText())
    }
}
