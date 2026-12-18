package com.belajar.spoint.tracking

/**
 * Computes workout step count from cumulative hardware TYPE_STEP_COUNTER values,
 * ignoring steps taken while the workout is paused.
 */
class StepDeltaCalculator {
    private var lastCumulativeCount: Int? = null
    var sessionSteps: Int = 0
        private set

    fun reset() {
        lastCumulativeCount = null
        sessionSteps = 0
    }

    fun onHardwareCounterValue(cumulativeSteps: Int, isRunning: Boolean): Int {
        val prev = lastCumulativeCount
        lastCumulativeCount = cumulativeSteps
        if (prev == null || !isRunning) return 0
        val delta = (cumulativeSteps - prev).coerceIn(0, 500)
        sessionSteps += delta
        return delta
    }

    fun onStepDetected(isRunning: Boolean): Int {
        if (!isRunning) return 0
        sessionSteps++
        return 1
    }
}
