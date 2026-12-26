package com.example.math

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

object GraphAnalysisEngine {

    suspend fun analyzeCurve(
        curve: PlotCurve,
        viewport: GraphViewport,
        angleMode: AngleMode,
    ): CurveAnalysisResult? = withContext(Dispatchers.Default) {
        val parsed = ExpressionEngine.parse(curve.expression)
        if (parsed !is ParseResult.Success) return@withContext null
        analyzeCompiled(
            curveId = curve.id,
            curveLabel = curve.label,
            expression = curve.expression,
            compiled = parsed.expression,
            viewport = viewport,
            angleMode = angleMode,
        )
    }

    fun analyzeCompiled(
        curveId: String,
        curveLabel: String,
        expression: String,
        compiled: CompiledExpression,
        viewport: GraphViewport,
        angleMode: AngleMode,
    ): CurveAnalysisResult {
        val xMin = viewport.xMin
        val xMax = viewport.xMax
        val span = viewport.xSpan.coerceAtLeast(1e-6)

        val scanSteps = 240
        val dx = span / scanSteps
        val roots = mutableListOf<Double>()
        val extrema = mutableListOf<ExtremumPoint>()

        var minY = Double.POSITIVE_INFINITY
        var maxY = Double.NEGATIVE_INFINITY

        var prevX = xMin
        var prevY = compiled.evaluate(prevX, angleMode)
        var prevSlope = compiled.derivativeAt(prevX, angleMode)

        if (prevY.isFinite()) {
            minY = minOf(minY, prevY)
            maxY = maxOf(maxY, prevY)
            if (abs(prevY) < 1e-7) {
                roots.add(prevX)
            }
        }

        for (i in 1..scanSteps) {
            val currX = xMin + i * dx
            val currY = compiled.evaluate(currX, angleMode)
            val currSlope = compiled.derivativeAt(currX, angleMode)

            if (currY.isFinite()) {
                minY = minOf(minY, currY)
                maxY = maxOf(maxY, currY)
            }

            // Root detection via sign change + bisection (guard against asymptote jumps)
            if (prevY.isFinite() && currY.isFinite()) {
                val jump = abs(currY - prevY)
                val looksContinuous = jump < maxOf(25.0, viewport.ySpan * 3.0)
                if (looksContinuous) {
                    if (prevY * currY < 0.0) {
                        val root = bisectRoot(compiled, angleMode, prevX, currX)
                        if (root != null) addUniqueRoot(roots, root)
                    } else if (abs(currY) < 1e-6) {
                        addUniqueRoot(roots, currX)
                    }
                }
            }

            // Extremum detection via derivative sign change or exact critical-point hit
            if (prevSlope.isFinite() && currSlope.isFinite() && prevY.isFinite() && currY.isFinite()) {
                val looksContinuous = abs(currY - prevY) < maxOf(25.0, viewport.ySpan * 3.0)
                if (looksContinuous) {
                    if (prevSlope * currSlope < 0.0) {
                        val extX = bisectDerivativeRoot(compiled, angleMode, prevX, currX)
                        if (extX != null) {
                            val extY = compiled.evaluate(extX, angleMode)
                            if (extY.isFinite()) {
                                val isMax = prevSlope > 0.0 && currSlope < 0.0
                                if (extrema.none { abs(it.x - extX) < 1e-3 }) {
                                    extrema.add(ExtremumPoint(extX, extY, isMax))
                                }
                            }
                        }
                    } else if (abs(currSlope) < 1e-6 && i < scanSteps) {
                        val eps = dx * 0.25
                        val leftS = compiled.derivativeAt(currX - eps, angleMode)
                        val rightS = compiled.derivativeAt(currX + eps, angleMode)
                        if (leftS.isFinite() && rightS.isFinite() && leftS * rightS < 0.0) {
                            val isMax = leftS > 0.0 && rightS < 0.0
                            val cleanX = if (abs(currX) < 1e-8) 0.0 else currX
                            if (extrema.none { abs(it.x - cleanX) < 1e-3 }) {
                                extrema.add(ExtremumPoint(cleanX, currY, isMax))
                            }
                        }
                    }
                }
            }

            prevX = currX
            prevY = currY
            prevSlope = currSlope
        }

        val integral = computeSimpsonIntegral(compiled, angleMode, xMin, xMax, subIntervals = 200)
        val yIntercept = compiled.evaluate(0.0, angleMode)

        val tableSteps = 20
        val tableRows = (0..tableSteps).map { i ->
            val x = xMin + (i.toDouble() / tableSteps) * span
            val y = compiled.evaluate(x, angleMode)
            val m = compiled.derivativeAt(x, angleMode)
            FunctionTableRow(x = x, y = y, slope = m)
        }

        return CurveAnalysisResult(
            curveId = curveId,
            curveLabel = curveLabel,
            expression = expression,
            roots = roots.take(8),
            extrema = extrema.take(8),
            integral = integral,
            yIntercept = yIntercept,
            minY = if (minY.isFinite()) minY else Double.NaN,
            maxY = if (maxY.isFinite()) maxY else Double.NaN,
            tableRows = tableRows,
        )
    }

