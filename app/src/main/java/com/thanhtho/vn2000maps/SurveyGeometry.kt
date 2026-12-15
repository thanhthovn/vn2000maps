package com.thanhtho.vn2000maps

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private const val EARTH_RADIUS_METERS = 6_371_008.8

data class SurveyPoint(
    val latitude: Double,
    val longitude: Double
)

/** Great-circle distance using the haversine formula. */
internal fun distanceMeters(a: SurveyPoint, b: SurveyPoint): Double {
    val lat1 = Math.toRadians(a.latitude)
    val lat2 = Math.toRadians(b.latitude)
    val deltaLat = lat2 - lat1
    val deltaLon = Math.toRadians(b.longitude - a.longitude)

    val h = (
        sin(deltaLat / 2.0) * sin(deltaLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2.0) * sin(deltaLon / 2.0)
        ).coerceIn(0.0, 1.0)

    return 2.0 * EARTH_RADIUS_METERS * atan2(sqrt(h), sqrt(1.0 - h))
}

/** Length of the measured line; closes the final edge only for a polygon. */
internal fun calculatePerimeter(points: List<SurveyPoint>, closed: Boolean): Double {
    if (points.size < 2) return 0.0

    var total = 0.0
    for (index in 0 until points.lastIndex) {
        total += distanceMeters(points[index], points[index + 1])
    }
    if (closed && points.size >= 3) {
        total += distanceMeters(points.last(), points.first())
    }
    return total
}

/**
 * Approximate polygon area in a local equirectangular plane.
 * Intended for the initial UI stage, not cadastral/legal measurement.
 */
internal fun calculateArea(points: List<SurveyPoint>, closed: Boolean): Double {
    if (!closed || points.size < 3) return 0.0

    val originLatitude = Math.toRadians(points.map { it.latitude }.average())
    val originLongitude = Math.toRadians(points.map { it.longitude }.average())
    val cosLatitude = cos(originLatitude)

    val projected = points.map { point ->
        val x = EARTH_RADIUS_METERS *
            (Math.toRadians(point.longitude) - originLongitude) * cosLatitude
        val y = EARTH_RADIUS_METERS *
            (Math.toRadians(point.latitude) - originLatitude)
        x to y
    }

    var twiceArea = 0.0
    for (index in projected.indices) {
        val current = projected[index]
        val next = projected[(index + 1) % projected.size]
        twiceArea += current.first * next.second - next.first * current.second
    }
    return kotlin.math.abs(twiceArea) / 2.0
}
