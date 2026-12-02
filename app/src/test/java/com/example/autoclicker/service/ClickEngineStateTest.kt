package com.example.autoclicker.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickEngineStateTest {

    @Test
    fun `auto-stops after 5 consecutive failures`() {
        val state = ClickEngineState()

        repeat(4) {
            assertFalse(state.onTapFailed())
        }
        assertEquals(4, state.consecutiveFailures)
        assertTrue(state.onTapFailed())
        assertEquals(5, state.consecutiveFailures)
    }

    @Test
    fun `successful tap resets consecutive failure count`() {
        val state = ClickEngineState()

        repeat(4) {
            assertFalse(state.onTapFailed())
        }
        state.onTapCompleted()
        assertEquals(0, state.consecutiveFailures)

        assertFalse(state.onTapFailed())
        assertEquals(1, state.consecutiveFailures)
    }
}

