package com.gamecollection.sudoku

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(
    name = "数独",
    description = "经典九宫格逻辑推理游戏",
    author = "游戏集合",
    version = "1.0.0",
    categories = ["益智", "经典"],
    minSdkVersion = 24,
    targetSdkVersion = 34
)
class SudokuPlugin : GamePlugin {

    override fun getGameMetadata(): GameMetadata {
        return GameMetadata(
            id = "sudoku",
            name = "数独",
            description = "经典 9×9 数独。选择格子填入数字，每行、每列、每个 3×3 宫都需要包含 1-9。",
            author = "游戏集合",
            version = "1.0.0",
            categories = listOf("益智", "经典"),
            iconResId = R.drawable.ic_sudoku_game,
            minPlayers = 1,
            maxPlayers = 1,
            difficulty = GameMetadata.Difficulty.MEDIUM,
            estimatedPlayTime = GameMetadata.PlayTime.MEDIUM,
            packageName = "com.gamecollection.sudoku",
            fragmentClassName = "com.gamecollection.sudoku.SudokuFragment"
        )
    }

    override fun createGameFragment(): SudokuFragment {
        return SudokuFragment()
    }
}
