package com.gamecollection.peakclimb

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(name = "壶中登峰", description = "原创物理攀爬小游戏，蓄力抓取锚点向上攀登", author = "游戏集合", version = "1.0.0", categories = ["动作", "挑战"], minSdkVersion = 24, targetSdkVersion = 34)
class PeakClimbPlugin : GamePlugin {
    override fun getGameMetadata(): GameMetadata = GameMetadata(
        id = "peak_climb",
        name = "壶中登峰",
        description = "原创物理攀爬小游戏。蓄力挥杆，抓住更高的锚点，失误会滑落。",
        author = "游戏集合",
        version = "1.0.0",
        categories = listOf("动作", "挑战"),
        iconResId = R.drawable.ic_peak_climb,
        minPlayers = 1,
        maxPlayers = 1,
        difficulty = GameMetadata.Difficulty.HARD,
        estimatedPlayTime = GameMetadata.PlayTime.SHORT,
        packageName = "com.gamecollection.peakclimb",
        fragmentClassName = "com.gamecollection.peakclimb.PeakClimbFragment"
    )
    override fun createGameFragment(): PeakClimbFragment = PeakClimbFragment()
}
