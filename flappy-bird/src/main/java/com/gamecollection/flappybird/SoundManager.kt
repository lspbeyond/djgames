package com.gamecollection.flappybird

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool

/**
 * 音效管理器
 * 负责加载和播放游戏音效
 */
class SoundManager(private val context: Context) {
    
    private var soundPool: SoundPool? = null
    private val soundMap = mutableMapOf<SoundType, Int>()
    private var enabled = true
    
    enum class SoundType {
        JUMP,       // 跳跃音效
        SCORE,      // 得分音效
        HIT,        // 碰撞音效
        GAME_START, // 游戏开始音效
        GAME_OVER   // 游戏结束音效
    }
    
    init {
        initSoundPool()
        loadSounds()
    }
    
    /**
     * 初始化音效池
     */
    private fun initSoundPool() {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
            
        soundPool = SoundPool.Builder()
            .setMaxStreams(5)
            .setAudioAttributes(audioAttributes)
            .build()
    }
    
    /**
     * 加载音效文件
     */
    private fun loadSounds() {
        try {
            soundPool?.let { pool ->
                soundMap[SoundType.JUMP] = pool.load(context, R.raw.sfx_wing, 1)
                soundMap[SoundType.SCORE] = pool.load(context, R.raw.sfx_point, 1)
                soundMap[SoundType.HIT] = pool.load(context, R.raw.sfx_hit, 1)
                soundMap[SoundType.GAME_START] = pool.load(context, R.raw.sfx_swooshing, 1)
                soundMap[SoundType.GAME_OVER] = pool.load(context, R.raw.sfx_die, 1)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * 播放音效
     */
    fun playSound(soundType: SoundType) {
        if (!enabled) return
        
        try {
            soundPool?.let { pool ->
                soundMap[soundType]?.let { soundId ->
                    pool.play(soundId, 1.0f, 1.0f, 1, 0, 1.0f)
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    /**
     * 设置音效开关
     */
    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
    }
    
    /**
     * 是否启用音效
     */
    fun isEnabled(): Boolean = enabled
    
    /**
     * 释放资源
     */
    fun release() {
        soundPool?.release()
        soundPool = null
        soundMap.clear()
    }
} 
