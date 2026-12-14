pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "GameCollection"

// 游戏模块
include(":app")
include(":game-framework")
include(":template-game")

// 具体游戏模块
include(":jump-game")
include(":game2048")
include(":flappy-bird")
include(":cat-game")
include(":fling-eggs-game")
include(":mine-game")
include(":illusion-valley-game")
include(":duo-illusion-game")
include(":sudoku-game")
include(":clockwork-city-game")
include(":link-match-game")
include(":garden-guard-game")
include(":egg-adventure-game")
include(":sand-odyssey-game")
include(":peak-climb-game")
include(":rolling-lane-game")
include(":farm-town-game")
include(":hidden-cats-game")
include(":match-three-game")
include(":runner-game")

// 支持Composite Build - 可以包含外部游戏项目
if (file("../external-games").exists()) {
    includeBuild("../external-games")
} 
