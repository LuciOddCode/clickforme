package com.example.autoclicker.data

import kotlin.math.max
import kotlin.math.min

/**
 * Clamps floating overlay coordinates within the visible screen bounds.
 */
object ScreenBoundsClamper {

    data class Point(val x: Int, val y: Int)

    fun clamp(
        x: Int,
        y: Int,
        viewWidth: Int,
        viewHeight: Int,
        screenWidth: Int,
        screenHeight: Int
    ): Point {
        val maxX = max(0, screenWidth - max(0, viewWidth))
        val maxY = max(0, screenHeight - max(0, viewHeight))
        return Point(
            x = min(max(0, x), maxX),
            y = min(max(0, y), maxY)
        )
    }

    fun centered(
        viewWidth: Int,
        viewHeight: Int,
        screenWidth: Int,
        screenHeight: Int
    ): Point {
        return clamp(
            x = (screenWidth - viewWidth) / 2,
            y = (screenHeight - viewHeight) / 2,
            viewWidth = viewWidth,
            viewHeight = viewHeight,
            screenWidth = screenWidth,
            screenHeight = screenHeight
        )
    }
}

