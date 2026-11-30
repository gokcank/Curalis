package com.gokcank.curalis.presentation.medication

import com.gokcank.curalis.domain.model.Medication
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MedicationStatusTest {

    private val base = Medication(name = "Test")

    @Test
    fun `low stock needs the refill warning and a stock at or below the threshold`() {
        assertTrue(base.copy(isRefillReminderEnabled = true, currentStock = 3, refillThreshold = 3).isLowStock)
        assertFalse(base.copy(isRefillReminderEnabled = true, currentStock = 4, refillThreshold = 3).isLowStock)
        assertFalse(base.copy(isRefillReminderEnabled = false, currentStock = 0, refillThreshold = 3).isLowStock)
        // Eşik girilmediyse 5 kabul edilir (listenin eski davranışı).
        assertTrue(base.copy(isRefillReminderEnabled = true, currentStock = 5).isLowStock)
        assertFalse(base.copy(isRefillReminderEnabled = true, currentStock = null).isLowStock)
    }

    @Test
    fun `a plain running medication has no status`() {
        assertFalse(base.hasStatus())
        assertTrue(base.copy(isSuspended = true).hasStatus())
    }
}
