package com.belajar.spoint.tracking

import com.belajar.spoint.data.UpdateClassifier
import com.belajar.spoint.data.UpdateLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class StadiaV13FeaturesTest {

    @Test
    fun updateClassifier_distinguishesNoneMinorPatchAndMajorRecommended() {
        assertEquals(UpdateLevel.NONE, UpdateClassifier.classifyUpdate("1.3.1", "v1.3.1"))
        assertEquals(UpdateLevel.NONE, UpdateClassifier.classifyUpdate("1.3.1", "v1.3.0"))
        assertEquals(UpdateLevel.MINOR_PATCH, UpdateClassifier.classifyUpdate("1.3.1", "v1.3.2"))
        assertEquals(UpdateLevel.MAJOR_RECOMMENDED, UpdateClassifier.classifyUpdate("1.3.1", "v1.4.0"))
        assertEquals(UpdateLevel.MAJOR_RECOMMENDED, UpdateClassifier.classifyUpdate("1.3.1", "v2.0.0"))
        assertEquals(UpdateLevel.MAJOR_RECOMMENDED, UpdateClassifier.classifyUpdate("1.3.1", "v1.3.6"))
    }

    @Test
    fun stepDeltaCalculator_countsOnlyWhileRunning() {
        val calc = StepDeltaCalculator()
        assertEquals(0, calc.onHardwareCounterValue(1000, isRunning = true))
        assertEquals(25, calc.onHardwareCounterValue(1025, isRunning = true))
        assertEquals(0, calc.onHardwareCounterValue(1060, isRunning = false))
        assertEquals(15, calc.onHardwareCounterValue(1075, isRunning = true))
        assertEquals(40, calc.sessionSteps)
    }
}
