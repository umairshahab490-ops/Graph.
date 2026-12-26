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
}
