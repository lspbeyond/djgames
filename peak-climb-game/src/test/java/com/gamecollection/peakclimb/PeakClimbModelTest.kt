package com.gamecollection.peakclimb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PeakClimbModelTest {
    @Test
    fun underChargedHookSlipsDown() {
        val model = PeakClimbModel()
        model.charge()
        assertEquals(PeakClimbModel.Result.FAILED, model.hook(2))
        assertTrue(model.failed)
    }

    @Test
    fun chargedRouteReachesSummit() {
        val model = PeakClimbModel()
        while (!model.completed) {
            repeat(3) { model.charge() }
            model.launch()
        }
        assertTrue(model.completed)
        assertFalse(model.failed)
        assertEquals(model.anchors.last().height, model.height)
    }

    @Test
    fun resetClearsClimb() {
        val model = PeakClimbModel()
        repeat(3) { model.charge() }
        model.launch()
        model.reset()
        assertEquals(0, model.height)
        assertEquals(0, model.score)
    }
}
