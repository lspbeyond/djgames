package com.gamecollection.sandodyssey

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

class SandOdysseyFragment : BaseGameFragment() {
    private lateinit var viewModel: SandOdysseyViewModel
    private lateinit var gameView: SandOdysseyView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView

    override fun getViewModelClass(): Class<out BaseGameViewModel> = SandOdysseyViewModel::class.java

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(248, 228, 181))
            addView(TextView(context).apply {
                text = "沙丘远行"
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.rgb(47, 79, 95))
                setPadding(16, 18, 16, 8)
            }, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            gameView = SandOdysseyView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
            messageView = TextView(context).apply { gravity = Gravity.CENTER; textSize = 15f }
            addView(messageView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            statusView = TextView(context).apply { gravity = Gravity.CENTER; textSize = 13f }
            addView(statusView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(createControls(context), LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[SandOdysseyViewModel::class.java]
        observe()
    }

    override fun initializeGame() = viewModel.initializeGame()

    private fun createControls(context: android.content.Context): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(12, 8, 12, 18)
            addButton(context, "跳跃") { viewModel.jump() }
            addButton(context, "翻转") { viewModel.flip(true) }
            addButton(context, "收身") { viewModel.flip(false) }
            addButton(context, "前进") { repeat(3) { viewModel.tick() } }
            addButton(context, "重开") { viewModel.restartGame() }
        }
    }

    private fun LinearLayout.addButton(context: android.content.Context, label: String, action: () -> Unit) {
        addView(Button(context).apply {
            text = label
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun observe() {
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.snapshot.observe(viewLifecycleOwner) {
            gameView.setSnapshot(it)
            statusView.text = "速度：${it.speed}  高度：${it.altitude}  分数：${viewModel.score.value ?: it.score}"
        }
        viewModel.score.observe(viewLifecycleOwner) scoreObserver@{ score ->
            val s = viewModel.snapshot.value ?: return@scoreObserver
            statusView.text = "速度：${s.speed}  高度：${s.altitude}  分数：$score"
        }
    }
}
