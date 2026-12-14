package com.gamecollection.mine

/**
 * 格子状态枚举
 */
enum class CellState {
    HIDDEN,      // 未翻开
    REVEALED,    // 已翻开
    FLAGGED      // 插旗
}

/**
 * 游戏状态枚举
 */
enum class GameState {
    PLAYING,     // 游戏中
    WON,         // 游戏胜利
    LOST         // 游戏失败
}

/**
 * 游戏难度枚举
 */
enum class Difficulty(val width: Int, val height: Int, val mines: Int, val displayName: String) {
    BEGINNER(9, 9, 10, "初级"),
    INTERMEDIATE(12, 12, 20, "中级"),
    EXPERT(12, 16, 40, "高级")
}

/**
 * 格子数据类
 */
data class Cell(
    var isMine: Boolean = false,      // 是否为地雷
    var state: CellState = CellState.HIDDEN,  // 格子状态
    var adjacentMines: Int = 0,       // 周围地雷数量
    var row: Int = 0,                 // 行位置
    var col: Int = 0,                 // 列位置
    var exploded: Boolean = false     // 是否为触发失败的那颗雷
)

/**
 * 扫雷游戏数据模型
 */
class MineGameModel {
    var width: Int = 0
        private set
    var height: Int = 0
        private set
    var totalMines: Int = 0
        private set
    var gameState: GameState = GameState.PLAYING
        private set
    var flagCount: Int = 0
        private set
    var revealedCount: Int = 0
        private set
    
    private lateinit var grid: Array<Array<Cell>>
    
    /**
     * 初始化游戏
     */
    fun initGame(difficulty: Difficulty) {
        this.width = difficulty.width
        this.height = difficulty.height
        this.totalMines = difficulty.mines
        this.gameState = GameState.PLAYING
        this.flagCount = 0
        this.revealedCount = 0
        
        // 初始化网格
        grid = Array(height) { row ->
            Array(width) { col ->
                Cell(row = row, col = col)
            }
        }
    }
    
    /**
     * 生成地雷
     */
    fun generateMines(excludeRow: Int, excludeCol: Int) {
        val minePositions = MineGenerator.generateMines(
            width, height, totalMines, excludeRow, excludeCol
        )
        
        // 清除所有地雷
        for (row in 0 until height) {
            for (col in 0 until width) {
                grid[row][col].isMine = false
            }
        }
        
        // 设置新的地雷位置
        for ((row, col) in minePositions) {
            grid[row][col].isMine = true
        }
        
        // 计算相邻地雷数量
        calculateAdjacentMines()
    }
    
    /**
     * 计算所有格子的相邻地雷数量
     */
    private fun calculateAdjacentMines() {
        for (row in 0 until height) {
            for (col in 0 until width) {
                if (!grid[row][col].isMine) {
                    grid[row][col].adjacentMines = getAdjacentMineCount(row, col)
                }
            }
        }
    }
    
    /**
     * 获取指定位置相邻的地雷数量
     */
    private fun getAdjacentMineCount(row: Int, col: Int): Int {
        var count = 0
        for (dr in -1..1) {
            for (dc in -1..1) {
                val newRow = row + dr
                val newCol = col + dc
                if (newRow in 0 until height && newCol in 0 until width) {
                    if (grid[newRow][newCol].isMine) {
                        count++
                    }
                }
            }
        }
        return count
    }
    
    /**
     * 获取格子
     */
    fun getCell(row: Int, col: Int): Cell? {
        return if (row in 0 until height && col in 0 until width) {
            grid[row][col]
        } else null
    }
    
    /**
     * 翻开格子
     */
    fun revealCell(row: Int, col: Int): Boolean {
        val cell = getCell(row, col) ?: return false
        
        if (cell.state != CellState.HIDDEN) return false
        
        cell.state = CellState.REVEALED
        revealedCount++
        
        if (cell.isMine) {
            cell.exploded = true
            gameState = GameState.LOST
            // 显示所有地雷
            revealAllMines()
            return false
        }
        
        // 如果是空格子，自动展开相邻区域
        if (cell.adjacentMines == 0) {
            revealAdjacentCells(row, col)
        }
        
        // 检查是否胜利
        checkWinCondition()
        
        return true
    }
    