    fun buildSummaryBadge(
        curves: List<PlotCurve>,
        viewport: GraphViewport,
        angleMode: AngleMode,
    ): String {
        val primary = curves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
            ?: return "No active curves"
        val parsed = ExpressionEngine.parse(primary.expression)
        if (parsed !is ParseResult.Success) return "Syntax check pending"
        val result = analyzeCompiled(
            curveId = primary.id,
            curveLabel = primary.label,
            expression = primary.expression,
            compiled = parsed.expression,
            viewport = viewport,
            angleMode = angleMode,
        )
        val rootPart = when (result.roots.size) {
            0 -> "0 roots"
            1 -> "1 root"
            else -> "${result.roots.size} roots"
        }
        val intPart = if (result.integral.isFinite()) {
            "∫ = ${ExpressionEngine.formatNumber(result.integral, 2)}"
        } else {
            "discontinuous"
        }
        val extPart = if (result.extrema.isNotEmpty()) {
            " · ${result.extrema.size} extrema"
        } else {
            ""
        }
        return "$rootPart · $intPart$extPart"
    }

    private fun addUniqueRoot(roots: MutableList<Double>, candidate: Double) {
        val clean = if (abs(candidate) < 1e-8) 0.0 else candidate
        if (roots.none { abs(it - clean) < 1e-3 }) {
            roots.add(clean)
        }
    }

    private fun bisectRoot(
        compiled: CompiledExpression,
        angleMode: AngleMode,
        leftStart: Double,
        rightStart: Double,
    ): Double? {
        var a = leftStart
        var b = rightStart
        var fa = compiled.evaluate(a, angleMode)
        val fb = compiled.evaluate(b, angleMode)
        if (!fa.isFinite() || !fb.isFinite() || fa * fb > 0.0) return null
        repeat(32) {
            val mid = 0.5 * (a + b)
            val fm = compiled.evaluate(mid, angleMode)
            if (!fm.isFinite()) return null
            if (abs(fm) < 1e-10) return mid
            if (fa * fm <= 0.0) {
                b = mid
            } else {
                a = mid
                fa = fm
            }
        }
        val finalMid = 0.5 * (a + b)
        val finalVal = compiled.evaluate(finalMid, angleMode)
        return if (finalVal.isFinite() && abs(finalVal) < 0.05) finalMid else null
    }

    private fun bisectDerivativeRoot(
        compiled: CompiledExpression,
        angleMode: AngleMode,
        leftStart: Double,
        rightStart: Double,
    ): Double? {
        var a = leftStart
        var b = rightStart
        var fa = compiled.derivativeAt(a, angleMode)
        val fb = compiled.derivativeAt(b, angleMode)
        if (!fa.isFinite() || !fb.isFinite() || fa * fb > 0.0) return null
        repeat(28) {
            val mid = 0.5 * (a + b)
            val fm = compiled.derivativeAt(mid, angleMode)
            if (!fm.isFinite()) return null
            if (abs(fm) < 1e-8) return mid
            if (fa * fm <= 0.0) {
                b = mid
            } else {
                a = mid
                fa = fm
            }
        }
        return 0.5 * (a + b)
    }

    private fun computeSimpsonIntegral(
        compiled: CompiledExpression,
        angleMode: AngleMode,
        a: Double,
        b: Double,
        subIntervals: Int,
    ): Double {
        val n = if (subIntervals % 2 == 0) subIntervals else subIntervals + 1
        val h = (b - a) / n
        val f0 = compiled.evaluate(a, angleMode)
        val fn = compiled.evaluate(b, angleMode)
        if (!f0.isFinite() || !fn.isFinite()) return Double.NaN
        var sum = f0 + fn
        for (i in 1 until n) {
            val x = a + i * h
            val fx = compiled.evaluate(x, angleMode)
            if (!fx.isFinite()) return Double.NaN
            sum += (if (i % 2 == 0) 2.0 else 4.0) * fx
        }
        return sum * (h / 3.0)
    }
}
