package com.gamecollection.illusionvalley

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

class IllusionValleyFragment : BaseGameFragment() {

    private lateinit var viewModel: IllusionValleyViewModel
    private lateinit var gameView: IllusionValleyView
    private lateinit var titleView: TextView
    private lateinit var subtitleView: TextView
    private lateinit var statusView: TextView
    private lateinit var moveView: TextView
    private lateinit var rotateButton: Button
    private lateinit var nextButton: Button

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return IllusionValleyViewModel::class.java
    }

    override fun createGameView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(android.graphics.Color.rgb(248, 241, 226))

            titleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 20f
                setTextColor(android.graphics.Color.rgb(38, 50, 56))
                setPadding(16, 18, 16, 4)
            }
            addView(titleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            subtitleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 14f
                setTextColor(android.graphics.Color.rgb(92, 92, 92))
                setPadding(24, 0, 24, 10)
            }
            addView(subtitleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            gameView = IllusionValleyView(context)
            addView(
                gameView,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
            )

            statusView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(android.graphics.Color.rgb(52, 58, 64))
                setPadding(16, 8, 16, 8)
            }
            addView(statusView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            moveView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 13f
                setTextColor(android.graphics.Color.rgb(84, 91, 98))
            }
            addView(moveView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            addView(createControls(context), LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[IllusionValleyViewModel::class.java]
        gameView.setModel(viewModel.getModel())
        gameView.setOnNodeClickListener { nodeId ->
            viewModel.moveTo(nodeId)
            gameView.invalidate()
            updateButtons()
        }

        rotateButton.setOnClickListener {
            viewModel.rotateWorld()
            gameView.invalidate()
        }
        nextButton.setOnClickListener {
            viewModel.goToNextLevel()
            gameView.invalidate()
            updateButtons()
        }

        observeViewModel()
    }

    override fun initializeGame() {
        viewModel.initializeGame()
        updateButtons()
    }

    private fun createControls(context: android.content.Context): LinearLayout {
        return LinearLayout(context).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
            setPadding(16, 12, 16, 18)

            rotateButton = Button(context).apply {
                text = "旋转视角"
            }
            addView(rotateButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            Button(context).apply {
                text = "重置本关"
                setOnClickListener {
                    viewModel.restartGame()
                    gameView.invalidate()
                    updateButtons()
                }
            }.also {
                addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }

            nextButton = Button(context).apply {
                text = "下一关"
            }
            addView(nextButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun observeViewModel() {
        viewModel.levelTitle.observe(viewLifecycleOwner) { titleView.text = it }
        viewModel.levelSubtitle.observe(viewLifecycleOwner) { subtitleView.text = it }
        viewModel.message.observe(viewLifecycleOwner) { statusView.text = it }
        viewModel.moves.observe(viewLifecycleOwner) { moveView.text = "步数：$it    分数：${viewModel.score.value ?: 0}" }
        viewModel.score.observe(viewLifecycleOwner) { moveView.text = "步数：${viewModel.moves.value ?: 0}    分数：$it" }
        viewModel.rotation.observe(viewLifecycleOwner) { rotateButton.text = "旋转视角 ${it + 1}/4" }
    }

    private fun updateButtons() {
        nextButton.isEnabled = viewModel.isLevelComplete()
    }
}