    /**
     * 切换旗子状态
     */
    fun toggleFlag(row: Int, col: Int): Boolean {
        val cell = getCell(row, col) ?: return false
        
        if (cell.state == CellState.REVEALED) return false
        
        when (cell.state) {
            CellState.HIDDEN -> {
                cell.state = CellState.FLAGGED
                flagCount++
            }
            CellState.FLAGGED -> {
                cell.state = CellState.HIDDEN
                flagCount--
            }
            else -> return false
        }
        
        return true
    }
    
    /**
     * 自动展开相邻的空格子
     */
    private fun revealAdjacentCells(row: Int, col: Int) {
        for (dr in -1..1) {
            for (dc in -1..1) {
                val newRow = row + dr
                val newCol = col + dc
                if (newRow in 0 until height && newCol in 0 until width) {
                    val adjacentCell = grid[newRow][newCol]
                    if (adjacentCell.state == CellState.HIDDEN && !adjacentCell.isMine) {
                        revealCell(newRow, newCol)
                    }
                }
            }
        }
    }
    
    /**
     * 显示所有地雷
     */
    private fun revealAllMines() {
        for (row in 0 until height) {
            for (col in 0 until width) {
                if (grid[row][col].isMine) {
                    grid[row][col].state = CellState.REVEALED
                }
            }
        }
    }
    
    /**
     * 检查胜利条件
     */
    private fun checkWinCondition() {
        val totalCells = width * height
        if (revealedCount == totalCells - totalMines) {
            gameState = GameState.WON
            // 自动标记所有剩余地雷
            for (row in 0 until height) {
                for (col in 0 until width) {
                    if (grid[row][col].isMine && grid[row][col].state == CellState.HIDDEN) {
                        grid[row][col].state = CellState.FLAGGED
                        flagCount++
                    }
                }
            }
        }
    }
    
    /**
     * 获取剩余地雷数量
     */
    fun getRemainingMines(): Int = totalMines - flagCount
    
    /**
     * 快捷挖雷：双击已挖开的数字格子，自动挖开周围未挖开的格子
     * @param row 行位置
     * @param col 列位置
     * @return 是否成功执行快捷挖雷（true：成功，false：条件不满足或游戏结束）
     */
    fun quickReveal(row: Int, col: Int): Boolean {
        if (gameState != GameState.PLAYING) return false
        
        val cell = getCell(row, col) ?: return false
        
        // 只有已挖开的数字格子才能进行快捷挖雷
        if (cell.state != CellState.REVEALED || cell.isMine || cell.adjacentMines == 0) {
            return false
        }
        
        // 统计周围8个格子的插旗数量
        var flagCount = 0
        val adjacentCells = mutableListOf<Cell>()
        
        for (dr in -1..1) {
            for (dc in -1..1) {
                if (dr == 0 && dc == 0) continue // 跳过自己
                
                val newRow = row + dr
                val newCol = col + dc
                if (newRow in 0 until height && newCol in 0 until width) {
                    val adjacentCell = grid[newRow][newCol]
                    adjacentCells.add(adjacentCell)
                    
                    if (adjacentCell.state == CellState.FLAGGED) {
                        flagCount++
                    }
                }
            }
        }
        
        // 插旗数量必须等于该格子的数字
        if (flagCount != cell.adjacentMines) {
            return false
        }
        
        // 挖开周围所有未挖开的格子
        for (adjacentCell in adjacentCells) {
            if (adjacentCell.state == CellState.HIDDEN) {
                // 如果挖开的格子是地雷，说明插旗有误
                if (adjacentCell.isMine) {
                    adjacentCell.exploded = true
                    adjacentCell.state = CellState.REVEALED
                    gameState = GameState.LOST
                    revealAllMines()
                    return true
                } else {
                    // 挖开非地雷格子
                    revealCell(adjacentCell.row, adjacentCell.col)
                }
            }
        }
        
        // 检查游戏是否胜利
        checkWinCondition()
        
        return true
    }
    
    /**
     * 重置游戏
     */
    fun resetGame(difficulty: Difficulty) {
        initGame(difficulty)
    }
}
