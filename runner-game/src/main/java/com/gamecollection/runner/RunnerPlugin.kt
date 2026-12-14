package com.gamecollection.runner

import com.gamecollection.framework.annotation.GameInfo
import com.gamecollection.framework.game.GamePlugin
import com.gamecollection.framework.model.GameMetadata

@GameInfo(name = "天天酷跑", description = "三轨跑酷，换道、跳跃、收集金币并躲避障碍", author = "游戏集合", version = "1.0.0", categories = ["动作", "跑酷"], minSdkVersion = 24, targetSdkVersion = 34)
class RunnerPlugin : GamePlugin {
    override fun getGameMetadata() = GameMetadata(id = "runner", name = "天天酷跑", description = "三轨跑酷，换道、跳跃、收集金币并躲避障碍", version = "1.0.0", author = "游戏集合", iconResId = R.drawable.runner_character, categories = listOf("动作", "跑酷"), difficulty = GameMetadata.Difficulty.MEDIUM, packageName = "com.gamecollection.runner", fragmentClassName = "com.gamecollection.runner.RunnerFragment")
    override fun createGameFragment() = RunnerFragment()
}
