package com.example.doodlego

import android.os.Bundle
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var drawingSurface: DrawingSurfaceView
    private lateinit var drawingToolbar: DrawingToolbar
    private lateinit var colorPickerContainer: FrameLayout
    private lateinit var colorWheelView: ColorWheelView
    private lateinit var btnConfirm: FrameLayout
    
    private val viewModel: DrawingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawingSurface = findViewById(R.id.drawingSurface)
        drawingToolbar = findViewById(R.id.toolbar)
        colorPickerContainer = findViewById(R.id.colorPickerContainer)
        colorWheelView = findViewById(R.id.colorWheelView)

        btnConfirm = findViewById(R.id.btnConfirm)
        btnConfirm.setOnClickListener {
            // TODO: Delegate to ViewModel if needed, or keep UI logic here
            Toast.makeText(this, "正在评分...", Toast.LENGTH_SHORT).show()
        }

        findViewById<android.view.View>(R.id.btnExit).setOnClickListener {
            finish()
        }

        findViewById<android.view.View>(R.id.btnSettings).setOnClickListener {
            showSettingsDialog()
        }

        setupToolbar()
        setupColorPicker()
        observeState()
        
        // Hide system UI for full immersion
        window.decorView.systemUiVisibility = (
            android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
        )
    }

    private fun setupToolbar() {
        drawingToolbar.onToolSelected = { tool ->
            viewModel.selectTool(tool)
        }
        
        drawingToolbar.onBrushClick = {
            showColorPicker()
        }

        drawingToolbar.onEraserClick = {
            showEraserSizePicker()
        }

        drawingToolbar.onClearClick = {
            drawingSurface.clear()
        }
    }

    private fun showEraserSizePicker() {
        val sizes = arrayOf("小", "中", "大")
        val currentSize = viewModel.uiState.value.selectedEraserSize.ordinal
        
        android.app.AlertDialog.Builder(this)
            .setTitle("选择橡皮擦大小")
            .setSingleChoiceItems(sizes, currentSize) { dialog, which ->
                val selectedSize = EraserSize.values()[which]
                viewModel.selectEraserSize(selectedSize)
                dialog.dismiss()
            }
            .show()
    }

    private fun setupColorPicker() {
        // 点击色盘选择颜色
        colorWheelView.onColorSelected = { color ->
            viewModel.selectColor(color)
        }

        // 点击空白处隐藏色盘
        colorPickerContainer.setOnClickListener {
            colorPickerContainer.visibility = android.view.View.GONE
        }
        
        // 防止点击色盘本身时触发隐藏
        colorWheelView.setOnClickListener { /* 消费点击事件，防止冒泡 */ }
    }

    private fun showColorPicker() {
        colorPickerContainer.visibility = android.view.View.VISIBLE
    }

    private fun showSettingsDialog() {
        val state = viewModel.uiState.value
        val difficultyStr = when (state.selectedDifficulty) {
            Difficulty.SIMPLE -> "简单"
            Difficulty.MEDIUM -> "中等"
            Difficulty.HARD -> "困难"
        }
        val playerCountStr = "${state.playerCount}人"

        val items = arrayOf("游戏难度: $difficultyStr", "玩家人数: $playerCountStr")

        android.app.AlertDialog.Builder(this)
            .setTitle("设置")
            .setItems(items) { dialog, which ->
                when (which) {
                    0 -> { // Toggle Difficulty
                        val nextDifficulty = when (state.selectedDifficulty) {
                            Difficulty.SIMPLE -> Difficulty.MEDIUM
                            Difficulty.MEDIUM -> Difficulty.HARD
                            Difficulty.HARD -> Difficulty.SIMPLE
                        }
                        viewModel.selectDifficulty(nextDifficulty)
                        dialog.dismiss()
                        showSettingsDialog() // Re-open to show updated value
                    }
                    1 -> { // Toggle Player Count
                        val nextCount = if (state.playerCount >= 3) 1 else state.playerCount + 1
                        viewModel.setPlayerCount(nextCount)
                        dialog.dismiss()
                        showSettingsDialog() // Re-open to show updated value
                    }
                }
            }
            .setPositiveButton("关闭", null)
            .show()
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    drawingToolbar.render(state)
                    drawingSurface.setTool(state.selectedTool, state.selectedColor, state.selectedEraserSize)
                }
            }
        }
    }
}