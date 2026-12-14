package com.gamecollection.farmtown

import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.base.BaseGameViewModel

class FarmTownFragment : BaseGameFragment() {
    private lateinit var viewModel: FarmTownViewModel
    private lateinit var gameView: FarmTownView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView

    override fun getViewModelClass(): Class<out BaseGameViewModel> = FarmTownViewModel::class.java

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = "星田小镇"
                gravity = Gravity.CENTER
                textSize = 21f
                setPadding(16, 18, 16, 8)
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            gameView = FarmTownView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            messageView = TextView(context).apply { gravity = Gravity.CENTER; textSize = 15f }
            statusView = TextView(context).apply { gravity = Gravity.CENTER; textSize = 13f }
            addView(messageView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(statusView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(GridLayout(context).apply {
                columnCount = 5
                setPadding(8, 8, 8, 18)
                addButton("上") { viewModel.up() }
                addButton("耕") { viewModel.till() }
                addButton("种") { viewModel.plant() }
                addButton("浇") { viewModel.water() }
                addButton("收") { viewModel.harvest() }
                addButton("左") { viewModel.left() }
                addButton("下") { viewModel.down() }
                addButton("右") { viewModel.right() }
                addButton("买种") { viewModel.buySeed() }
                addButton("睡觉") { viewModel.sleep() }
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[FarmTownViewModel::class.java]
        gameView.setModel(viewModel.getModel())
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.snapshot.observe(viewLifecycleOwner) {
            statusView.text = "第${it.day}天  体力：${it.energy}  金币：${it.gold}  种子：${it.seeds}  收获：${it.harvests}"
            gameView.invalidate()
        }
    }

    override fun initializeGame() = viewModel.initializeGame()

    private fun GridLayout.addButton(label: String, action: () -> Unit) {
        addView(Button(context).apply {
            text = label
            setOnClickListener { action(); gameView.invalidate() }
        }, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
}
