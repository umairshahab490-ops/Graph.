package com.example

import com.example.math.EquationScannerEngine
import com.example.math.ExpressionEngine
import com.example.math.OcrTextFragment
import com.example.math.RelationParseResult
import com.example.math.SpatialOcrReconstructor
import org.junit.Assert.assertTrue
import org.junit.Test

class SpatialOcrReconstructorTest {

    @Test
    fun collapsesStackedVerticalFractionIntoParenthesizedDivision() {
        val fragments = listOf(
            OcrTextFragment(text = "y =", left = 0, top = 42, right = 45, bottom = 78),
            OcrTextFragment(text = "sin(x)", left = 55, top = 12, right = 135, bottom = 44),
            OcrTextFragment(text = "------", left = 50, top = 54, right = 142, bottom = 62),
            OcrTextFragment(text = "x", left = 88, top = 72, right = 104, bottom = 102),
        )

        val lines = SpatialOcrReconstructor.reconstruct(fragments)
        val joined = lines.joinToString("\n")
        assertTrue("Expected stacked fraction collapsed: $lines", joined.contains("(sin(x))/(x)"))

        val candidates = EquationScannerEngine.extractCandidatesFromFragments(fragments)
        assertTrue("Expected plottable candidate from stacked fraction: $candidates", candidates.isNotEmpty())
        assertTrue(ExpressionEngine.parseRelation(candidates.first().expression) is RelationParseResult.Success)
    }

    @Test
    fun mergesBaselineRowFragmentsAndDetectsInlineSuperscript() {
        val fragments = listOf(
            OcrTextFragment(text = "y =", left = 0, top = 50, right = 40, bottom = 90),
            OcrTextFragment(text = "x", left = 48, top = 52, right = 68, bottom = 90),
            OcrTextFragment(text = "2", left = 70, top = 36, right = 84, bottom = 62),
            OcrTextFragment(text = "+ 1", left = 92, top = 52, right = 135, bottom = 90),
        )

        val lines = SpatialOcrReconstructor.reconstruct(fragments)
        val joined = lines.joinToString("\n")
        assertTrue("Expected superscript ^2 in reconstructed line: $lines", joined.contains("^2") || joined.contains("^(2)"))

        val candidates = EquationScannerEngine.extractCandidatesFromFragments(fragments)
        assertTrue("Expected quadratic candidate: $candidates", candidates.any { it.expression.contains("x^2") })
        assertTrue(ExpressionEngine.parseRelation(candidates.first().expression) is RelationParseResult.Success)
    }
}
