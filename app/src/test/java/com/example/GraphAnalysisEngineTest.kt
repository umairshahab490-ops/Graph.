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
}
