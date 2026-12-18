package com.belajar.spoint.tracking

import com.belajar.spoint.model.RoutePoint
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sqrt

object RouteSmoother {

    fun shouldAcceptRoutePoint(
        lastPoint: RoutePoint?,
        candidate: RoutePoint,
        accuracyMeters: Float,
        minDistanceMeters: Double = 6.0
    ): Boolean {
        if (accuracyMeters > 24f) return false
        if (lastPoint == null) return true
        val dist = GpsDistanceProcessor.haversineMeters(
            lastPoint.latitude, lastPoint.longitude,
            candidate.latitude, candidate.longitude
        )
        return dist >= minDistanceMeters && dist <= 150.0
    }

    fun simplifyDouglasPeucker(
        points: List<RoutePoint>,
        epsilonMeters: Double = 5.0
    ): List<RoutePoint> {
        if (points.size <= 2) return points

        val avgLatRad = Math.toRadians(points.map { it.latitude }.average())
        val metersPerLat = 111132.0
        val metersPerLon = 111320.0 * cos(avgLatRad).coerceAtLeast(0.1)

        fun toMeters(p: RoutePoint, origin: RoutePoint): Pair<Double, Double> {
            val x = (p.longitude - origin.longitude) * metersPerLon
            val y = (p.latitude - origin.latitude) * metersPerLat
            return x to y
        }

        val origin = points.first()
        val xy = points.map { toMeters(it, origin) }

        fun perpendicularDist(p: Pair<Double, Double>, a: Pair<Double, Double>, b: Pair<Double, Double>): Double {
            val dx = b.first - a.first
            val dy = b.second - a.second
            val lenSq = dx * dx + dy * dy
            if (lenSq < 1e-6) {
                val px = p.first - a.first
                val py = p.second - a.second
                return sqrt(px * px + py * py)
            }
            val num = abs(dy * p.first - dx * p.second + b.first * a.second - b.second * a.first)
            return num / sqrt(lenSq)
        }

        val keep = BooleanArray(points.size)
        keep[0] = true
        keep[points.size - 1] = true

        fun recurse(start: Int, end: Int) {
            if (end <= start + 1) return
            var maxDist = 0.0
            var index = -1
            for (i in (start + 1) until end) {
                val d = perpendicularDist(xy[i], xy[start], xy[end])
                if (d > maxDist) {
                    maxDist = d
                    index = i
                }
            }
            if (maxDist > epsilonMeters && index != -1) {
                keep[index] = true
                recurse(start, index)
                recurse(index, end)
            }
        }

        recurse(0, points.size - 1)
        return points.filterIndexed { i, _ -> keep[i] }
    }

    /**
     * Projects GPS coordinates into normalized [0.1..0.9] coordinates preserving real aspect ratio.
     */
    fun normalizeToUnitBox(points: List<RoutePoint>, padding: Float = 0.12f): List<Pair<Float, Float>> {
        if (points.size < 2) return emptyList()

        val avgLatRad = Math.toRadians(points.map { it.latitude }.average())
        val cosLat = cos(avgLatRad).coerceAtLeast(0.1)

        val rawX = points.map { it.longitude * cosLat }
        val rawY = points.map { -it.latitude } // invert Y so North is up

        val minX = rawX.min()
        val maxX = rawX.max()
        val minY = rawY.min()
        val maxY = rawY.max()

        val spanX = (maxX - minX).coerceAtLeast(1e-7)
        val spanY = (maxY - minY).coerceAtLeast(1e-7)
        val maxSpan = maxOf(spanX, spanY)

        val inner = (1f - padding * 2f).coerceIn(0.2f, 0.95f)
        val offsetX = padding + ((1.0 - spanX / maxSpan) * 0.5 * inner).toFloat()
        val offsetY = padding + ((1.0 - spanY / maxSpan) * 0.5 * inner).toFloat()

        return rawX.indices.map { i ->
            val nx = offsetX + ((rawX[i] - minX) / maxSpan * inner).toFloat()
            val ny = offsetY + ((rawY[i] - minY) / maxSpan * inner).toFloat()
            nx to ny
        }
    }
}
