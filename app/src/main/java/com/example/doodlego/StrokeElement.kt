package com.example.doodlego

import android.graphics.Path

/**
 * Represents a single drawing stroke.
 *
 * @property path The drawing path.
 * @property color The color of the stroke.
 * @property width The width of the stroke.
 * @property toolType The type of tool used (BRUSH or ERASER).
 */
data class StrokeElement(
    val path: Path,
    val color: Int,
    val width: Float,
    val toolType: ToolType
)
