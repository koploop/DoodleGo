package com.example.doodlego

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

/**
 * 圆形光谱色板自定义 View
 * 支持点击或滑动选择颜色
 */
class ColorWheelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val selectorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 8f
    }
    
    private var centerX = 0f
    private var centerY = 0f
    private var radius = 0f
    
    // 当前选中的颜色
    var selectedColor: Int = Color.RED
        private set
        
    // 颜色选择回调
    var onColorSelected: ((Int) -> Unit)? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        centerX = w / 2f
        centerY = h / 2f
        radius = min(centerX, centerY) * 0.9f
        
        // 创建扫描渐变渲染器 (SweepGradient) 模拟光谱
        // 颜色顺序：红 -> 黄 -> 绿 -> 青 -> 蓝 -> 洋红 -> 红
        val colors = intArrayOf(
            Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN,
            Color.BLUE, Color.MAGENTA, Color.RED
        )
        // SweepGradient 默认从 3 点钟方向开始，为了让红色在顶部，可以旋转画布或者调整 shader
        val sweepGradient = SweepGradient(centerX, centerY, colors, null)
        colorPaint.shader = sweepGradient
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        
        // 绘制彩色圆盘
        canvas.drawCircle(centerX, centerY, radius, colorPaint)
        
        // 绘制白色边框
        canvas.drawCircle(centerX, centerY, radius, selectorPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val x = event.x - centerX
        val y = event.y - centerY
        val distance = sqrt(x * x + y * y)

        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (distance <= radius) {
                    updateColorFromCoordinates(x, y)
                    return true
                }
            }
            MotionEvent.ACTION_UP -> {
                 if (distance <= radius) {
                    updateColorFromCoordinates(x, y)
                    performClick() // 为了无障碍支持
                    return true
                 }
            }
        }
        return false // 如果点击在圆外，不消费事件，允许上层容器处理（例如点击空白隐藏）
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun updateColorFromCoordinates(x: Float, y: Float) {
        // 计算角度 (0 - 360)
        var angle = Math.toDegrees(atan2(y.toDouble(), x.toDouble())).toFloat()
        if (angle < 0) angle += 360f
        
        // 根据角度获取颜色
        selectedColor = getColorFromAngle(angle)
        onColorSelected?.invoke(selectedColor)
        invalidate()
    }

    private fun getColorFromAngle(angle: Float): Int {
        val hsv = floatArrayOf(angle, 1f, 1f)
        return Color.HSVToColor(hsv)
    }
}