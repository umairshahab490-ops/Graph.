package com.example

import com.example.math.AngleMode
import com.example.math.EquationScannerEngine
import com.example.math.ExpressionEngine
import com.example.math.GraphAnalysisEngine
import com.example.math.GraphViewport
import com.example.math.NumberFormatMode
import com.example.math.ParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RegressionTest {
    private fun value(text: String) = ExpressionEngine.evaluateScalar(text).getOrThrow()

    private fun analyze(text: String, viewport: GraphViewport) =
        GraphAnalysisEngine.analyzeCompiled(
            "id", "f", text,
            (ExpressionEngine.parse(text) as ParseResult.Success).expression,
            viewport, AngleMode.RAD,
        )

    @Test
    fun scientificNotationAndReuse() {
        assertEquals(2000.0, value("2e3"), 1e-9)
        assertEquals(0.015, value("1.5e-2"), 1e-12)
        assertEquals(2 * Math.E, value("2e"), 1e-12)
        for (v in listOf(25_000_000.0, 1e-5, 2.5e20, -3e-12)) {
            assertEquals(v + 1, value(ExpressionEngine.toInputString(v) + "+1"), 1e-9 * (1 + Math.abs(v)))
        }
    }

    @Test
    fun absoluteValueDepthAndSmallDivisors() {
        assertEquals(1.0, value("||1-4|-2|"), 1e-12)
        assertEquals(6.0, value("2|-3|"), 1e-12)
        assertEquals(1e13, value("1/(10^-13)"), 1.0)
        assertTrue(ExpressionEngine.parse("(".repeat(100000) + "1") is ParseResult.Error)
        assertTrue(ExpressionEngine.parse("|x") is ParseResult.Error)
    }

    @Test
    fun fractionsMarkApproximations() {
        fun frac(v: Double, pi: Boolean) = ExpressionEngine.formatValue(v, NumberFormatMode.FRAC, allowPi = pi)
        assertEquals("π", frac(Math.PI, true))
        assertEquals("63/20", frac(3.15, true))
        assertEquals("≈22/7", frac(Math.PI, false))
    }

    @Test
    fun rootsAndIntegrals() {
        val steep = analyze("100*x-50", GraphViewport(0.0, 0.0, 200.0, 10.0))
        assertEquals(1, steep.roots.size)
        assertEquals(0.5, steep.roots[0], 1e-6)
        assertTrue(analyze("1/(x-0.01)", GraphViewport(0.0, 0.0, 16.0, 9.0)).roots.isEmpty())
        assertTrue(analyze("1/(x-0.01)", GraphViewport(0.0, 0.0, 16.0, 9.0)).integral.isNaN())
        assertTrue(analyze("1/(x-0.01)^2", GraphViewport(0.0, 0.0, 16.0, 9.0)).integral.isNaN())
        assertEquals(0.0, analyze("floor(x)-0.5", GraphViewport(1.0, 0.0, 1.0, 9.0)).roots.size.toDouble(), 0.0)
        assertEquals(16.0 / 3, analyze("x^2", GraphViewport(0.0, 0.0, 4.0, 9.0)).integral, 1e-6)
    }

    @Test
    fun scannerKeepsTheExpression() {
        fun first(line: String) = EquationScannerEngine.extractCandidates(line).firstOrNull()?.expression
        assertEquals("x^2-4", first("Plot x^2 - 4"))
        assertEquals("x^2-5x+6=0", first("Solve x^2-5x+6=0"))
        assertEquals("sin(x)", first("Graph sin(x)"))
        assertEquals("x^2+1", first("Example 3.1: y = x^2 + 1"))
        assertEquals("x^2+1", first("Question 5 y = x^2 + 1"))
        assertEquals("exp(x)", first("exp(x)"))
    }
}
