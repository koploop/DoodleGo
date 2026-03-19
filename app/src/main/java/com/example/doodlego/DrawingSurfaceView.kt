package com.example.doodlego

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.Log
import android.util.AttributeSet
import android.util.Size
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import display.interactive.accelerate.AccelerateAddr
import display.interactive.accelerate.AccelerateCanvas
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.abs

class DrawingSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {

    // 绘制命令事件
    private sealed class DrawCommand {
        data class StartStroke(val x: Float, val y: Float, val tool: ToolType, val color: Int, val width: Float) : DrawCommand()
        data class MoveStroke(val x: Float, val y: Float) : DrawCommand()
        data class EndStroke(val x: Float, val y: Float) : DrawCommand()
        object Clear : DrawCommand()
        data class Resize(val width: Int, val height: Int) : DrawCommand()
    }

    private val commandQueue = ConcurrentLinkedQueue<DrawCommand>()
    private var renderThread: RenderThread? = null

    // UI Thread State
    private var currentToolType = ToolType.BRUSH
    private var currentColor = Color.BLACK
    private var currentStrokeWidth = 12f

    // Accelerate Module
    private var accelerateCanvas: AccelerateCanvas? = null
    private var uiLastX = 0f
    private var uiLastY = 0f
    private var uiCurveEndX = 0f
    private var uiCurveEndY = 0f
    private val touchTolerance = 4f
    private var accelerateReady = false
    @Volatile
    private var eraserIndicatorVisible = false
    @Volatile
    private var eraserIndicatorX = 0f
    @Volatile
    private var eraserIndicatorY = 0f
    
