package com.example.doodlego

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.abs

class DrawingSurfaceView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : SurfaceView(context, attrs, defStyleAttr), SurfaceHolder.Callback {

    private var extraBitmap: Bitmap? = null
    private var extraCanvas: Canvas? = null

    private var path = Path()
    private val paint = Paint().apply {
        color = Color.BLACK
        isAntiAlias = true
        isDither = true
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 12f
    }

    fun setTool(toolType: ToolType) {
        when (toolType) {
            ToolType.BRUSH -> {
                paint.color = Color.BLACK
                paint.strokeWidth = 12f
                paint.xfermode = null
            }
            ToolType.ERASER -> {
                paint.color = Color.WHITE
                paint.strokeWidth = 24f // Eraser usually bigger
                // paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) // Optional if we want true transparency
            }
        }
    }

    private var motionTouchEventX = 0f
    private var motionTouchEventY = 0f
    private var currentX = 0f
    private var currentY = 0f
    private val touchTolerance = 4f

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (extraBitmap == null) {
            extraBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            extraCanvas = Canvas(extraBitmap!!)
            extraCanvas?.drawColor(Color.TRANSPARENT)
        }
        drawCanvas()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        val newBitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val newCanvas = Canvas(newBitmap)
        newCanvas.drawColor(Color.TRANSPARENT)
        
        extraBitmap?.let {
            newCanvas.drawBitmap(it, 0f, 0f, null)
        }
        
        extraBitmap = newBitmap
        extraCanvas = newCanvas
        drawCanvas()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        // Cleanup if needed
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        motionTouchEventX = event.x
        motionTouchEventY = event.y

        when (event.action) {
            MotionEvent.ACTION_DOWN -> touchStart()
            MotionEvent.ACTION_MOVE -> touchMove()
            MotionEvent.ACTION_UP -> touchUp()
        }
        return true
    }

    private fun touchStart() {
        path.reset()
        path.moveTo(motionTouchEventX, motionTouchEventY)
        currentX = motionTouchEventX
        currentY = motionTouchEventY
    }

    private fun touchMove() {
        val dx = abs(motionTouchEventX - currentX)
        val dy = abs(motionTouchEventY - currentY)
        if (dx >= touchTolerance || dy >= touchTolerance) {
            // QuadTo points from previous (currentX,Y) to midpoint between previous and new
            val cx = (motionTouchEventX + currentX) / 2
            val cy = (motionTouchEventY + currentY) / 2
            
            path.quadTo(currentX, currentY, cx, cy)
            
            // Draw the path to the bitmap
            extraCanvas?.drawPath(path, paint)
            
            // Reset path to start from where we left off (the midpoint)
            path.reset()
            path.moveTo(cx, cy)
            
            // Update current coordinates to the new touch point (which acts as the control point for the next segment)
            currentX = motionTouchEventX
            currentY = motionTouchEventY
            
            drawCanvas()
        }
    }

    private fun touchUp() {
        // Draw the remaining line to the final point
        path.lineTo(motionTouchEventX, motionTouchEventY)
        extraCanvas?.drawPath(path, paint)
        path.reset()
        drawCanvas()
    }

    private fun drawCanvas() {
        val canvas = holder.lockCanvas() ?: return
        try {
            // Fill with white background
            canvas.drawColor(Color.WHITE)
            extraBitmap?.let {
                canvas.drawBitmap(it, 0f, 0f, null)
            }
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
    }

    fun clear() {
        extraCanvas?.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)
        drawCanvas()
    }
}