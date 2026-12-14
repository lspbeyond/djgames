package com.gamecollection.duoillusion

class DuoIllusionModel {

    enum class Actor {
        GUIDE,
        SPARK
    }

    enum class NodeKind {
        START_GUIDE,
        START_SPARK,
        NORMAL,
        SWITCH_GUIDE,
        SWITCH_SPARK,
        GOAL_GUIDE,
        GOAL_SPARK
    }

    enum class Requirement {
        NONE,
        GUIDE_SWITCH,
        SPARK_SWITCH,
        BOTH_SWITCHES
    }

    enum class MoveResult {
        MOVED,
        BLOCKED,
        COMPLETED,
        IGNORED
    }

    data class Node(
        val id: Int,
        val gridX: Int,
        val gridY: Int,
        val height: Int,
        val kind: NodeKind = NodeKind.NORMAL
    )

    data class Bridge(
        val a: Int,
        val b: Int,
        val rotationMask: Int = 0b1111,
        val requirement: Requirement = Requirement.NONE
    )

    data class Level(
        val title: String,
        val subtitle: String,
        val nodes: List<Node>,
        val bridges: List<Bridge>,
        val guideStart: Int,
        val sparkStart: Int,
        val guideGoal: Int,
        val sparkGoal: Int
    )

    private val levels = listOf(
        Level(
            title = "双影门廊",
            subtitle = "一个角色压住机关，另一个角色才能通过。",
            nodes = listOf(
                Node(0, -2, 2, 0, NodeKind.START_GUIDE),
                Node(1, -1, 2, 0),
                Node(2, 0, 2, 0, NodeKind.SWITCH_GUIDE),
                Node(3, 1, 2, 1),
                Node(4, 2, 2, 1, NodeKind.GOAL_SPARK),
                Node(5, -2, 0, 0, NodeKind.START_SPARK),
                Node(6, -1, 0, 0),
                Node(7, 0, 0, 1),
                Node(8, 1, 0, 1, NodeKind.GOAL_GUIDE)
            ),
            bridges = listOf(
                Bridge(0, 1),
                Bridge(1, 2),
                Bridge(2, 3),
                Bridge(3, 8),
                Bridge(5, 6),
                Bridge(6, 7, requirement = Requirement.GUIDE_SWITCH),
                Bridge(7, 4, requirement = Requirement.GUIDE_SWITCH)
            ),
            guideStart = 0,
            sparkStart = 5,
            guideGoal = 8,
            sparkGoal = 4
        ),
        Level(
            title = "镜中阶梯",
            subtitle = "视角和机关都要对齐，错位的桥才会出现。",
            nodes = listOf(
                Node(0, -2, 3, 0, NodeKind.START_GUIDE),
                Node(1, -1, 3, 0),
                Node(2, 0, 3, 1, NodeKind.SWITCH_GUIDE),
                Node(3, 1, 2, 2, NodeKind.GOAL_GUIDE),
                Node(4, -2, 1, 0, NodeKind.START_SPARK),
                Node(5, -1, 1, 0),
                Node(6, 0, 1, 1, NodeKind.SWITCH_SPARK),
                Node(7, 1, 1, 2),
                Node(8, 2, 1, 2, NodeKind.GOAL_SPARK)
            ),
            bridges = listOf(
                Bridge(0, 1),
                Bridge(1, 2),
                Bridge(2, 3, rotationMask = 0b0010),
                Bridge(4, 5),
                Bridge(5, 6),
                Bridge(6, 7, rotationMask = 0b0010, requirement = Requirement.GUIDE_SWITCH),
                Bridge(7, 8, requirement = Requirement.GUIDE_SWITCH)
            ),
            guideStart = 0,
            sparkStart = 4,
            guideGoal = 3,
            sparkGoal = 8
        ),
        Level(
            title = "回声花庭",
            subtitle = "两枚机关同时亮起，最后的花桥才会稳定。",
            nodes = listOf(
                Node(0, -3, 3, 0, NodeKind.START_GUIDE),
                Node(1, -2, 3, 0),
                Node(2, -1, 3, 1, NodeKind.SWITCH_GUIDE),
                Node(3, 0, 3, 1, NodeKind.GOAL_GUIDE),
                Node(4, -3, 1, 0, NodeKind.START_SPARK),
                Node(5, -2, 1, 0),
                Node(6, -1, 1, 1, NodeKind.SWITCH_SPARK),
                Node(7, 0, 1, 1),
                Node(8, 1, 2, 2),
                Node(9, 2, 2, 2, NodeKind.GOAL_SPARK)
            ),
            bridges = listOf(
                Bridge(0, 1),
                Bridge(1, 2),
                Bridge(2, 3),
                Bridge(4, 5),
                Bridge(5, 6),
                Bridge(6, 7),
                Bridge(7, 8, rotationMask = 0b0100, requirement = Requirement.GUIDE_SWITCH),
                Bridge(8, 9, requirement = Requirement.GUIDE_SWITCH)
            ),
            guideStart = 0,
            sparkStart = 4,
            guideGoal = 3,
            sparkGoal = 9
        )
    )

