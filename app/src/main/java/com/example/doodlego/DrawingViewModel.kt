package com.example.doodlego

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class ToolType {
    BRUSH,
    ERASER
}

enum class Difficulty {
    SIMPLE,
    MEDIUM,
    HARD
}

enum class EraserSize(val strokeWidth: Float) {
    SMALL(60f),
    MEDIUM(120f),
    LARGE(240f)
}

data class DrawingUiState(
    val selectedTool: ToolType = ToolType.BRUSH,
    val selectedDifficulty: Difficulty = Difficulty.SIMPLE,
    val selectedColor: Int = android.graphics.Color.BLACK,
    val selectedEraserSize: EraserSize = EraserSize.MEDIUM,
    val playerCount: Int = 1
)

class DrawingViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(DrawingUiState())
    val uiState: StateFlow<DrawingUiState> = _uiState.asStateFlow()

    fun selectTool(tool: ToolType) {
        _uiState.update { it.copy(selectedTool = tool) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
    }
    
    fun selectColor(color: Int) {
        _uiState.update { it.copy(selectedColor = color, selectedTool = ToolType.BRUSH) }
    }

    fun selectEraserSize(size: EraserSize) {
        _uiState.update { it.copy(selectedEraserSize = size, selectedTool = ToolType.ERASER) }
    }

    fun setPlayerCount(count: Int) {
        _uiState.update { it.copy(playerCount = count) }
    }
}
