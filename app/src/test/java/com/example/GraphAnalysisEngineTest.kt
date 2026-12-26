package com.example

import com.example.math.AngleMode
import com.example.math.GraphAnalysisEngine
import com.example.math.GraphViewport
import com.example.math.PlotCurve
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class GraphAnalysisEngineTest {

    @Test
    fun findsQuadraticRootsExtremaAndIntegral() = runTest {
        val curve = PlotCurve("q", "f(x)", "x^2 - 4", 0, true)
        val viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 6.0, ySpan = 10.0) // [-3, 3]
        val result = GraphAnalysisEngine.analyzeCurve(curve, viewport, AngleMode.RAD)
        assertNotNull(result)
        result!!

        assertEquals(2, result.roots.size)
        assertEquals(-2.0, result.roots[0], 1e-4)
        assertEquals(2.0, result.roots[1], 1e-4)

        assertEquals(1, result.extrema.size)
        assertEquals(0.0, result.extrema[0].x, 1e-3)
        assertEquals(-4.0, result.extrema[0].y, 1e-3)
        assertTrue(!result.extrema[0].isMaximum)

        // Integral of (x^2 - 4) from -3 to 3 is [x^3/3 - 4x]_{-3}^3 = (9 - 12) - (-9 + 12) = -6
        assertEquals(-6.0, result.integral, 1e-3)
        assertEquals(-4.0, result.yIntercept, 1e-6)
        assertEquals(21, result.tableRows.size)
    }

    @Test
    fun handlesDiscontinuousFunctionSafely() = runTest {
        val curve = PlotCurve("r", "f(x)", "1/x", 1, true)
        val viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 8.0, ySpan = 8.0)
        val result = GraphAnalysisEngine.analyzeCurve(curve, viewport, AngleMode.RAD)
        assertNotNull(result)
        assertTrue(result!!.roots.isEmpty())
    }

    @Test
    fun inspectsPointCurvatureRootAndCurveIntersection() {
        val primary = PlotCurve("f", "f(x)", "a*sin(b*x)", 0, true)
        val secondary = PlotCurve("g", "g(x)", "0.35*x", 1, true)
        val viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 16.0, ySpan = 9.0)

        val inspection = GraphAnalysisEngine.inspectPoint(
            primaryCurve = primary,
            secondaryCurve = secondary,
            x = PI / 2.0,
            viewport = viewport,
            angleMode = AngleMode.RAD,
            paramA = 1.0,
            paramB = 1.0,
        )
        assertNotNull(inspection)
        inspection!!

        assertEquals(1.0, inspection.fx, 1e-5)
        assertEquals(0.0, inspection.derivative, 1e-4)
        assertEquals(-1.0, inspection.secondDerivative, 1e-2)
        assertNotNull(inspection.nearestRoot)
        // Nearest root of sin(x) to pi/2 ≈ 1.5708 is pi ≈ 3.14159 (or 0.0, equidistant; either is 1.5708 away)
        assertTrue(kotlin.math.abs(inspection.nearestRoot!! - PI) < 1e-3 || kotlin.math.abs(inspection.nearestRoot!!) < 1e-3)
        // Intersection of sin(x) = 0.35*x nearest pi/2 is ≈ 2.2389
        assertNotNull(inspection.intersectionX)
        assertEquals(2.2389, inspection.intersectionX!!, 1e-2)
        assertEquals(3, inspection.samples.size)
        assertTrue(inspection.samples[1].isCenter)
    }
}