    var levelIndex = 0
        private set
    var selectedActor = Actor.GUIDE
        private set
    var rotation = 0
        private set
    var moves = 0
        private set
    var completed = false
        private set

    private val actorNodes = mutableMapOf<Actor, Int>()

    val currentLevel: Level
        get() = levels[levelIndex]
    val levelCount: Int
        get() = levels.size

    init {
        reset()
    }

    fun reset() {
        levelIndex = 0
        resetCurrentLevel()
    }

    fun resetCurrentLevel() {
        actorNodes[Actor.GUIDE] = currentLevel.guideStart
        actorNodes[Actor.SPARK] = currentLevel.sparkStart
        selectedActor = Actor.GUIDE
        rotation = 0
        moves = 0
        completed = false
    }

    fun selectActor(actor: Actor) {
        selectedActor = actor
    }

    fun actorNode(actor: Actor): Int = actorNodes.getValue(actor)

    fun rotateWorld() {
        if (!completed) {
            rotation = (rotation + 1) % 4
        }
    }

    fun moveSelectedTo(nodeId: Int): MoveResult {
        return moveTo(selectedActor, nodeId)
    }

    fun moveTo(actor: Actor, nodeId: Int): MoveResult {
        if (completed || nodeId == actorNode(actor)) return MoveResult.IGNORED
        if (actorNodes.values.any { it == nodeId }) return MoveResult.BLOCKED
        if (!canMove(actorNode(actor), nodeId)) return MoveResult.BLOCKED

        actorNodes[actor] = nodeId
        moves++
        if (isLevelSolved()) {
            completed = true
            return MoveResult.COMPLETED
        }
        return MoveResult.MOVED
    }

    fun canMove(from: Int, to: Int): Boolean {
        return currentLevel.bridges.any { bridge ->
            bridge.connects(from, to) && bridge.isOpen(rotation) && requirementMet(bridge.requirement)
        }
    }

    fun openBridges(): List<Bridge> {
        return currentLevel.bridges.filter { it.isOpen(rotation) && requirementMet(it.requirement) }
    }

    fun nextLevel(): Boolean {
        if (!completed || levelIndex >= levels.lastIndex) return false
        levelIndex++
        resetCurrentLevel()
        return true
    }

    fun nodeById(id: Int): Node {
        return currentLevel.nodes.first { it.id == id }
    }

    fun isLastLevelComplete(): Boolean {
        return completed && levelIndex == levels.lastIndex
    }

    private fun isLevelSolved(): Boolean {
        return actorNode(Actor.GUIDE) == currentLevel.guideGoal &&
            actorNode(Actor.SPARK) == currentLevel.sparkGoal
    }

    private fun requirementMet(requirement: Requirement): Boolean {
        val guideOnSwitch = nodeById(actorNode(Actor.GUIDE)).kind == NodeKind.SWITCH_GUIDE
        val sparkOnSwitch = nodeById(actorNode(Actor.SPARK)).kind == NodeKind.SWITCH_SPARK
        return when (requirement) {
            Requirement.NONE -> true
            Requirement.GUIDE_SWITCH -> guideOnSwitch
            Requirement.SPARK_SWITCH -> sparkOnSwitch
            Requirement.BOTH_SWITCHES -> guideOnSwitch && sparkOnSwitch
        }
    }

    private fun Bridge.connects(from: Int, to: Int): Boolean {
        return (a == from && b == to) || (a == to && b == from)
    }

    private fun Bridge.isOpen(rotation: Int): Boolean {
        return rotationMask and (1 shl rotation) != 0
    }
}
