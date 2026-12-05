package com.karrar.downloadmanager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Guards the shell against the reported defect where only one bottom-bar
 * destination was drawn: every primary route must stay in the destination
 * list with a distinct label, so the bar always has four real targets.
 */
class MainNavTargetsTest {

    @Test
    fun `all four primary destinations are present in order`() {
        assertEquals(
            listOf(Route.HOME, Route.DOWNLOADS, Route.LIBRARY, Route.SETTINGS),
            MAIN_NAV_TARGETS.map { it.route },
        )
    }

    @Test
    fun `labels are distinct so no item collapses into another`() {
        val labels = MAIN_NAV_TARGETS.map { it.label }
        assertEquals(labels.size, labels.distinct().size)
    }

    @Test
    fun `every destination has a usable label and icon`() {
        MAIN_NAV_TARGETS.forEach { target ->
            assertTrue("${target.route} needs a label", target.label != 0)
            assertTrue("${target.route} needs an icon", target.icon.name.isNotBlank())
        }
    }
}
