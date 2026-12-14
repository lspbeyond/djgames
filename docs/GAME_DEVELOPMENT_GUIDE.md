# 游戏开发指南

本文档详细介绍如何在游戏集合框架中开发新的小游戏。

## 目录

1. [开发环境准备](#开发环境准备)
2. [创建新游戏模块](#创建新游戏模块)
3. [实现MVC架构](#实现mvc架构)
4. [游戏插件接口](#游戏插件接口)
5. [资源管理](#资源管理)
6. [测试和调试](#测试和调试)
7. [最佳实践](#最佳实践)

## 开发环境准备

### 必要工具
- Android Studio 2023.1.1+
- JDK 11+
- Android SDK API 24+
- Git

### 项目结构理解
```
game_android/
├── app/                    # 主应用
├── game-framework/         # 核心框架
├── template-game/          # 游戏模板
└── your-new-game/         # 你的新游戏
```

## 创建新游戏模块

### 步骤1: 复制模板

```bash
# 复制模板目录
cp -r template-game/ my-awesome-game/

# 重命名包结构
find my-awesome-game/ -name "*.kt" -exec sed -i 's/template/myawesomegame/g' {} +
```

### 步骤2: 修改构建配置

编辑 `my-awesome-game/build.gradle.kts`:

```kotlin
android {
    namespace = "com.gamecollection.myawesomegame"
    // ... 其他配置
}
```

### 步骤3: 注册模块

在根目录的 `settings.gradle.kts` 中添加：

```kotlin
include(":my-awesome-game")
```

### 步骤4: 注册游戏插件

在 `app/src/main/java/com/gamecollection/app/GameCollectionApplication.kt` 中：

```kotlin
private fun registerBuiltInGames() {
    val gameManager = GameManager.getInstance()
    
    // 注册你的游戏
    gameManager.registerGame(MyAwesomeGamePlugin())
}
```

## 实现MVC架构

### Model 层 - 游戏数据和逻辑

创建 `MyAwesomeGameModel.kt`:

```kotlin
class MyAwesomeGameModel {
    // 游戏状态
    private var isRunning = false
    private var score = 0
    private var level = 1
    
    // 游戏对象
    private val gameObjects = mutableListOf<GameObject>()
    
    fun initialize() {
        score = 0
        level = 1
        gameObjects.clear()
        // 初始化游戏对象
    }
    
    fun update(deltaTime: Long) {
        if (!isRunning) return
        
        // 更新游戏逻辑
        gameObjects.forEach { it.update(deltaTime) }
        
        // 检测碰撞
        checkCollisions()
        
        // 更新分数
        updateScore()
    }
    
    // 处理用户输入
    fun handleInput(inputType: InputType, data: Any) {
        when (inputType) {
            InputType.TOUCH -> handleTouch(data as TouchData)
            InputType.KEY -> handleKey(data as KeyData)
        }
    }
    
    // Getter方法
    fun getScore() = score
    fun getLevel() = level
    fun getGameObjects() = gameObjects.toList()
}
```

### View 层 - 游戏渲染

创建 `MyAwesomeGameView.kt`:

```kotlin
class MyAwesomeGameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback {
    
    private var gameModel: MyAwesomeGameModel? = null
    private var renderThread: RenderThread? = null
    
    fun setGameModel(model: MyAwesomeGameModel) {
        this.gameModel = model
    }
    
    private fun drawGame(canvas: Canvas) {
        // 清空画布
        canvas.drawColor(Color.BLACK)
        
        val model = gameModel ?: return
        
        // 绘制游戏对象
        model.getGameObjects().forEach { gameObject ->
            drawGameObject(canvas, gameObject)
        }
        
        // 绘制UI
        drawUI(canvas, model)
    }
    
    private fun drawGameObject(canvas: Canvas, obj: GameObject) {
        // 根据对象类型绘制
        when (obj.type) {
            ObjectType.PLAYER -> drawPlayer(canvas, obj)
            ObjectType.ENEMY -> drawEnemy(canvas, obj)
            ObjectType.ITEM -> drawItem(canvas, obj)
        }
    }
    
    override fun onTouchEvent(event: MotionEvent): Boolean {
        // 将触摸事件传递给Controller
        gameInteractionListener?.onTouch(event.x, event.y)
        return true
    }
}
```

### Controller 层 - 协调器

创建 `MyAwesomeGameFragment.kt`:

```kotlin
class MyAwesomeGameFragment : BaseGameFragment() {
    
    private lateinit var gameModel: MyAwesomeGameModel
    private lateinit var gameView: MyAwesomeGameView
    
    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val binding = FragmentMyAwesomeGameBinding.inflate(inflater, container, false)
        
        gameModel = MyAwesomeGameModel()
        gameView = binding.gameView
        gameView.setGameModel(gameModel)
        
        return binding.root
    }
    
    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        super.setupGameView(view, savedInstanceState)
        
        // 设置事件监听
        gameView.setOnGameInteractionListener(object : GameInteractionListener {
            override fun onTouch(x: Float, y: Float) {
                gameModel.handleInput(InputType.TOUCH, TouchData(x, y))
            }
        })
    }
    
    override fun initializeGame() {
        gameModel.initialize()
    }
    
    override fun pauseGame() {
        super.pauseGame()
        gameModel.pause()
    }
    
    override fun resumeGame() {
        super.resumeGame()
        gameModel.resume()
    }
}
```

## 游戏插件接口

### 实现GamePlugin

创建 `MyAwesomeGamePlugin.kt`:

```kotlin
@GameInfo(
    name = "我的超棒游戏",
    description = "这是一个令人惊叹的小游戏",
    version = "1.0.0",
    author = "你的名字",
    category = "动作",
    iconRes = R.drawable.ic_my_awesome_game,
    supportMultiplayer = false
)
class MyAwesomeGamePlugin : GamePlugin {
    
    override fun getGameId(): String = "my_awesome_game"
    
    override fun createGameFragment(context: Context): Fragment {
        return MyAwesomeGameFragment()
    }
    
    override fun initialize(context: Context) {
        // 初始化音效、资源等
        SoundManager.initialize(context)
        ResourceManager.loadAssets(context)
    }
    
    override fun cleanup() {
        // 清理资源
        SoundManager.release()
        ResourceManager.cleanup()
    }
    
    override fun isSupported(context: Context): Boolean {
        // 检查设备兼容性
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
    }
    
    override fun getGameConfig(): GameConfig {
        return GameConfig(
            keepScreenOn = true,
            orientation = ScreenOrientation.LANDSCAPE,
            targetFps = 60
        )
    }
}
```

### 游戏配置详解

```kotlin
GameConfig(
    keepScreenOn = true,              // 保持屏幕常亮
    hideStatusBar = false,            // 隐藏状态栏
    hideNavigationBar = false,        // 隐藏导航栏
    immersiveMode = false,            // 沉浸式模式
    orientation = ScreenOrientation.PORTRAIT,  // 屏幕方向
    allowBackgroundExecution = false, // 允许后台运行
    soundEnabled = true,              // 启用音效
    vibrationEnabled = true,          // 启用震动
    targetFps = 60,                   // 目标帧率
    debugMode = false                 // 调试模式
)
```

## 资源管理

### 图片资源

```
my-awesome-game/src/main/res/
├── drawable/
│   ├── ic_game_icon.xml
│   ├── bg_game.png
│   └── sprite_player.png
├── drawable-hdpi/
├── drawable-xhdpi/
└── drawable-xxhdpi/
```

### 音效资源

```
my-awesome-game/src/main/res/
└── raw/
    ├── sound_jump.ogg
    ├── sound_collect.ogg
    └── music_background.ogg
```

### 字符串资源

```xml
<!-- my-awesome-game/src/main/res/values/strings.xml -->
<resources>
    <string name="game_name">我的超棒游戏</string>
    <string name="game_description">游戏描述</string>
    <string name="btn_start">开始游戏</string>
    <string name="btn_pause">暂停</string>
</resources>
```

## 测试和调试

### 单元测试

创建 `test/MyAwesomeGameModelTest.kt`:

```kotlin
class MyAwesomeGameModelTest {
    
    private lateinit var gameModel: MyAwesomeGameModel
    
    @Before
    fun setup() {
        gameModel = MyAwesomeGameModel()
    }
    
    @Test
    fun testInitialize() {
        gameModel.initialize()
        assertEquals(0, gameModel.getScore())
        assertEquals(1, gameModel.getLevel())
    }
    
    @Test
    fun testScoreUpdate() {
        gameModel.initialize()
        gameModel.addScore(100)
        assertEquals(100, gameModel.getScore())
    }
}
```

### 集成测试

创建 `androidTest/MyAwesomeGameFragmentTest.kt`:

```kotlin
@RunWith(AndroidJUnit4::class)
class MyAwesomeGameFragmentTest {
    
    @get:Rule
    val fragmentRule = FragmentScenario.launchInContainer(
        MyAwesomeGameFragment::class.java
    )
    
    @Test
    fun testGameInitialization() {
        fragmentRule.onFragment { fragment ->
            // 测试游戏初始化
            assertTrue(fragment.isGameInitialized())
        }
    }
}
```

### 调试技巧

1. **开启调试模式**:
   ```kotlin
   override fun getGameConfig(): GameConfig {
       return GameConfig(debugMode = BuildConfig.DEBUG)
   }
   ```

2. **添加调试信息**:
   ```kotlin
   private fun drawDebugInfo(canvas: Canvas) {
       if (gameConfig.debugMode) {
           paint.color = Color.GREEN
           canvas.drawText("FPS: ${currentFPS}", 10f, 30f, paint)
           canvas.drawText("Objects: ${gameObjects.size}", 10f, 60f, paint)
       }
   }
   ```

3. **性能监控**:
   ```kotlin
   class PerformanceMonitor {
       private var frameCount = 0
       private var lastTime = System.currentTimeMillis()
       
       fun onFrameRendered() {
           frameCount++
           val currentTime = System.currentTimeMillis()
           if (currentTime - lastTime >= 1000) {
               Log.d("Performance", "FPS: $frameCount")
               frameCount = 0
               lastTime = currentTime
           }
       }
   }
   ```

## 最佳实践

### 1. 代码组织

```
my-awesome-game/src/main/java/com/gamecollection/myawesomegame/
├── MyAwesomeGamePlugin.kt          # 插件入口
├── ui/
│   ├── MyAwesomeGameFragment.kt    # Controller
│   └── MyAwesomeGameView.kt        # View
├── model/
│   ├── MyAwesomeGameModel.kt       # Model
│   ├── GameObject.kt               # 游戏对象
│   └── GameLogic.kt               # 游戏逻辑
├── utils/
│   ├── SoundManager.kt            # 音效管理
│   ├── ResourceManager.kt         # 资源管理
│   └── InputHandler.kt            # 输入处理
└── data/
    ├── GameSettings.kt            # 游戏设置
    └── ScoreManager.kt            # 分数管理
```

### 2. 性能优化

- **对象池模式**:
  ```kotlin
  class ObjectPool<T>(private val createFunc: () -> T) {
      private val pool = mutableListOf<T>()
      
      fun acquire(): T {
          return if (pool.isNotEmpty()) {
              pool.removeAt(pool.size - 1)
          } else {
              createFunc()
          }
      }
      
      fun release(obj: T) {
          pool.add(obj)
      }
  }
  ```

- **避免在渲染循环中创建对象**:
  ```kotlin
  class GameRenderer {
      private val tempPoint = PointF() // 重用对象
      
      fun drawObject(canvas: Canvas, obj: GameObject) {
          tempPoint.set(obj.x, obj.y) // 而不是创建新的Point
          // ... 绘制逻辑
      }
  }
  ```

### 3. 错误处理

```kotlin
class GameErrorHandler {
    companion object {
        fun handleError(error: Throwable, context: String) {
            Log.e("GameError", "Error in $context", error)
            
            when (error) {
                is OutOfMemoryError -> {
                    // 清理资源
                    ResourceManager.clearCache()
                }
                is SecurityException -> {
                    // 权限问题
                    showPermissionDialog()
                }
                else -> {
                    // 通用错误处理
                    showErrorDialog(error.message)
                }
            }
        }
    }
}
```

### 4. 配置管理

```kotlin
class GameSettings(private val context: Context) {
    private val prefs = context.getSharedPreferences("game_settings", Context.MODE_PRIVATE)
    
    var soundEnabled: Boolean
        get() = prefs.getBoolean("sound_enabled", true)
        set(value) = prefs.edit().putBoolean("sound_enabled", value).apply()
    
    var vibrationEnabled: Boolean
        get() = prefs.getBoolean("vibration_enabled", true)
        set(value) = prefs.edit().putBoolean("vibration_enabled", value).apply()
        
    var highScore: Int
        get() = prefs.getInt("high_score", 0)
        set(value) = prefs.edit().putInt("high_score", value).apply()
}
```

### 5. 国际化支持

```xml
<!-- values/strings.xml -->
<resources>
    <string name="game_over">Game Over</string>
    <string name="score">Score: %1$d</string>
</resources>

<!-- values-zh/strings.xml -->
<resources>
    <string name="game_over">游戏结束</string>
    <string name="score">分数: %1$d</string>
</resources>
```

## 发布检查清单

- [ ] 游戏插件正确实现所有接口方法
- [ ] 添加了@GameInfo注解和正确的元数据
- [ ] 实现了完整的MVC架构
- [ ] 添加了适当的错误处理
- [ ] 测试了在不同设备上的表现
- [ ] 优化了性能和内存使用
- [ ] 添加了必要的资源文件
- [ ] 编写了测试用例
- [ ] 更新了文档

恭喜！你已经完成了游戏开发。现在可以将你的游戏集成到主应用中，或者作为独立的游戏插件发布。 