# 保留游戏插件接口
-keep interface com.gamecollection.framework.** { *; }
-keep class * implements com.gamecollection.framework.game.GamePlugin { *; }

# 保留游戏反射相关类
-keepclassmembers class * {
    @com.gamecollection.framework.annotation.GameInfo <fields>;
} 