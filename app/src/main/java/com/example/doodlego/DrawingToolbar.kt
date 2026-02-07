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

    private val btnToolColor: TextView
    private val btnToolEraser: TextView
    private val btnDifficultySimple: TextView
    private val btnDifficultyMedium: TextView
    private val btnDifficultyHard: TextView

    var onToolSelected: ((ToolType) -> Unit)? = null
    var onDifficultySelected: ((Difficulty) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        // Add padding and background to the container itself if not set in XML via style
        // But here we will set it in the layout usage in activity_main.xml or here.
        // The original layout had background and padding on the LinearLayout.
        // We should replicate that or expect it from the parent usage.
        // Let's assume the styling (background, padding, elevation) is applied to THIS view in activity_main.xml.
        
        LayoutInflater.from(context).inflate(R.layout.view_drawing_toolbar, this, true)

        btnToolColor = findViewById(R.id.btnToolColor)
        btnToolEraser = findViewById(R.id.btnToolEraser)
        btnDifficultySimple = findViewById(R.id.btnDifficultySimple)
        btnDifficultyMedium = findViewById(R.id.btnDifficultyMedium)
        btnDifficultyHard = findViewById(R.id.btnDifficultyHard)

        setupListeners()
    }

    private fun setupListeners() {
        btnToolColor.setOnClickListener { onToolSelected?.invoke(ToolType.BRUSH) }
        btnToolEraser.setOnClickListener { onToolSelected?.invoke(ToolType.ERASER) }
        
        btnDifficultySimple.setOnClickListener { onDifficultySelected?.invoke(Difficulty.SIMPLE) }
        btnDifficultyMedium.setOnClickListener { onDifficultySelected?.invoke(Difficulty.MEDIUM) }
        btnDifficultyHard.setOnClickListener { onDifficultySelected?.invoke(Difficulty.HARD) }
    }

    fun render(state: DrawingUiState) {
        updateToolState(state.selectedTool)
        updateDifficultyState(state.selectedDifficulty)
    }

    private fun updateToolState(tool: ToolType) {
        val selectedBg = R.drawable.bg_pill_blue
        val unselectedBg = 0 // transparent

        when (tool) {
            ToolType.BRUSH -> {
                btnToolColor.setBackgroundResource(selectedBg)
                btnToolEraser.setBackgroundResource(unselectedBg)
            }
            ToolType.ERASER -> {
                btnToolColor.setBackgroundResource(unselectedBg)
                btnToolEraser.setBackgroundResource(selectedBg)
            }
        }
    }

    private fun updateDifficultyState(difficulty: Difficulty) {
        val selectedBg = R.drawable.bg_pill_pink
        val unselectedBg = 0

        // Reset all first
        btnDifficultySimple.setBackgroundResource(unselectedBg)
        btnDifficultyMedium.setBackgroundResource(unselectedBg)
        btnDifficultyHard.setBackgroundResource(unselectedBg)

        when (difficulty) {
            Difficulty.SIMPLE -> btnDifficultySimple.setBackgroundResource(selectedBg)
            Difficulty.MEDIUM -> btnDifficultyMedium.setBackgroundResource(selectedBg)
            Difficulty.HARD -> btnDifficultyHard.setBackgroundResource(selectedBg)
        }
    }
}