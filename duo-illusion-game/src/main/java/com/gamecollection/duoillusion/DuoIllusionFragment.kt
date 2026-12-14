package com.gamecollection.duoillusion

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

class DuoIllusionFragment : BaseGameFragment() {

    private lateinit var viewModel: DuoIllusionViewModel
    private lateinit var gameView: DuoIllusionView
    private lateinit var titleView: TextView
    private lateinit var subtitleView: TextView
    private lateinit var messageView: TextView
    private lateinit var scoreView: TextView
    private lateinit var guideButton: Button
    private lateinit var sparkButton: Button
    private lateinit var rotateButton: Button
    private lateinit var nextButton: Button

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return DuoIllusionViewModel::class.java
    }

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(237, 246, 239))

            titleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 20f
                setTextColor(Color.rgb(38, 50, 56))
                setPadding(16, 18, 16, 4)
            }
            addView(titleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            subtitleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 14f
                setTextColor(Color.rgb(92, 92, 92))
                setPadding(24, 0, 24, 10)
            }
            addView(subtitleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            gameView = DuoIllusionView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            messageView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(Color.rgb(52, 58, 64))
                setPadding(16, 8, 16, 8)
            }
            addView(messageView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            scoreView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 13f
                setTextColor(Color.rgb(84, 91, 98))
            }
            addView(scoreView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            addView(createControls(context), LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[DuoIllusionViewModel::class.java]
        gameView.setModel(viewModel.getModel())
        gameView.setOnNodeClickListener {
            viewModel.moveTo(it)
            gameView.invalidate()
            updateButtons()
        }

        guideButton.setOnClickListener {
            viewModel.selectActor(DuoIllusionModel.Actor.GUIDE)
            gameView.invalidate()
        }
        sparkButton.setOnClickListener {
            viewModel.selectActor(DuoIllusionModel.Actor.SPARK)
            gameView.invalidate()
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
            orientation = LinearLayout.VERTICAL
            setPadding(14, 10, 14, 18)
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                guideButton = Button(context).apply { text = "白袍旅人" }
                sparkButton = Button(context).apply { text = "小光影" }
                addView(guideButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                addView(sparkButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                rotateButton = Button(context).apply { text = "旋转视角" }
                addView(rotateButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                Button(context).apply {
                    text = "重置本关"
                    setOnClickListener {
                        viewModel.restartGame()
                        gameView.invalidate()
                        updateButtons()
                    }
                }.also { addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)) }
                nextButton = Button(context).apply { text = "下一关" }
                addView(nextButton, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun observeViewModel() {
        viewModel.title.observe(viewLifecycleOwner) { titleView.text = it }
        viewModel.subtitle.observe(viewLifecycleOwner) { subtitleView.text = it }
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.moves.observe(viewLifecycleOwner) { updateScoreText() }
        viewModel.score.observe(viewLifecycleOwner) { updateScoreText() }
        viewModel.rotation.observe(viewLifecycleOwner) { rotateButton.text = "旋转视角 ${it + 1}/4" }
        viewModel.selectedActor.observe(viewLifecycleOwner) {
            guideButton.isSelected = it == DuoIllusionModel.Actor.GUIDE
            sparkButton.isSelected = it == DuoIllusionModel.Actor.SPARK
        }
    }

    private fun updateScoreText() {
        scoreView.text = "步数：${viewModel.moves.value ?: 0}    分数：${viewModel.score.value ?: 0}"
    }

    private fun updateButtons() {
        nextButton.isEnabled = viewModel.isLevelComplete()
    }
}
