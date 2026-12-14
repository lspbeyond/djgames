package com.gamecollection.mine

import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

class MineGamePlugin : GamePlugin {
    
    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "mine_sweeper",
            name = "扫雷",
            description = "经典的扫雷游戏，找到所有地雷并标记它们！支持三种难度：初级9×9、中级16×16、高级30×16",
            version = "1.0.0",
            author = "GameCollection",
            iconResId = R.drawable.ic_mine_game,
            categories = listOf("益智", "经典"),
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.SHORT,
            packageName = "com.gamecollection.mine",
            fragmentClassName = "MineGameFragment"
        )
    }
    
    override fun createGameFragment(): BaseGameFragment = MineGameFragment()
}
