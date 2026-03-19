package com.example.doodlego

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat

class DrawingToolbar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val btnToolBrush: TextView
    private val btnToolEraser: TextView
    private val btnClear: TextView

    var onToolSelected: ((ToolType) -> Unit)? = null
    var onBrushClick: (() -> Unit)? = null
    var onEraserClick: (() -> Unit)? = null
    var onClearClick: (() -> Unit)? = null

    init {
        orientation = HORIZONTAL
        
        LayoutInflater.from(context).inflate(R.layout.view_drawing_toolbar, this, true)

        btnToolBrush = findViewById(R.id.btnToolBrush)
        btnToolEraser = findViewById(R.id.btnToolEraser)
        btnClear = findViewById(R.id.btnClear)

        setupListeners()
    }

    private var currentTool: ToolType = ToolType.BRUSH

    private fun setupListeners() {
        btnToolBrush.setOnClickListener {
            if (currentTool == ToolType.BRUSH) {
                // 已经是画笔状态，再次点击弹出色盘
                onBrushClick?.invoke()
            } else {
                // 切换到画笔
                onToolSelected?.invoke(ToolType.BRUSH)
            }
        }
        btnToolEraser.setOnClickListener { 
            if (currentTool == ToolType.ERASER) {
                // 已经是橡皮擦状态，再次点击弹出大小选择
                onEraserClick?.invoke()
            } else {
                onToolSelected?.invoke(ToolType.ERASER) 
            }
        }
        btnClear.setOnClickListener { onClearClick?.invoke() }
    }

    fun render(state: DrawingUiState) {
        currentTool = state.selectedTool
        updateToolState(state.selectedTool)
    }

    private fun updateToolState(tool: ToolType) {
        val selectedBg = R.drawable.bg_pill_blue
        val unselectedBg = 0 // transparent

        when (tool) {
            ToolType.BRUSH -> {
                btnToolBrush.setBackgroundResource(selectedBg)
                btnToolEraser.setBackgroundResource(unselectedBg)
            }
            ToolType.ERASER -> {
                btnToolBrush.setBackgroundResource(unselectedBg)
                btnToolEraser.setBackgroundResource(selectedBg)
            }
        }
    }
}