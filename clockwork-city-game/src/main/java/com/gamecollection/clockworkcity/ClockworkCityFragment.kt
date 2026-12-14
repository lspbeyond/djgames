package com.gamecollection.clockworkcity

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

class ClockworkCityFragment : BaseGameFragment() {

    private lateinit var viewModel: ClockworkCityViewModel
    private lateinit var gameView: ClockworkCityView
    private lateinit var titleView: TextView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return ClockworkCityViewModel::class.java
    }

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(233, 221, 199))

            titleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.rgb(38, 50, 56))
                setPadding(16, 18, 16, 6)
                text = "机械谜城"
            }
            addView(titleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            gameView = ClockworkCityView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            messageView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(Color.rgb(52, 58, 64))
                setPadding(16, 8, 16, 4)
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
        viewModel = ViewModelProvider(this)[ClockworkCityViewModel::class.java]
        gameView.setOnHotspotClickListener {
            viewModel.interact(it)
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
            listOf(1, 2, 3, 4).forEach { value ->
                addView(Button(context).apply {
                    text = value.toString()
                    setOnClickListener {
                        viewModel.pressPanel(value)
                        gameView.invalidate()
                    }
                }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            addView(Button(context).apply {
                text = "重置"
                setOnClickListener {
                    viewModel.restartGame()
                    gameView.invalidate()
                }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun observeViewModel() {
        viewModel.state.observe(viewLifecycleOwner) { state ->
            gameView.setState(state)
            messageView.text = state.message
            statusView.text = "场景：${roomName(state.room)}    步数：${state.moves}    分数：${viewModel.score.value ?: 0}"
        }
        viewModel.score.observe(viewLifecycleOwner) {
            val state = viewModel.state.value ?: return@observe
            statusView.text = "场景：${roomName(state.room)}    步数：${state.moves}    分数：$it"
        }
    }

    private fun roomName(room: ClockworkCityModel.Room): String {
        return when (room) {
            ClockworkCityModel.Room.ALLEY -> "巷口"
            ClockworkCityModel.Room.WORKSHOP -> "旧工坊"
            ClockworkCityModel.Room.TOWER -> "钟塔"
        }
    }
}
