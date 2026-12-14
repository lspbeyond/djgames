package com.gamecollection.farmtown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FarmTownModelTest {
    @Test
    fun cropNeedsTwoWateredNightsToMature() {
        val model = FarmTownModel()
        assertEquals(FarmTownModel.Result.TILLED, model.till())
        assertEquals(FarmTownModel.Result.PLANTED, model.plant())
        assertEquals(FarmTownModel.Result.WATERED, model.water())
        model.sleep()
        assertEquals(FarmTownModel.PlotState.SEEDED, model.currentPlot().state)
        model.water()
        model.sleep()
        assertEquals(FarmTownModel.PlotState.READY, model.currentPlot().state)
    }

    @Test
    fun harvestAddsGoldAndClearsPlot() {
        val model = FarmTownModel()
        growCurrentPlot(model)
        val beforeGold = model.gold
        assertEquals(FarmTownModel.Result.HARVESTED, model.harvest())
        assertEquals(beforeGold + 28, model.gold)
        assertEquals(FarmTownModel.PlotState.GRASS, model.currentPlot().state)
        assertEquals(1, model.harvests)
    }

    @Test
    fun actionsConsumeEnergyAndSleepRestoresIt() {
        val model = FarmTownModel()
        repeat(10) { model.till() }
        assertEquals(0, model.energy)
        assertEquals(FarmTownModel.Result.NO_ENERGY, model.water())
        model.sleep()
        assertEquals(10, model.energy)
    }

    @Test
    fun farmGoalCompletesAfterEnoughSales() {
        val model = FarmTownModel()
        repeat(4) {
            growCurrentPlot(model)
            val result = model.harvest()
            if (!model.completed) {
                assertEquals(FarmTownModel.Result.HARVESTED, result)
            }
        }
        assertTrue(model.completed)
        assertTrue(model.gold >= model.targetGold)
    }

    @Test
    fun seedPurchaseUsesGold() {
        val model = FarmTownModel()
        assertEquals(FarmTownModel.Result.BOUGHT, model.buySeed())
        assertEquals(20, model.gold)
        assertEquals(4, model.seeds)
        assertFalse(model.completed)
    }

    private fun growCurrentPlot(model: FarmTownModel) {
        if (model.currentPlot().state == FarmTownModel.PlotState.GRASS) {
            model.till()
        }
        if (model.currentPlot().state == FarmTownModel.PlotState.TILLED) {
            model.plant()
        }
        model.water()
        model.sleep()
        model.water()
        model.sleep()
    }
}
