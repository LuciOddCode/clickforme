package com.example.autoclicker.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeedPresetTest {

    @Test
    fun `cycles through NORMAL, FAST, TURBO`() {
        assertEquals(SpeedPreset.FAST, SpeedPreset.NORMAL.next())
        assertEquals(SpeedPreset.TURBO, SpeedPreset.FAST.next())
        assertEquals(SpeedPreset.NORMAL, SpeedPreset.TURBO.next())
    }

    @Test
    fun `interval values match 150ms, 60ms, 25ms`() {
        assertEquals(150L, SpeedPreset.NORMAL.intervalMs)
        assertEquals(60L, SpeedPreset.FAST.intervalMs)
        assertEquals(25L, SpeedPreset.TURBO.intervalMs)
    }

    @Test
    fun `fromNameOrDefault falls back to NORMAL`() {
        assertEquals(SpeedPreset.NORMAL, SpeedPreset.fromNameOrDefault(null))
        assertEquals(SpeedPreset.NORMAL, SpeedPreset.fromNameOrDefault("UNKNOWN"))
        assertEquals(SpeedPreset.TURBO, SpeedPreset.fromNameOrDefault("TURBO"))
    }
}

