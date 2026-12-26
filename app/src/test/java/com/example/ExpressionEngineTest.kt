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
}
