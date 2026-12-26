package com.example

import com.example.math.AngleMode
import com.example.math.ExpressionEngine
import com.example.math.ParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

class ExpressionEngineTest {

    @Test
    fun evaluatesBasicAndImplicitMultiplication() {
        assertEquals(14.0, ExpressionEngine.evaluateScalar("2 + 3 * 4").getOrThrow(), 1e-9)
        assertEquals(6.0, ExpressionEngine.evaluateScalar("2(1 + 2)").getOrThrow(), 1e-9)
        val parsed = ExpressionEngine.parse("2x + 1") as ParseResult.Success
        assertEquals(7.0, parsed.expression.evaluate(3.0), 1e-9)
    }

    @Test
    fun evaluatesTrigWithTanSqrtAndAngleModes() {
        assertEquals(0.5, ExpressionEngine.evaluateScalar("sin(30)", AngleMode.DEG).getOrThrow(), 1e-6)
        assertEquals(1.0, ExpressionEngine.evaluateScalar("tan(45)", AngleMode.DEG).getOrThrow(), 1e-6)
        assertEquals(3.0, ExpressionEngine.evaluateScalar("sqrt(9)").getOrThrow(), 1e-9)
        assertEquals(0.0, ExpressionEngine.evaluateScalar("cos(pi/2)", AngleMode.RAD).getOrThrow(), 1e-6)
        assertEquals(PI, ExpressionEngine.evaluateScalar("pi").getOrThrow(), 1e-9)
    }

    @Test
    fun evaluatesTimeVariableWithoutCorruptingFunctions() {
        val parsed = ExpressionEngine.parse("exp(-0.2*t)*sin(t)") as ParseResult.Success
        val value = parsed.expression.evaluate(PI / 2.0, AngleMode.RAD)
        assertTrue(value.isFinite() && value > 0.7 && value < 0.8)
    }

    @Test
    fun computesNumericalDerivativeAndHandlesDiscontinuities() {
        val quad = ExpressionEngine.parse("x^2") as ParseResult.Success
        assertEquals(6.0, quad.expression.derivativeAt(3.0), 1e-4)

        val recip = ExpressionEngine.parse("1/x") as ParseResult.Success
        assertTrue(recip.expression.evaluate(0.0).isNaN())
    }

    @Test
    fun evaluatesParametricCurveAndSecondDerivative() {
        val wave = ExpressionEngine.parse("y = a*sin(b*x)") as ParseResult.Success
        // With a = 2.5, b = 2.0 at x = pi/4 -> 2.5 * sin(pi/2) = 2.5
        val y = wave.expression.evaluate(x = PI / 4.0, angleMode = AngleMode.RAD, a = 2.5, b = 2.0)
        assertEquals(2.5, y, 1e-6)
        // d2/dx2 [2.5 * sin(2x)] at x = pi/4 is -2.5 * 4 * sin(pi/2) = -10.0
        val d2y = wave.expression.secondDerivativeAt(x = PI / 4.0, angleMode = AngleMode.RAD, a = 2.5, b = 2.0)
        assertEquals(-10.0, d2y, 1e-2)
    }

    @Test
    fun evaluatesTwoArgFunctionsAndEquationNormalization() {
        assertEquals(1.5, ExpressionEngine.evaluateScalar("min(1.5, 4)").getOrThrow(), 1e-9)
        assertEquals(4.0, ExpressionEngine.evaluateScalar("max(1.5, 4)").getOrThrow(), 1e-9)
        val eq = ExpressionEngine.parse("x^2 - 1 = 3") as ParseResult.Success
        assertEquals(0.0, eq.expression.evaluate(2.0), 1e-9)
    }
}
