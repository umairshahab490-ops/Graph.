package com.example

import com.example.math.EquationScannerEngine
import com.example.math.ExpressionEngine
import com.example.math.ParsedRelation
import com.example.math.RelationParseResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EquationScannerEngineTest {

    @Test
    fun extractsMultipleEquationsFromTextbookPageAndRejectsProse() {
        val pageOcr = """
            Chapter 4: Trigonometric & Polynomial Graphs
            Page 142
            1. Plot the parabola y = x² − 2x − 3
            2. Compare the harmonic wave f(x) = sin(2x) + ½cos(x)
            Hint: notice where the amplitude decays exponentially.
            3. Evaluate the semicircle y = √(9 − x²)
            42
        """.trimIndent()

        val candidates = EquationScannerEngine.extractCandidates(pageOcr)

        assertTrue("Expected at least 3 extracted equations", candidates.size >= 3)
        val expressions = candidates.map { it.expression }

        assertTrue(expressions.any { it.contains("x^2") && it.contains("2x") })
        assertTrue(expressions.any { it.contains("sin(2x)") && it.contains("0.5cos(x)") })
        assertTrue(expressions.any { it.contains("sqrt(9-x^2)") })

        // Plain prose & standalone page numbers should not appear as equations
        assertFalse(expressions.any { it == "42" || it == "142" })
        assertFalse(expressions.any { it.contains("Chapter", ignoreCase = true) })

        // Every extracted candidate must compile cleanly in ExpressionEngine
        candidates.forEach { candidate ->
            val parsed = ExpressionEngine.parseRelation(candidate.expression)
            assertTrue(
                "Expected valid parse for ${candidate.expression}",
                parsed is RelationParseResult.Success,
            )
        }
    }

    @Test
    fun normalizesUnicodeSuperscriptsOperatorsAndOcrTypos() {
        val typoLine = "Eq. 3: f(x) = Sln(2x) + c0s(x) − ½·x²"
        val normalized = EquationScannerEngine.normalizeOcrMathLine(typoLine)

        assertTrue(normalized.startsWith("sin(2x)"))
        assertTrue(normalized.contains("cos(x)"))
        assertTrue(normalized.contains("0.5*x^2"))
        assertTrue(ExpressionEngine.parseRelation(normalized) is RelationParseResult.Success)

        val expSuper = EquationScannerEngine.normalizeOcrMathLine("y = e⁻⁰·²ˣ * sin(3x)")
        assertEquals("e^(-0.2x)*sin(3x)", expSuper)
        assertTrue(ExpressionEngine.parseRelation(expSuper) is RelationParseResult.Success)
    }

    @Test
    fun preservesImplicitEquationsAndInequalities() {
        val page = """
            (a) x² + y² = 9
            (b) y ≤ x² + 1
        """.trimIndent()

        val candidates = EquationScannerEngine.extractCandidates(page)
        assertEquals(2, candidates.size)

        val implicitCandidate = candidates.first { it.expression.contains("y^2=9") }
        val ineqCandidate = candidates.first { it.expression.contains("<=") }

        assertTrue(
            (ExpressionEngine.parseRelation(implicitCandidate.expression) as RelationParseResult.Success)
                .relation is ParsedRelation.Implicit
        )
        assertTrue(
            (ExpressionEngine.parseRelation(ineqCandidate.expression) as RelationParseResult.Success)
                .relation is ParsedRelation.Inequality
        )
    }

    @Test
    fun extractsInequalitiesChainedBoundsAndUnicodeComparators() {
        val page = """
            f(x) <= x^2 + 1
            y ≥ 2x − 3
            x² + y² < 16
            −2 ≤ x < 5
            2x < = 5
            y ≦ 4x + 1
            y ≧ -x
            y = 1/x, x ≠ 0
        """.trimIndent()

        val candidates = EquationScannerEngine.extractCandidates(page, maxCandidates = 12)
        val exprs = candidates.map { it.expression }

        assertTrue("Expected f(x)<=x^2+1 mapped cleanly: $exprs", exprs.any { it.contains("<=") && it.contains("x^2+1") })
        assertTrue("Expected y>=2x-3: $exprs", exprs.any { it.contains(">=") && it.contains("2x-3") })
        assertTrue("Expected circle inequality: $exprs", exprs.any { it.contains("x^2+y^2<16") })
        assertTrue("Expected chained lower bound x>=-2: $exprs", exprs.any { it == "x>=-2" })
        assertTrue("Expected chained upper bound x<5: $exprs", exprs.any { it == "x<5" })
        assertTrue("Expected spaced <= repaired: $exprs", exprs.any { it == "2x<=5" })
        assertTrue("Expected ≦ normalized: $exprs", exprs.any { it == "y<=4x+1" })
        assertTrue("Expected ≧ normalized: $exprs", exprs.any { it == "y>=-x" })
        assertTrue("Expected boundary exclusion note on x≠0", candidates.any { it.variableMappingNote?.contains("≠") == true })

        assertTrue(
            ExpressionEngine.parseRelation("f(x) <= x^2 + 1") is RelationParseResult.Success
        )
        assertTrue(
            ExpressionEngine.parseRelation("z <= x^2 + y^2") is RelationParseResult.Success
        )
    }

    @Test
    fun extractsAndMapsPhysicsFormulasAcrossAllDomains() {
        val formulas = listOf(
            "y = v₀sinθ·t − ½gt²",
            "KE = ½mv²",
            "E = mc²",
            "V(r) = kq / r",
            "V(t) = V₀(1 − e^(−t/RC))",
            "P = nRT / V",
            "γ(v) = 1 / √(1 − v²/c²)",
            "N(t) = N₀e^(−λt)",
            "x(t) = A·cos(ωt + φ)",
            "B(r) = μ₀I / (2πr)",
            "η = 1 − Tc / Th",
            "U(r) = -5/r + 2/r^2",
        )

        for (formula in formulas) {
            val candidates = EquationScannerEngine.extractCandidates(formula)
            assertTrue("Expected candidate for '$formula'", candidates.isNotEmpty())
            val best = candidates.first()
            assertEquals("Expected plottable physics formula for '$formula' -> ${best.expression}", true, best.isPlottable)
            val parsed = ExpressionEngine.parseRelation(best.expression)
            assertTrue(
                "Expected valid parse for '$formula' -> '${best.expression}' (got $parsed)",
                parsed is RelationParseResult.Success,
            )
            assertTrue(
                "Expected physics kind for '$formula' -> ${best.kind}",
                best.kind == com.example.math.ScannedEquationKind.PHYSICS,
            )
        }
    }

    @Test
    fun handlesUniversalNotationOcrTyposDualBranchesAndDerivatives() {
        // Trig powers & inverse trig
        val trigPow = EquationScannerEngine.normalizeOcrMathLine("f(x) = sin²(x) + cos(x)")
        assertTrue("Expected valid trig power parse: $trigPow", ExpressionEngine.parseRelation(trigPow) is RelationParseResult.Success)
        val invTrig = EquationScannerEngine.normalizeOcrMathLine("y = sin⁻¹(x)")
        assertTrue("Expected asin in $invTrig", invTrig.contains("asin"))
        assertTrue(ExpressionEngine.parseRelation(invTrig) is RelationParseResult.Success)

        // Unparenthesized trig, cube root, smart brackets, absolute bars, OCR typos
        val bareTrig = EquationScannerEngine.normalizeOcrMathLine("y = sin x")
        assertTrue("Expected sin(x): $bareTrig", bareTrig.contains("sin(x)"))
        val cbrt = EquationScannerEngine.normalizeOcrMathLine("y = ∛(x)")
        assertTrue("Expected cbrt: $cbrt", cbrt.contains("cbrt("))
        val brackets = EquationScannerEngine.normalizeOcrMathLine("y = [x + 1] / 2")
        assertTrue(ExpressionEngine.parseRelation(brackets) is RelationParseResult.Success)
        val normBars = EquationScannerEngine.normalizeOcrMathLine("y = ‖x‖")
        assertTrue("Expected abs(x): $normBars", normBars.contains("abs(x)"))
        val oZero = EquationScannerEngine.normalizeOcrMathLine("y = O.5x + l0")
        assertTrue("Expected 0.5 and 10: $oZero", oZero.contains("0.5") && oZero.contains("10"))
        val mulX = EquationScannerEngine.normalizeOcrMathLine("y = 2 X 3 + x")
        assertTrue("Expected multiplication repair: $mulX", mulX.contains("2*3"))

        // Dual branch ±
        val pmCandidates = EquationScannerEngine.extractCandidates("y = ±√(9 − x²)")
        assertTrue("Expected 2 branches for ±: $pmCandidates", pmCandidates.size >= 2)
        assertTrue(pmCandidates.any { it.expression.contains("-sqrt(9-x^2)") })

        // Derivative prefix
        val derivCandidates = EquationScannerEngine.extractCandidates("dy/dx = 3x² − 2x")
        assertTrue(derivCandidates.isNotEmpty())
        assertEquals(com.example.math.ScannedEquationKind.DERIVATIVE, derivCandidates.first().kind)

        // Proportionality
        val propCandidates = EquationScannerEngine.extractCandidates("f(v) ∝ v²·exp(-v²)")
        assertTrue("Expected proportionality candidate: $propCandidates", propCandidates.isNotEmpty())
        assertTrue(ExpressionEngine.parseRelation(propCandidates.first().expression) is RelationParseResult.Success)

        // 3D surface
        val surfaceCandidates = EquationScannerEngine.extractCandidates("z = sin(x)cos(y)")
        assertTrue(surfaceCandidates.isNotEmpty())
        assertEquals(com.example.math.ScannedEquationKind.SURFACE_3D, surfaceCandidates.first().kind)
    }
}
