package com.belajar.spoint.tracking

import com.belajar.spoint.data.UpdateClassifier
import com.belajar.spoint.data.UpdateLevel
import com.belajar.spoint.model.RoutePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StadiaV13FeaturesTest {

    @Test
    fun updateClassifier_distinguishesNoneMinorPatchAndMajorRecommended() {
        assertEquals(UpdateLevel.NONE, UpdateClassifier.classifyUpdate("1.3.0", "v1.3.0"))
        assertEquals(UpdateLevel.NONE, UpdateClassifier.classifyUpdate("1.3.0", "v1.2.4"))
        assertEquals(UpdateLevel.MINOR_PATCH, UpdateClassifier.classifyUpdate("1.3.0", "v1.3.1"))
        assertEquals(UpdateLevel.MAJOR_RECOMMENDED, UpdateClassifier.classifyUpdate("1.3.0", "v1.4.0"))
        assertEquals(UpdateLevel.MAJOR_RECOMMENDED, UpdateClassifier.classifyUpdate("1.3.0", "v2.0.0"))
        assertEquals(UpdateLevel.MAJOR_RECOMMENDED, UpdateClassifier.classifyUpdate("1.3.0", "v1.3.5"))
    }

    @Test
    fun routeSmoother_simplifiesCollinearNoiseAndNormalizesToBox() {
        // Straight Eastward path with tiny 1m GPS jitter on middle point -> should simplify down to 2 endpoints
        val points = listOf(
            RoutePoint(-6.20000, 106.80000),
            RoutePoint(-6.20001, 106.80050),
            RoutePoint(-6.20000, 106.80100)
        )
        val simplified = RouteSmoother.simplifyDouglasPeucker(points, epsilonMeters = 5.0)
        assertEquals(2, simplified.size)

        val normalized = RouteSmoother.normalizeToUnitBox(
            listOf(
                RoutePoint(-6.20000, 106.80000),
                RoutePoint(-6.20100, 106.80100),
                RoutePoint(-6.20200, 106.80050)
            )
        )
        assertEquals(3, normalized.size)
        normalized.forEach { (x, y) ->
            assertTrue("x=$x should be inside [0.1, 0.9]", x in 0.1f..0.9f)
            assertTrue("y=$y should be inside [0.1, 0.9]", y in 0.1f..0.9f)
        }
    }

    @Test
    fun routeSmoother_rejectsLowAccuracyAndTinyJitter() {
        val last = RoutePoint(-6.20000, 106.80000)
        // Accuracy 35m (> 24m) must be rejected
        assertFalse(RouteSmoother.shouldAcceptRoutePoint(last, RoutePoint(-6.20010, 106.80010), 35f))
        // 2m step (< 6m) must be rejected
        assertFalse(RouteSmoother.shouldAcceptRoutePoint(last, RoutePoint(-6.200018, 106.80000), 12f))
        // 15m step with 12m accuracy must be accepted
        assertTrue(RouteSmoother.shouldAcceptRoutePoint(last, RoutePoint(-6.20014, 106.80000), 12f))
    }

    @Test
    fun stepDeltaCalculator_countsOnlyWhileRunning() {
        val calc = StepDeltaCalculator()
        assertEquals(0, calc.onHardwareCounterValue(1000, isRunning = true)) // baseline
        assertEquals(25, calc.onHardwareCounterValue(1025, isRunning = true))
        // Steps while paused must NOT be added to sessionSteps
        assertEquals(0, calc.onHardwareCounterValue(1060, isRunning = false))
        assertEquals(15, calc.onHardwareCounterValue(1075, isRunning = true))
        assertEquals(40, calc.sessionSteps)
    }
}
