package com.example.autoclicker.data

import org.junit.Assert.assertEquals
import org.junit.Test

class ScreenBoundsClamperTest {

    @Test
    fun `clamps negative coordinates to zero`() {
        val result = ScreenBoundsClamper.clamp(
            x = -40,
            y = -15,
            viewWidth = 100,
            viewHeight = 100,
            screenWidth = 1080,
            screenHeight = 1920
        )
        assertEquals(ScreenBoundsClamper.Point(0, 0), result)
    }

    @Test
    fun `clamps coordinates beyond screen bounds`() {
        val result = ScreenBoundsClamper.clamp(
            x = 2000,
            y = 3000,
            viewWidth = 100,
            viewHeight = 100,
            screenWidth = 1080,
            screenHeight = 1920
        )
        assertEquals(ScreenBoundsClamper.Point(980, 1820), result)
    }

    @Test
    fun `centered places view at screen midpoint`() {
        val result = ScreenBoundsClamper.centered(
            viewWidth = 100,
            viewHeight = 100,
            screenWidth = 1080,
            screenHeight = 1920
        )
        assertEquals(ScreenBoundsClamper.Point(490, 910), result)
    }
}

