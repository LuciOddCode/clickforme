package com.example.autoclicker.service

/**
 * Tracks consecutive gesture dispatch/cancellation failures and enforces the auto-stop threshold.
 */
class ClickEngineState(
    private val maxConsecutiveFailures: Int = DEFAULT_MAX_CONSECUTIVE_FAILURES
) {
    var consecutiveFailures: Int = 0
        private set

    fun onTapCompleted() {
        consecutiveFailures = 0
    }

    /**
     * Records a tap failure or cancellation.
     * @return true if the consecutive failure limit has been reached and clicking should stop.
     */
    fun onTapFailed(): Boolean {
        consecutiveFailures += 1
        return consecutiveFailures >= maxConsecutiveFailures
    }

    fun reset() {
        consecutiveFailures = 0
    }

    companion object {
        const val DEFAULT_MAX_CONSECUTIVE_FAILURES = 5
    }
}

