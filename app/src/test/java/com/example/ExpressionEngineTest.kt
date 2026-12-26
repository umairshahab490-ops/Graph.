package com.example

import com.example.math.AngleMode
import com.example.math.ExpressionEngine
import com.example.math.InequalityOp
import com.example.math.NumberFormatMode
import com.example.math.ParseResult
import com.example.math.ParsedRelation
import com.example.math.PhysicsCurriculumCatalog
import com.example.math.RelationParseResult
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

    @Test
    fun parsesAllRelationKinds() {
        val yOfX = ExpressionEngine.parseRelation("y = sin(x)") as RelationParseResult.Success
        assertTrue(yOfX.relation is ParsedRelation.YOfX)

        val xOfY = ExpressionEngine.parseRelation("x = y^2 - 1") as RelationParseResult.Success
        val xRel = xOfY.relation as ParsedRelation.XOfY
        assertEquals(3.0, xRel.expression.evaluate(x = 0.0, y = 2.0), 1e-9)

        val zOfXY = ExpressionEngine.parseRelation("z = sin(x)*cos(y)") as RelationParseResult.Success
        val zRel = zOfXY.relation as ParsedRelation.ZOfXY
        assertEquals(0.0, zRel.expression.evaluate(x = 0.0, y = 0.0), 1e-9)

        val implicit = ExpressionEngine.parseRelation("x^2 + y^2 = 9") as RelationParseResult.Success
        val impRel = implicit.relation as ParsedRelation.Implicit
        assertEquals(0.0, impRel.diffExpression.evaluate(x = 3.0, y = 0.0), 1e-9)

        val ineq = ExpressionEngine.parseRelation("y <= x^2 + 1") as RelationParseResult.Success
        val ineqRel = ineq.relation as ParsedRelation.Inequality
        assertEquals(InequalityOp.LE, ineqRel.op)
        assertTrue(ineqRel.diffExpression.evaluate(x = 0.0, y = 0.5) < 0.0)
    }

    @Test
    fun formatsDecimalsFractionsAndPiMultiples() {
        assertEquals("0.5000", ExpressionEngine.formatValue(0.5, NumberFormatMode.DEC, decimals = 4))
        assertEquals("1/2", ExpressionEngine.formatValue(0.5, NumberFormatMode.FRAC))
        assertEquals("-3/4", ExpressionEngine.formatValue(-0.75, NumberFormatMode.FRAC))
        assertEquals(
            "π/2",
            ExpressionEngine.formatValue(
                value = PI / 2.0,
                formatMode = NumberFormatMode.FRAC,
                allowPi = true,
                angleMode = AngleMode.RAD,
            )
        )
    }

    @Test
    fun evaluatesPhysicsVariablesAndCurriculumCatalog() {
        val projectile = ExpressionEngine.parse("v0*sin(theta)*x - 0.5*g*x^2") as ParseResult.Success
        val thetaRad = PI / 4.0
        val yAt1 = projectile.expression.evaluate(
            x = 1.0,
            angleMode = AngleMode.RAD,
            v0 = 20.0,
            theta = thetaRad,
            g = 9.81,
        )
        assertEquals(20.0 * kotlin.math.sin(thetaRad) - 0.5 * 9.81, yAt1, 1e-6)

        assertEquals(24, PhysicsCurriculumCatalog.allPresets.size)
        PhysicsCurriculumCatalog.allPresets.forEach { preset ->
            val parsed = ExpressionEngine.parseRelation(preset.expression)
            assertTrue("Preset ${preset.id} failed to parse", parsed is RelationParseResult.Success)
        }
    }
}
