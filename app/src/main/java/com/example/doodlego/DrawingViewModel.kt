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

data class DrawingUiState(
    val selectedTool: ToolType = ToolType.BRUSH,
    val selectedDifficulty: Difficulty = Difficulty.SIMPLE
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
}