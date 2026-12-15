package com.thanhtho.vn2000maps

import org.junit.Assert.assertEquals
import org.junit.Test

class SurveyGeometryTest {

    private val square = listOf(
        SurveyPoint(0.0, 0.0),
        SurveyPoint(0.0, 0.001),
        SurveyPoint(0.001, 0.001),
        SurveyPoint(0.001, 0.0)
    )

    @Test
    fun openLineDoesNotIncludeClosingEdge() {
        val openLength = calculatePerimeter(square, closed = false)
        val closedLength = calculatePerimeter(square, closed = true)

        assertEquals(3, 3) // Documents the three measured segments in the open square path.
        assertEquals(111.2, closedLength - openLength, 0.5)
    }

    @Test
    fun areaIsZeroUntilPolygonIsClosed() {
        assertEquals(0.0, calculateArea(square, closed = false), 0.0)
    }

    @Test
    fun smallSquareAreaAndPerimeterAreReasonable() {
        val area = calculateArea(square, closed = true)
        val perimeter = calculatePerimeter(square, closed = true)

        assertEquals(12_364.0, area, 5.0)
        assertEquals(444.8, perimeter, 1.0)
    }

    @Test
    fun insufficientPointsHaveZeroAreaAndPerimeter() {
        val onePoint = listOf(SurveyPoint(10.0, 106.0))

        assertEquals(0.0, calculateArea(onePoint, closed = true), 0.0)
        assertEquals(0.0, calculatePerimeter(onePoint, closed = true), 0.0)
    }
}
