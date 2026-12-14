package com.gamecollection.runner

import android.graphics.Color
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment

class RunnerFragment : BaseGameFragment() {
    private lateinit var vm: RunnerViewModel; private lateinit var game: RunnerView; private lateinit var status: TextView; private lateinit var sound: RunnerSound
    override fun getViewModelClass() = RunnerViewModel::class.java
    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.BLACK); addView(TextView(context).apply { text = "天天酷跑"; gravity = Gravity.CENTER; textSize = 24f; setTextColor(Color.WHITE); setPadding(8, 10, 8, 5) }); game = RunnerView(context); addView(game, LinearLayout.LayoutParams(-1, 0, 1f)); status = TextView(context).apply { gravity = Gravity.CENTER; setTextColor(Color.WHITE); setPadding(8, 5, 8, 5) }; addView(status); addView(Button(context).apply { text = "重新开始"; setOnClickListener { vm.restart(); game.invalidate() } }) }
    override fun setupGameView(view: View, savedInstanceState: Bundle?) { vm = ViewModelProvider(this)[RunnerViewModel::class.java]; sound = RunnerSound(requireContext()); game.setModel(vm.model); game.setActionListener { a -> sound.play(a); when (a) { RunnerView.RunnerAction.LEFT -> vm.left(); RunnerView.RunnerAction.RIGHT -> vm.right(); RunnerView.RunnerAction.JUMP, RunnerView.RunnerAction.START -> vm.jump() }; game.invalidate() }; vm.points.observe(viewLifecycleOwner) { updateStatus() }; vm.coins.observe(viewLifecycleOwner) { updateStatus() }; vm.state.observe(viewLifecycleOwner) { updateStatus() } }
    override fun onDestroy() { if (::sound.isInitialized) sound.release(); super.onDestroy() }
    private fun updateStatus() { status.text = "分数 ${vm.points.value ?: 0}   金币 ${vm.coins.value ?: 0}   ${if (vm.state.value == RunnerModel.State.GAME_OVER) "点击画面重开" else "点击画面控制角色"}" }
}
