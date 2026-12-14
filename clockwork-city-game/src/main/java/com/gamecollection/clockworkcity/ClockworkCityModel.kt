package com.gamecollection.clockworkcity

class ClockworkCityModel {

    enum class Room {
        ALLEY,
        WORKSHOP,
        TOWER
    }

    enum class Item(val label: String) {
        CRANK("摇柄"),
        GEAR("齿轮"),
        OIL("机油"),
        LAMP("灯泡")
    }

    enum class Hotspot {
        CRANK_BOX,
        WORKSHOP_DOOR,
        GEAR_PILE,
        OIL_CAN,
        DARK_SHELF,
        LIFT_ENGINE,
        TOWER_LIFT,
        LAMP_SOCKET,
        CONTROL_PANEL,
        BACK
    }

    data class State(
        val room: Room,
        val inventory: Set<Item>,
        val liftRepaired: Boolean,
        val lampInstalled: Boolean,
        val panelProgress: List<Int>,
        val completed: Boolean,
        val moves: Int,
        val message: String
    )

    var room = Room.ALLEY
        private set
    val inventory = linkedSetOf<Item>()
    var liftRepaired = false
        private set
    var lampInstalled = false
        private set
    var completed = false
        private set
    var moves = 0
        private set

    private val panelProgress = mutableListOf<Int>()
    private var lastMessage = "在巷口找一找能用的零件"

    fun reset() {
        room = Room.ALLEY
        inventory.clear()
        liftRepaired = false
        lampInstalled = false
        completed = false
        moves = 0
        panelProgress.clear()
        lastMessage = "在巷口找一找能用的零件"
    }

    fun state(): State {
        return State(
            room = room,
            inventory = inventory.toSet(),
            liftRepaired = liftRepaired,
            lampInstalled = lampInstalled,
            panelProgress = panelProgress.toList(),
            completed = completed,
            moves = moves,
            message = lastMessage
        )
    }

    fun interact(hotspot: Hotspot): String {
        if (completed) return say("城市已经重新转动")
        moves++
        return when (hotspot) {
            Hotspot.CRANK_BOX -> pick(Item.CRANK, "拿到一只生锈摇柄")
            Hotspot.WORKSHOP_DOOR -> enterWorkshop()
            Hotspot.GEAR_PILE -> pick(Item.GEAR, "找到一枚缺口齿轮")
            Hotspot.OIL_CAN -> pick(Item.OIL, "机油壶还有一点油")
            Hotspot.DARK_SHELF -> searchShelf()
            Hotspot.LIFT_ENGINE -> repairLift()
            Hotspot.TOWER_LIFT -> rideLift()
            Hotspot.LAMP_SOCKET -> installLamp()
            Hotspot.CONTROL_PANEL -> pressPanel((panelProgress.size + 1).let { PANEL_SEQUENCE[it - 1] })
            Hotspot.BACK -> goBack()
        }
    }

    fun pressPanelButton(value: Int): String {
        if (room != Room.TOWER) return say("控制台在塔顶")
        if (!lampInstalled) return say("太暗了，看不清控制台")
        moves++
        return pressPanel(value)
    }

    private fun enterWorkshop(): String {
        room = Room.WORKSHOP
        return say("进入旧工坊，墙上挂满了机械零件")
    }

    private fun searchShelf(): String {
        if (Item.LAMP in inventory) return say("架子上已经空了")
        if (Item.OIL !in inventory) return say("架子卡住了，也许需要润滑")
        inventory.add(Item.LAMP)
        return say("润滑后拉开暗格，找到一枚灯泡")
    }

    private fun repairLift(): String {
        if (liftRepaired) return say("升降机已经修好了")
        if (Item.GEAR !in inventory || Item.OIL !in inventory) {
            return say("升降机缺少齿轮和润滑")
        }
        liftRepaired = true
        return say("齿轮归位，升降机重新咔哒作响")
    }

    private fun rideLift(): String {
        if (room == Room.ALLEY) return say("升降机在工坊深处")
        if (!liftRepaired) return say("升降机还不能动")
        room = Room.TOWER
        return say("升降机把你送到钟塔顶层")
    }

    private fun installLamp(): String {
        if (room != Room.TOWER) return say("灯座在钟塔顶层")
        if (lampInstalled) return say("灯泡已经亮着")
        if (Item.LAMP !in inventory || Item.CRANK !in inventory) {
            return say("灯座需要灯泡，也需要摇柄固定")
        }
        lampInstalled = true
        return say("灯泡亮起，控制台露出三枚按钮")
    }

    private fun pressPanel(value: Int): String {
        if (room != Room.TOWER) return say("控制台在塔顶")
        if (!lampInstalled) return say("太暗了，看不清控制台")
        val expected = PANEL_SEQUENCE[panelProgress.size]
        if (value != expected) {
            panelProgress.clear()
            return say("顺序不对，机关复位了")
        }
        panelProgress.add(value)
        if (panelProgress.size == PANEL_SEQUENCE.size) {
            completed = true
            return say("钟塔启动，机械城重新亮起")
        }
        return say("按钮 $value 咔哒一声，继续")
    }

    private fun goBack(): String {
        room = when (room) {
            Room.ALLEY -> Room.ALLEY
            Room.WORKSHOP -> Room.ALLEY
            Room.TOWER -> Room.WORKSHOP
        }
        return say("回到${roomName(room)}")
    }

    private fun pick(item: Item, message: String): String {
        if (item in inventory) return say("${item.label}已经在背包里")
        inventory.add(item)
        return say(message)
    }

    private fun say(message: String): String {
        lastMessage = message
        return message
    }

    private fun roomName(room: Room): String {
        return when (room) {
            Room.ALLEY -> "巷口"
            Room.WORKSHOP -> "旧工坊"
            Room.TOWER -> "钟塔"
        }
    }

    companion object {
        val PANEL_SEQUENCE = listOf(2, 4, 1)
    }
}
