package com.gamecollection.rollinglane

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RollingLaneModelTest {
    @Test
    fun switchLaneStopsAtTrackEdge() {
        val model = RollingLaneModel()
        assertEquals(RollingLaneModel.Result.MOVED, model.move(RollingLaneModel.Action.LEFT))
        assertEquals(RollingLaneModel.Result.MOVED, model.move(RollingLaneModel.Action.LEFT))
        assertEquals(RollingLaneModel.Result.BLOCKED, model.move(RollingLaneModel.Action.LEFT))
        assertEquals(0, model.lane)
    }

    @Test
    fun obstacleCrashesBall() {
        val model = RollingLaneModel()
        model.move(RollingLaneModel.Action.RIGHT)
        model.move(RollingLaneModel.Action.ROLL)
        assertEquals(RollingLaneModel.Result.CRASHED, model.move(RollingLaneModel.Action.ROLL))
        assertTrue(model.failed)
    }

    @Test
    fun gapRequiresJumpPreparation() {
        val model = RollingLaneModel()
        model.move(RollingLaneModel.Action.ROLL)
        model.move(RollingLaneModel.Action.ROLL)
        assertEquals(RollingLaneModel.Result.FELL, model.move(RollingLaneModel.Action.ROLL))
        assertTrue(model.failed)

        val jumper = RollingLaneModel()
        jumper.move(RollingLaneModel.Action.ROLL)
        jumper.move(RollingLaneModel.Action.ROLL)
        jumper.move(RollingLaneModel.Action.JUMP)
        assertEquals(RollingLaneModel.Result.MOVED, jumper.move(RollingLaneModel.Action.ROLL))
        assertFalse(jumper.failed)
    }

    @Test
    fun scriptedRouteCanReachGoal() {
        val model = RollingLaneModel()
        model.move(RollingLaneModel.Action.LEFT)
        assertEquals(RollingLaneModel.Result.COLLECTED, model.move(RollingLaneModel.Action.ROLL))
        model.move(RollingLaneModel.Action.ROLL)
        model.move(RollingLaneModel.Action.ROLL)
        model.move(RollingLaneModel.Action.RIGHT)
        model.move(RollingLaneModel.Action.RIGHT)
        model.move(RollingLaneModel.Action.RIGHT)
        assertEquals(RollingLaneModel.Result.COLLECTED, model.move(RollingLaneModel.Action.ROLL))
        model.move(RollingLaneModel.Action.ROLL)
        model.move(RollingLaneModel.Action.LEFT)
        model.move(RollingLaneModel.Action.LEFT)
        assertEquals(RollingLaneModel.Result.COLLECTED, model.move(RollingLaneModel.Action.ROLL))
        assertEquals(RollingLaneModel.Result.MOVED, model.move(RollingLaneModel.Action.ROLL))
        model.move(RollingLaneModel.Action.RIGHT)
        assertEquals(RollingLaneModel.Result.COLLECTED, model.move(RollingLaneModel.Action.ROLL))
        assertEquals(RollingLaneModel.Result.MOVED, model.move(RollingLaneModel.Action.ROLL))
        model.move(RollingLaneModel.Action.RIGHT)
        assertEquals(RollingLaneModel.Result.COLLECTED, model.move(RollingLaneModel.Action.ROLL))
        model.move(RollingLaneModel.Action.LEFT)
        model.move(RollingLaneModel.Action.LEFT)
        assertEquals(RollingLaneModel.Result.COMPLETED, model.move(RollingLaneModel.Action.ROLL))
        assertTrue(model.completed)
        assertEquals(5, model.gems)
    }
}
