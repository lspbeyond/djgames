package com.gamecollection.mine

import kotlin.random.Random

/**
 * 地雷生成工具类
 * 负责随机生成地雷位置，确保不重复且不在指定的排除位置
 */
object MineGenerator {
    
    /**
     * 生成地雷位置
     * @param width 游戏区域宽度
     * @param height 游戏区域高度
     * @param mineCount 地雷数量
     * @param excludeRow 排除的行位置（通常是第一次点击的位置）
     * @param excludeCol 排除的列位置（通常是第一次点击的位置）
     * @return 地雷位置列表，每个位置由行列坐标组成的Pair表示
     */
    fun generateMines(
        width: Int, 
        height: Int, 
        mineCount: Int, 
        excludeRow: Int, 
        excludeCol: Int
    ): List<Pair<Int, Int>> {
        val totalCells = width * height
        if (mineCount >= totalCells) {
            throw IllegalArgumentException("地雷数量不能超过总格子数")
        }
        
        val minePositions = mutableSetOf<Pair<Int, Int>>()
        val random = Random.Default
        
        // 创建排除区域（第一次点击的位置及其周围8个格子）
        val excludePositions = getExcludePositions(excludeRow, excludeCol, width, height)
        
        // 随机生成地雷位置，直到达到指定数量
        while (minePositions.size < mineCount) {
            val row = random.nextInt(height)
            val col = random.nextInt(width)
            val position = Pair(row, col)
            
            // 检查位置是否有效（不在排除区域内，且未被使用）
            if (position !in excludePositions && position !in minePositions) {
                minePositions.add(position)
            }
        }
        
        return minePositions.toList()
    }
    
    /**
     * 获取需要排除的位置列表
     * 包括指定位置及其周围的8个格子
     * @param row 中心行位置
     * @param col 中心列位置
     * @param width 游戏区域宽度
     * @param height 游戏区域高度
     * @return 排除位置列表
     */
    private fun getExcludePositions(
        row: Int, 
        col: Int, 
        width: Int, 
        height: Int
    ): Set<Pair<Int, Int>> {
        val excludePositions = mutableSetOf<Pair<Int, Int>>()
        
        // 检查9个位置：中心位置及其周围8个方向
        for (dr in -1..1) {
            for (dc in -1..1) {
                val newRow = row + dr
                val newCol = col + dc
                
                // 确保位置在有效范围内
                if (newRow in 0 until height && newCol in 0 until width) {
                    excludePositions.add(Pair(newRow, newCol))
                }
            }
        }
        
        return excludePositions
    }
    
    /**
     * 验证地雷生成结果
     * @param mines 地雷位置列表
     * @param width 游戏区域宽度
     * @param height 游戏区域高度
     * @param excludeRow 排除的行位置
     * @param excludeCol 排除的列位置
     * @return 验证是否通过
     */
    fun validateMines(
        mines: List<Pair<Int, Int>>, 
        width: Int, 
        height: Int, 
        excludeRow: Int, 
        excludeCol: Int
    ): Boolean {
        // 检查地雷位置是否重复
        if (mines.size != mines.toSet().size) {
            return false
        }
        
        // 检查地雷位置是否在有效范围内
        for ((row, col) in mines) {
            if (row !in 0 until height || col !in 0 until width) {
                return false
            }
        }
        
        // 检查地雷是否在排除区域内
        val excludePositions = getExcludePositions(excludeRow, excludeCol, width, height)
        for (mine in mines) {
            if (mine in excludePositions) {
                return false
            }
        }
        
        return true
    }
}
