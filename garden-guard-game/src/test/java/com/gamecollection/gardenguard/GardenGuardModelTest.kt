package com.gamecollection.gardenguard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GardenGuardModelTest {

    @Test
    fun buildingTowerCostsCoinsAndOccupiesSlot() {
        val model = GardenGuardModel()

        assertEquals(GardenGuardModel.BuildResult.BUILT, model.buildOrUpgrade(1))

        assertEquals(50, model.coins)
        assertTrue(1 in model.towers.keys)
    }

    @Test
    fun cannotBuildDuringWave() {
        val model = GardenGuardModel()

        model.startWave()

        assertEquals(GardenGuardModel.BuildResult.WAVE_RUNNING, model.buildOrUpgrade(1))
    }

    @Test
    fun enemiesDamageCarrotWithoutTowers() {
        val model = GardenGuardModel()

        model.startWave()
        model.runUntilWaveEnds()

        assertTrue(model.lives < 10)
        assertFalse(model.completed)
    }

    @Test
    fun upgradedDefenseClearsAllWaves() {
        val model = GardenGuardModel()

        model.buildOrUpgrade(1)
        model.buildOrUpgrade(1)
        model.buildOrUpgrade(4)
        model.startWave()
        model.runUntilWaveEnds()

        model.buildOrUpgrade(5)
        model.buildOrUpgrade(5)
        model.startWave()
        model.runUntilWaveEnds()

        model.buildOrUpgrade(2)
        model.buildOrUpgrade(6)
        model.startWave()
        var result = GardenGuardModel.TickResult.RUNNING
        repeat(100) {
            if (!model.completed && !model.failed) {
                result = model.tick()
            }
        }

        assertEquals(GardenGuardModel.TickResult.COMPLETED, result)
        assertTrue(model.completed)
        assertFalse(model.failed)
    }
}
