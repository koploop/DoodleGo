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
    
    private val viewModel: DrawingViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        drawingSurface = findViewById(R.id.drawingSurface)
        drawingToolbar = findViewById(R.id.toolbar)

        val btnConfirm = findViewById<FrameLayout>(R.id.btnConfirm)
        btnConfirm.setOnClickListener {
            // TODO: Delegate to ViewModel if needed, or keep UI logic here
            Toast.makeText(this, "正在评分...", Toast.LENGTH_SHORT).show()
        }

        setupToolbar()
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
        drawingToolbar.onDifficultySelected = { difficulty ->
            viewModel.selectDifficulty(difficulty)
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    drawingToolbar.render(state)
                    drawingSurface.setTool(state.selectedTool)
                }
            }
        }
    }
}