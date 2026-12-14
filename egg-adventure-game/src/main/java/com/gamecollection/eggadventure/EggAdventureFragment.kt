package com.gamecollection.eggadventure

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

class EggAdventureFragment : BaseGameFragment() {

    private lateinit var viewModel: EggAdventureViewModel
    private lateinit var gameView: EggAdventureView
    private lateinit var titleView: TextView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView
    private lateinit var nextButton: Button

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return EggAdventureViewModel::class.java
    }

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(248, 241, 218))
            titleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.rgb(61, 43, 31))
                setPadding(16, 18, 16, 8)
            }
            addView(titleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            gameView = EggAdventureView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            messageView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(Color.rgb(61, 43, 31))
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
        viewModel = ViewModelProvider(this)[EggAdventureViewModel::class.java]
        gameView.setModel(viewModel.getModel())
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
            addAction(context, "左") { viewModel.perform(EggAdventureModel.Action.LEFT) }
            addAction(context, "跳") { viewModel.perform(EggAdventureModel.Action.JUMP) }
            addAction(context, "右") { viewModel.perform(EggAdventureModel.Action.RIGHT) }
            addAction(context, "用") { viewModel.perform(EggAdventureModel.Action.USE) }
            nextButton = Button(context).apply {
                text = "下关"
                setOnClickListener {
                    viewModel.nextLevel()
                    gameView.invalidate()
                }
            }
            addView(nextButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            addAction(context, "重来") { viewModel.restartGame() }
        }
    }

    private fun LinearLayout.addAction(context: android.content.Context, label: String, action: () -> Unit) {
        addView(Button(context).apply {
            text = label
            setOnClickListener {
                action()
                gameView.invalidate()
                nextButton.isEnabled = viewModel.isLevelComplete()
            }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun observeViewModel() {
        viewModel.levelTitle.observe(viewLifecycleOwner) { titleView.text = it }
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.moves.observe(viewLifecycleOwner) {
            statusView.text = "步数：$it    分数：${viewModel.score.value ?: 0}"
            nextButton.isEnabled = viewModel.isLevelComplete()
        }
        viewModel.score.observe(viewLifecycleOwner) {
            statusView.text = "步数：${viewModel.moves.value ?: 0}    分数：$it"
        }
    }
}
