package com.gamecollection.matchthree

import android.graphics.Color
import android.os.Bundle
import android.view.*
import android.widget.*
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment

class MatchThreeFragment : BaseGameFragment() {
    private lateinit var vm: MatchThreeViewModel; private lateinit var game: MatchThreeView; private lateinit var score: TextView; private lateinit var moves: TextView; private lateinit var message: TextView; private lateinit var sound: MatchThreeSound
    override fun getViewModelClass() = MatchThreeViewModel::class.java
    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View = LinearLayout(requireContext()).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.rgb(30, 125, 190)); addView(TextView(context).apply { text = "天天爱消除"; gravity = Gravity.CENTER; textSize = 24f; setTextColor(Color.WHITE); setPadding(8, 12, 8, 4) }); val bar = LinearLayout(context).apply { gravity = Gravity.CENTER; addView(TextView(context).also { score = it; it.setTextColor(Color.WHITE); it.textSize = 17f }, LinearLayout.LayoutParams(0, -2, 1f)); addView(TextView(context).also { moves = it; it.setTextColor(Color.WHITE); it.textSize = 17f }, LinearLayout.LayoutParams(0, -2, 1f)) }; addView(bar); game = MatchThreeView(context); addView(game, LinearLayout.LayoutParams(-1, 0, 1f)); addView(TextView(context).also { message = it; it.gravity = Gravity.CENTER; it.setTextColor(Color.WHITE); it.setPadding(8, 6, 8, 6) }); addView(Button(context).apply { text = "重新开始"; setOnClickListener { vm.restart(); game.invalidate() } }, LinearLayout.LayoutParams(-1, -2)) }
    override fun setupGameView(view: View, savedInstanceState: Bundle?) { vm = ViewModelProvider(this)[MatchThreeViewModel::class.java]; sound = MatchThreeSound(requireContext()); game.setModel(vm.model); game.setOnTileTap { r, c -> sound.play(vm.tap(r, c)); game.invalidate() }; vm.points.observe(viewLifecycleOwner) { score.text = "分数  $it" }; vm.moves.observe(viewLifecycleOwner) { moves.text = "步数  $it" }; vm.message.observe(viewLifecycleOwner) { message.text = it } }
    override fun onDestroy() { if (::sound.isInitialized) sound.release(); super.onDestroy() }
}