    // UI Thread Paint for Acceleration Layer
    private val uiPaint = Paint().apply {
        isAntiAlias = true
        isDither = true
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 12f
    }
    private val eraserIndicatorFillPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = Color.argb(120, 0, 0, 0)
    }
    private val eraserIndicatorStrokePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.STROKE
        strokeWidth = 3f
        color = Color.BLACK
    }
    
    // Clear Acceleration Layer Runnable
    private val clearRunnable = Runnable {
        AccelerateAddr.clearVopByJar()
    }

    // 持有 Bitmap 以在 Surface 生命周期变化时保留数据
    // 注意：该 Bitmap 主要由 RenderThread 写入
    @Volatile
    private var extraBitmap: Bitmap? = null

    init {
        holder.addCallback(this)
        val metrics = resources.displayMetrics
        initializeAccelerateCanvas(metrics.widthPixels, metrics.heightPixels)
    }

    fun setTool(toolType: ToolType, color: Int = Color.BLACK, eraserSize: EraserSize = EraserSize.MEDIUM) {
        currentToolType = toolType
        currentColor = color
        currentStrokeWidth = when (toolType) {
            ToolType.BRUSH -> 12f
            ToolType.ERASER -> eraserSize.strokeWidth
        }

        uiPaint.color = currentColor
        uiPaint.strokeWidth = currentStrokeWidth
        if (toolType == ToolType.ERASER) {
            removeCallbacks(clearRunnable)
            AccelerateAddr.clearVopByJar()
        } else {
            eraserIndicatorVisible = false
        }
    }

    fun clear() {
        commandQueue.add(DrawCommand.Clear)
        // Also clear accelerate layer immediately
        removeCallbacks(clearRunnable)
        AccelerateAddr.clearVopByJar()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        renderThread = RenderThread(holder, commandQueue).apply {
            start()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        commandQueue.add(DrawCommand.Resize(width, height))
        initializeAccelerateCanvas(width, height)
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        renderThread?.stopRendering()
        try {
            renderThread?.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
        renderThread = null
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        val x = event.x
        val y = event.y

        when (action) {
            MotionEvent.ACTION_DOWN -> {
                removeCallbacks(clearRunnable)
                
                uiLastX = x
                uiLastY = y
                uiCurveEndX = x
                uiCurveEndY = y
                if (currentToolType == ToolType.ERASER) {
                    eraserIndicatorX = x
                    eraserIndicatorY = y
                    eraserIndicatorVisible = true
                }
                
                commandQueue.add(DrawCommand.StartStroke(x, y, currentToolType, currentColor, currentStrokeWidth))
            }
            MotionEvent.ACTION_MOVE -> {
                if (currentToolType == ToolType.ERASER) {
                    eraserIndicatorX = x
                    eraserIndicatorY = y
                    eraserIndicatorVisible = true
                }
                val historySize = event.historySize
                for (i in 0 until historySize) {
                    val historicalX = event.getHistoricalX(i)
                    val historicalY = event.getHistoricalY(i)
                    if (shouldUseAccelerateLayer()) {
                        drawAccelerateMove(historicalX, historicalY)
                    }
                    processMove(historicalX, historicalY)
                    commandQueue.add(DrawCommand.MoveStroke(historicalX, historicalY))
                }
                if (shouldUseAccelerateLayer()) {
                    drawAccelerateMove(x, y)
                }
                processMove(x, y)
                commandQueue.add(DrawCommand.MoveStroke(x, y))
            }
            MotionEvent.ACTION_UP -> {
                eraserIndicatorVisible = false
                if (shouldUseAccelerateLayer()) {
                    drawAccelerateLine(uiCurveEndX, uiCurveEndY, x, y)
                }
                
                commandQueue.add(DrawCommand.EndStroke(x, y))
                
                if (shouldUseAccelerateLayer()) {
                    postDelayed(clearRunnable, 300)
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                eraserIndicatorVisible = false
            }
        }
        return true
    }

    private fun shouldUseAccelerateLayer(): Boolean {
        return accelerateReady && currentToolType == ToolType.BRUSH
    }

    private fun initializeAccelerateCanvas(width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        try {
            accelerateCanvas = AccelerateCanvas(context, Size(width, height))
            accelerateReady = true
        } catch (e: Exception) {
            accelerateReady = false
            Log.e("DrawingSurfaceView", "accelerateCanvas init failed", e)
        }
    }

    private fun drawAccelerateLine(startX: Float, startY: Float, endX: Float, endY: Float) {
        if (!accelerateReady) return
        try {
            accelerateCanvas?.accelerateCanvas?.drawLine(startX, startY, endX, endY, uiPaint)
        } catch (e: Exception) {
            accelerateReady = false
            Log.e("DrawingSurfaceView", "drawAccelerateLine failed", e)
        }
    }

    private fun drawAccelerateMove(x: Float, y: Float) {
        if (!accelerateReady) return
        val cx = (x + uiLastX) / 2
        val cy = (y + uiLastY) / 2
        try {
            accelerateCanvas?.accelerateCanvas?.let { canvas ->
                val tempPath = Path()
                tempPath.moveTo(uiCurveEndX, uiCurveEndY)
                tempPath.quadTo(uiLastX, uiLastY, cx, cy)
                canvas.drawPath(tempPath, uiPaint)
            }
            uiCurveEndX = cx
            uiCurveEndY = cy
            uiLastX = x
            uiLastY = y
        } catch (e: Exception) {
            accelerateReady = false
            Log.e("DrawingSurfaceView", "drawAccelerateMove failed", e)
        }
    }

    private fun processMove(x: Float, y: Float) {
        val dx = abs(x - uiLastX)
        val dy = abs(y - uiLastY)
        if (dx >= touchTolerance || dy >= touchTolerance) {
            uiLastX = x
            uiLastY = y
        }
    }

    private inner class RenderThread(
        private val surfaceHolder: SurfaceHolder,
        private val queue: ConcurrentLinkedQueue<DrawCommand>
    ) : Thread() {

        @Volatile
        private var running = true

        // Render Thread State
        // extraBitmap 由外部类持有，RenderThread 仅持有 Canvas
        private var extraCanvas: Canvas? = null
        private var currentStroke: StrokeElement? = null
        private var currentPath = Path()
        
        // Path logic state
        private var lastX = 0f
        private var lastY = 0f
        private val touchTolerance = 4f

        private val paint = Paint().apply {
            isAntiAlias = true
            isDither = true
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
        }

        fun stopRendering() {
            running = false
        }

        override fun run() {
            while (running) {
                // 1. Process all pending commands
                processCommands()

                // 2. Draw frame
                drawFrame()
            }
        }

        private fun processCommands() {
            while (!queue.isEmpty()) {
                val cmd = queue.poll() ?: break
                when (cmd) {
                    is DrawCommand.Resize -> handleResize(cmd.width, cmd.height)
                    is DrawCommand.StartStroke -> handleStart(cmd)
                    is DrawCommand.MoveStroke -> handleMove(cmd)
                    is DrawCommand.EndStroke -> handleEnd(cmd)
                    is DrawCommand.Clear -> handleClear()
                }
            }
        }

        private fun handleResize(width: Int, height: Int) {
            // 如果已有 Bitmap 且大小符合，无需做任何事，只需确保 Canvas 存在
            if (extraBitmap != null && extraBitmap!!.width == width && extraBitmap!!.height == height) {
                if (extraCanvas == null) {
                    extraCanvas = Canvas(extraBitmap!!)
                }
                return
            }

            // 否则，创建新 Bitmap
            val newBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val newCanvas = Canvas(newBitmap)
            newCanvas.drawColor(Color.TRANSPARENT)

            // 恢复旧数据
            extraBitmap?.let { old ->
                newCanvas.drawBitmap(old, 0f, 0f, null)
            }

            extraBitmap = newBitmap
            extraCanvas = newCanvas
        }

        private fun handleStart(cmd: DrawCommand.StartStroke) {
            currentPath.reset()
            currentPath.moveTo(cmd.x, cmd.y)
            lastX = cmd.x
            lastY = cmd.y
            
            val strokeColor = if (cmd.tool == ToolType.ERASER) Color.WHITE else cmd.color
            
            currentStroke = StrokeElement(
                path = currentPath,
                color = strokeColor,
                width = cmd.width,
                toolType = cmd.tool
            )
        }

        private fun handleMove(cmd: DrawCommand.MoveStroke) {
            val dx = abs(cmd.x - lastX)
            val dy = abs(cmd.y - lastY)
            if (dx >= touchTolerance || dy >= touchTolerance) {
                val cx = (cmd.x + lastX) / 2
                val cy = (cmd.y + lastY) / 2
                currentPath.quadTo(lastX, lastY, cx, cy)
                lastX = cmd.x
                lastY = cmd.y
            }
        }

        private fun handleEnd(cmd: DrawCommand.EndStroke) {
            currentPath.lineTo(cmd.x, cmd.y)
            
            // Commit to bitmap
            extraCanvas?.let { canvas ->
                currentStroke?.let { stroke ->
                    paint.color = stroke.color
                    paint.strokeWidth = stroke.width
                    canvas.drawPath(stroke.path, paint)
                }
            }
            
            currentStroke = null
            currentPath.reset()
        }

        private fun handleClear() {
            extraCanvas?.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        }

        private fun drawFrame() {
            var canvas: Canvas? = null
            try {
                // 尝试使用 lockHardwareCanvas 可能会在某些设备上出问题或不支持所有绘制操作
                // 且对于 SurfaceView，lockCanvas() 配合 RenderThread 已经足够高效
                // 回退到 lockCanvas() 兼容性更好
                canvas = surfaceHolder.lockCanvas()
                if (canvas != null) {
                    // 1. Draw White Background
                    canvas.drawColor(Color.WHITE)

                    // 2. Draw History Bitmap
                    extraBitmap?.let {
                        canvas.drawBitmap(it, 0f, 0f, null)
                    }

                    // 3. Draw Current Stroke
                    currentStroke?.let { stroke ->
                        paint.color = stroke.color
                        paint.strokeWidth = stroke.width
                        canvas.drawPath(stroke.path, paint)
                    }
                    if (eraserIndicatorVisible && currentToolType == ToolType.ERASER) {
                        val radius = currentStrokeWidth / 2f
                        canvas.drawCircle(eraserIndicatorX, eraserIndicatorY, radius, eraserIndicatorFillPaint)
                        canvas.drawCircle(eraserIndicatorX, eraserIndicatorY, radius, eraserIndicatorStrokePaint)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                if (canvas != null) {
                    try {
                        surfaceHolder.unlockCanvasAndPost(canvas)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        }
    }
}
