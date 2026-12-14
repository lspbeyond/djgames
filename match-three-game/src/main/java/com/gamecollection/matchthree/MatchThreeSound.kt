package com.gamecollection.matchthree

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class MatchThreeSound(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val ids = mapOf(MatchThreeModel.Result.CLEARED to pool.load(context, R.raw.match_eliminate, 1), MatchThreeModel.Result.SWAPPED to pool.load(context, R.raw.match_select, 1), MatchThreeModel.Result.COMPLETED to pool.load(context, R.raw.match_win, 1), MatchThreeModel.Result.GAME_OVER to pool.load(context, R.raw.match_fail, 1))
    fun play(result: MatchThreeModel.Result) { ids[result]?.let { pool.play(it, 1f, 1f, 1, 0, 1f) } }
    fun release() { pool.release() }
}
