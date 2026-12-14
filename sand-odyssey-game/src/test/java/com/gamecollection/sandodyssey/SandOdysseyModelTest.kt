package com.gamecollection.sandodyssey

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SandOdysseyModelTest {
    @Test
    fun cleanRunCollectsCoinsAndCompletes() {
        val model = SandOdysseyModel()

        repeat(40) {
            model.tick()
        }

        assertTrue(model.completed)
        assertTrue(model.coins >= 2)
        assertFalse(model.failed)
    }

    @Test
    fun unsafeLandingFails() {
        val model = SandOdysseyModel()

        model.jump()
        model.holdFlip(true)
        repeat(8) { model.tick() }
        model.holdFlip(false)
        repeat(20) { if (!model.failed) model.tick() }

        assertTrue(model.failed)
    }

    @Test
    fun restartClearsProgress() {
        val model = SandOdysseyModel()
        repeat(5) { model.tick() }
        model.jump()

        model.reset()

        assertFalse(model.completed)
        assertFalse(model.failed)
        assertTrue(model.distance == 0f)
        assertTrue(model.coins == 0)
    }
}
