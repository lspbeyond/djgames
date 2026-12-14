package com.gamecollection.sudoku

import android.graphics.Color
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

class SudokuFragment : BaseGameFragment() {

    private lateinit var viewModel: SudokuViewModel
    private lateinit var gameView: SudokuView
    private lateinit var titleView: TextView
    private lateinit var messageView: TextView
    private lateinit var statusView: TextView

    override fun getViewModelClass(): Class<out BaseGameViewModel> {
        return SudokuViewModel::class.java
    }

    override fun createGameView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val context = requireContext()
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(248, 244, 234))

            titleView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 21f
                setTextColor(Color.rgb(38, 50, 56))
                setPadding(16, 18, 16, 8)
            }
            addView(titleView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            gameView = SudokuView(context)
            addView(gameView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

            messageView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 15f
                setTextColor(Color.rgb(52, 58, 64))
                setPadding(16, 4, 16, 4)
            }
            addView(messageView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            statusView = TextView(context).apply {
                gravity = Gravity.CENTER
                textSize = 13f
                setTextColor(Color.rgb(84, 91, 98))
            }
            addView(statusView, LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)

            addView(createNumberPad(context), LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            addView(createActions(context), LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun setupGameView(view: View, savedInstanceState: Bundle?) {
        viewModel = ViewModelProvider(this)[SudokuViewModel::class.java]
        gameView.setModel(viewModel.getModel())
        gameView.setOnCellSelectedListener { row, col ->
            viewModel.select(row, col)
            gameView.invalidate()
        }
        observeViewModel()
    }

    override fun initializeGame() {
        viewModel.initializeGame()
    }

    private fun createNumberPad(context: android.content.Context): GridLayout {
        return GridLayout(context).apply {
            columnCount = 5
            setPadding(12, 10, 12, 2)
            for (number in 1..9) {
                addView(Button(context).apply {
                    text = number.toString()
                    setOnClickListener {
                        viewModel.setNumber(number)
                        gameView.invalidate()
                    }
                }, GridLayout.LayoutParams().apply {
                    width = 0
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                    columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                    setMargins(4, 4, 4, 4)
                })
            }
            addView(Button(context).apply {
                text = "清除"
                setOnClickListener {
                    viewModel.setNumber(0)
                    gameView.invalidate()
                }
            }, GridLayout.LayoutParams().apply {
                width = 0
                height = GridLayout.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(4, 4, 4, 4)
            })
        }
    }

    private fun createActions(context: android.content.Context): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(12, 2, 12, 18)
            addActionButton(context, "提示") {
                viewModel.hint()
                gameView.invalidate()
            }
            addActionButton(context, "重置") {
                viewModel.restartGame()
                gameView.invalidate()
            }
            addActionButton(context, "下一题") {
                viewModel.nextPuzzle()
                gameView.invalidate()
            }
        }
    }

    private fun LinearLayout.addActionButton(context: android.content.Context, label: String, action: () -> Unit) {
        addView(Button(context).apply {
            text = label
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }

    private fun observeViewModel() {
        viewModel.title.observe(viewLifecycleOwner) { titleView.text = it }
        viewModel.message.observe(viewLifecycleOwner) { messageView.text = it }
        viewModel.filled.observe(viewLifecycleOwner) { updateStatus() }
        viewModel.mistakes.observe(viewLifecycleOwner) { updateStatus() }
        viewModel.score.observe(viewLifecycleOwner) { updateStatus() }
    }

    private fun updateStatus() {
        statusView.text = "进度：${viewModel.filled.value ?: 0}/81    错误：${viewModel.mistakes.value ?: 0}    分数：${viewModel.score.value ?: 0}"
    }
}
