package com.gamecollection.clockworkcity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockworkCityModelTest {

    @Test
    fun shelfRequiresOilBeforeLampCanBeFound() {
        val model = ClockworkCityModel()

        model.interact(ClockworkCityModel.Hotspot.WORKSHOP_DOOR)
        model.interact(ClockworkCityModel.Hotspot.DARK_SHELF)

        assertFalse(ClockworkCityModel.Item.LAMP in model.inventory)

        model.interact(ClockworkCityModel.Hotspot.OIL_CAN)
        model.interact(ClockworkCityModel.Hotspot.DARK_SHELF)

        assertTrue(ClockworkCityModel.Item.LAMP in model.inventory)
    }

    @Test
    fun liftRequiresGearAndOil() {
        val model = ClockworkCityModel()

        model.interact(ClockworkCityModel.Hotspot.WORKSHOP_DOOR)
        model.interact(ClockworkCityModel.Hotspot.LIFT_ENGINE)

        assertFalse(model.liftRepaired)

        model.interact(ClockworkCityModel.Hotspot.GEAR_PILE)
        model.interact(ClockworkCityModel.Hotspot.OIL_CAN)
        model.interact(ClockworkCityModel.Hotspot.LIFT_ENGINE)

        assertTrue(model.liftRepaired)
    }

    @Test
    fun fullPuzzleRouteCompletesClockworkCity() {
        val model = ClockworkCityModel()

        model.interact(ClockworkCityModel.Hotspot.CRANK_BOX)
        model.interact(ClockworkCityModel.Hotspot.WORKSHOP_DOOR)
        model.interact(ClockworkCityModel.Hotspot.GEAR_PILE)
        model.interact(ClockworkCityModel.Hotspot.OIL_CAN)
        model.interact(ClockworkCityModel.Hotspot.DARK_SHELF)
        model.interact(ClockworkCityModel.Hotspot.LIFT_ENGINE)
        model.interact(ClockworkCityModel.Hotspot.TOWER_LIFT)
        model.interact(ClockworkCityModel.Hotspot.LAMP_SOCKET)
        model.pressPanelButton(2)
        model.pressPanelButton(4)
        model.pressPanelButton(1)

        assertTrue(model.completed)
        assertEquals(ClockworkCityModel.Room.TOWER, model.room)
    }

    @Test
    fun wrongPanelInputResetsSequence() {
        val model = ClockworkCityModel()

        model.interact(ClockworkCityModel.Hotspot.CRANK_BOX)
        model.interact(ClockworkCityModel.Hotspot.WORKSHOP_DOOR)
        model.interact(ClockworkCityModel.Hotspot.GEAR_PILE)
        model.interact(ClockworkCityModel.Hotspot.OIL_CAN)
        model.interact(ClockworkCityModel.Hotspot.DARK_SHELF)
        model.interact(ClockworkCityModel.Hotspot.LIFT_ENGINE)
        model.interact(ClockworkCityModel.Hotspot.TOWER_LIFT)
        model.interact(ClockworkCityModel.Hotspot.LAMP_SOCKET)

        model.pressPanelButton(2)
        model.pressPanelButton(3)

        assertEquals(emptyList<Int>(), model.state().panelProgress)
        assertFalse(model.completed)
    }
}
