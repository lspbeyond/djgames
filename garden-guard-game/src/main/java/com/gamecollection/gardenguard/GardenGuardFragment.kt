package com.gamecollection.gardenguard

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import com.gamecollection.framework.base.BaseGameFragment
import com.gamecollection.framework.base.BaseGameViewModel

class GardenGuardFragment : BaseGameFragment() {

    private lateinit var viewModel: GardenGuardViewModel
    private lateinit var gameView: GardenGuardView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return GardenGuardViewModel::class.java
    }

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(232, 245, 216))
            addView(TextView(context).apply {
                text = "萝卜守卫战"
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.rgb(38, 50, 56))
                setPadding(16, 18, 16, 8)
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            gameView = GardenGuardView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            messageView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(Color.rgb(52, 58, 64))
                setPadding(16, 6, 16, 4)
            }
            addView(messageView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            statusView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 13f
                setTextColor(Color.rgb(84, 91, 98))
            }
            addView(statusView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(createControls(context), LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[GardenGuardViewModel::class.java]
        gameView.setModel(viewModel.getModel())
        gameView.setOnSlotClickListener {
            viewModel.build(it)
            gameView.invalidate()
        }
        observeViewModel()
    }

    override fun initializeGame() {
        viewModel.initializeGame()
    }

    private fun createControls(context: android.content.Context): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 8, 12, 18)
            addButton(context, "开波") {
                viewModel.startWave()
                gameView.invalidate()
            }
            addButton(context, "推进") {
                repeat(3) { viewModel.tick() }
                gameView.invalidate()
            }
            addButton(context, "重开") {
                viewModel.restartGame()
                gameView.invalidate()
            }
        }
    }

    private fun LinearLayout.addButton(context: android.content.Context, label: String, action: () -> Unit) {
        addView(Button(context).apply {
            text = label
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun observeViewModel() {
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.snapshot.observe(viewLifecycleOwner) { model ->
            gameView.invalidate()
            statusView.text = "金币：${model.coins}    生命：${model.lives}    波次：${model.waveIndex}/3    分数：${viewModel.score.value ?: 0}"
        }
        viewModel.score.observe(viewLifecycleOwner) {
            val model = viewModel.snapshot.value ?: return@observe
            statusView.text = "金币：${model.coins}    生命：${model.lives}    波次：${model.waveIndex}/3    分数：$it"
        }
    }
}
