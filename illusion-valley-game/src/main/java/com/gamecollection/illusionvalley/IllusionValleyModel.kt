package com.gamecollection.illusionvalley

import kotlin.math.abs

class IllusionValleyModel {

    data class Node(
        val id: Int,
        val gridX: Int,
        val gridY: Int,
        val height: Int,
        val kind: NodeKind = NodeKind.NORMAL
    )

    enum class NodeKind {
        START,
        NORMAL,
        SWITCH,
        GOAL
    }

    data class Bridge(
        val a: Int,
        val b: Int,
        val rotationMask: Int,
        val illusionOnly: Boolean = false
    )

    data class Level(
        val title: String,
        val subtitle: String,
        val nodes: List<Node>,
        val bridges: List<Bridge>,
        val startNodeId: Int,
        val goalNodeId: Int,
        val maxRotation: Int = 4
    )

    private val levels = listOf(
        Level(
            title = "回廊初醒",
            subtitle = "转动楼梯，让远处的路在视线里相接。",
            nodes = listOf(
                Node(0, 0, 2, 0, NodeKind.START),
                Node(1, 1, 2, 0),
                Node(2, 2, 2, 1, NodeKind.SWITCH),
                Node(3, 3, 1, 1),
                Node(4, 4, 1, 2, NodeKind.GOAL)
            ),
            bridges = listOf(
                Bridge(0, 1, rotationMask = 0b1111),
                Bridge(1, 2, rotationMask = 0b1111),
                Bridge(2, 3, rotationMask = 0b0010, illusionOnly = true),
                Bridge(3, 4, rotationMask = 0b1111)
            ),
            startNodeId = 0,
            goalNodeId = 4
        ),
        Level(
            title = "折塔",
            subtitle = "高低并不总是真相，正面对齐时也能通行。",
            nodes = listOf(
                Node(0, -1, 2, 0, NodeKind.START),
                Node(1, 0, 2, 0),
                Node(2, 1, 1, 1, NodeKind.SWITCH),
                Node(3, 2, 2, 2),
                Node(4, 3, 2, 2),
                Node(5, 4, 1, 1, NodeKind.GOAL)
            ),
            bridges = listOf(
                Bridge(0, 1, rotationMask = 0b1111),
                Bridge(1, 2, rotationMask = 0b0100, illusionOnly = true),
                Bridge(2, 3, rotationMask = 0b1111),
                Bridge(3, 4, rotationMask = 0b1111),
                Bridge(4, 5, rotationMask = 0b0001, illusionOnly = true)
            ),
            startNodeId = 0,
            goalNodeId = 5
        ),
        Level(
            title = "静默花园",
            subtitle = "两段视错觉桥要分别对准，终点才会显现。",
            nodes = listOf(
                Node(0, -2, 2, 0, NodeKind.START),
                Node(1, -1, 2, 0),
                Node(2, 0, 2, 1, NodeKind.SWITCH),
                Node(3, 1, 1, 2),
                Node(4, 2, 1, 2, NodeKind.SWITCH),
                Node(5, 3, 2, 1),
                Node(6, 4, 2, 1, NodeKind.GOAL)
            ),
            bridges = listOf(
                Bridge(0, 1, rotationMask = 0b1111),
                Bridge(1, 2, rotationMask = 0b1111),
                Bridge(2, 3, rotationMask = 0b1000, illusionOnly = true),
                Bridge(3, 4, rotationMask = 0b1111),
                Bridge(4, 5, rotationMask = 0b0010, illusionOnly = true),
                Bridge(5, 6, rotationMask = 0b1111)
            ),
            startNodeId = 0,
            goalNodeId = 6
        )
    )

    var levelIndex: Int = 0
        private set

    var playerNodeId: Int = levels.first().startNodeId
        private set

    var rotation: Int = 0
        private set

    var moves: Int = 0
        private set

    var completed: Boolean = false
        private set

    val currentLevel: Level
        get() = levels[levelIndex]

    val levelCount: Int
        get() = levels.size

    fun reset() {
        levelIndex = 0
        resetCurrentLevel()
    }

    fun resetCurrentLevel() {
        playerNodeId = currentLevel.startNodeId
        rotation = 0
        moves = 0
        completed = false
    }

    fun rotateWorld() {
        if (completed) return
        rotation = (rotation + 1) % currentLevel.maxRotation
    }

    fun moveTo(nodeId: Int): MoveResult {
        if (completed) return MoveResult.IGNORED
        if (nodeId == playerNodeId) return MoveResult.IGNORED
        if (!canMove(playerNodeId, nodeId)) return MoveResult.BLOCKED

        playerNodeId = nodeId
        moves++
        if (nodeId == currentLevel.goalNodeId) {
            completed = true
            return MoveResult.COMPLETED
        }
        return MoveResult.MOVED
    }

    fun nextLevel(): Boolean {
        if (!completed) return false
        if (levelIndex >= levels.lastIndex) return false
        levelIndex++
        resetCurrentLevel()
        return true
    }

    fun canMove(from: Int, to: Int): Boolean {
        return currentLevel.bridges.any { bridge ->
            bridge.connects(from, to) && bridge.isOpen(rotation) && hasUsableHeight(from, to, bridge)
        }
    }

    fun openBridges(): List<Bridge> {
        return currentLevel.bridges.filter { it.isOpen(rotation) }
    }

    fun nodeById(id: Int): Node {
        return currentLevel.nodes.first { it.id == id }
    }

    fun isLastLevelComplete(): Boolean {
        return completed && levelIndex == levels.lastIndex
    }

    private fun hasUsableHeight(from: Int, to: Int, bridge: Bridge): Boolean {
        if (bridge.illusionOnly) return true
        return abs(nodeById(from).height - nodeById(to).height) <= 1
    }

    private fun Bridge.connects(from: Int, to: Int): Boolean {
        return (a == from && b == to) || (a == to && b == from)
    }

    private fun Bridge.isOpen(rotation: Int): Boolean {
        return rotationMask and (1 shl rotation) != 0
    }

    enum class MoveResult {
        MOVED,
        BLOCKED,
        COMPLETED,
        IGNORED
    }
}
