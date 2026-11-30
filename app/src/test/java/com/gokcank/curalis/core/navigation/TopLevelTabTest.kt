package com.gokcank.curalis.core.navigation

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TopLevelTabTest {

    @Test
    fun `the app opens on Today`() {
        assertEquals(TopLevelTab.TODAY, TopLevelTab.START)
        assertEquals(Screen.DailyTimeline.route, TopLevelTab.START.route)
    }

    @Test
    fun `each tab root maps to its tab`() {
        assertEquals(TopLevelTab.TODAY, TopLevelTab.forRoute(Screen.DailyTimeline.route))
        assertEquals(TopLevelTab.MEDICATIONS, TopLevelTab.forRoute(Screen.MedicationList.route))
        assertEquals(TopLevelTab.HISTORY, TopLevelTab.forRoute(Screen.Calendar.route))
        assertEquals(TopLevelTab.HEALTH, TopLevelTab.forRoute(Screen.HealthHub.route))
    }

    @Test
    fun `sub screens have no tab, so the bottom bar hides`() {
        listOf(
            Screen.Settings.route,
            Screen.AddEditMedication.route,
            Screen.MedicationDetail.route,
            Screen.VitalList.route,
            Screen.Backup.route,
            null
        ).forEach { assertNull(it, TopLevelTab.forRoute(it)) }
    }

    @Test
    fun `the timeline notification opens the Today tab and backup stays a sub screen`() {
        val timeline = Intent().putExtra(OpenDestination.EXTRA, OpenDestination.TIMELINE)
        assertEquals(TopLevelTab.TODAY, TopLevelTab.forRoute(OpenDestination.routeFor(timeline)))
        val backup = Intent().putExtra(OpenDestination.EXTRA, OpenDestination.BACKUP)
        assertNull(TopLevelTab.forRoute(OpenDestination.routeFor(backup)))
    }
}
