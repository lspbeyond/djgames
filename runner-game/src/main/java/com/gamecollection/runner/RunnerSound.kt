package com.gamecollection.runner

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool

class RunnerSound(context: Context) {
    private val pool = SoundPool.Builder().setMaxStreams(4).setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val jump = pool.load(context, R.raw.runner_jump, 1); private val coin = pool.load(context, R.raw.runner_coin, 1); private val die = pool.load(context, R.raw.runner_die, 1); private val ready = pool.load(context, R.raw.runner_ready, 1)
    fun play(action: RunnerView.RunnerAction) { pool.play(if (action == RunnerView.RunnerAction.JUMP) jump else ready, 1f, 1f, 1, 0, 1f) }
    fun playCoin() { pool.play(coin, 1f, 1f, 1, 0, 1f) }; fun playDie() { pool.play(die, 1f, 1f, 1, 0, 1f) }; fun release() { pool.release() }
}
