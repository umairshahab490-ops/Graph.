package com.example.math

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

object GraphAnalysisEngine {

    suspend fun analyzeCurve(
        curve: PlotCurve,
        viewport: GraphViewport,
        angleMode: AngleMode,
        paramA: Double = 1.0,
        paramB: Double = 1.0,
    ): CurveAnalysisResult? = withContext(Dispatchers.Default) {
        val parsed = ExpressionEngine.parseRelation(curve.expression)
        if (parsed !is RelationParseResult.Success) return@withContext null
        val compiled = when (val rel = parsed.relation) {
            is ParsedRelation.YOfX -> rel.expression
            is ParsedRelation.ZOfXY -> rel.expression
            else -> return@withContext null
        }
        analyzeCompiled(
            curveId = curve.id,
            curveLabel = curve.label,
            expression = curve.expression,
            compiled = compiled,
            viewport = viewport,
            angleMode = angleMode,
            paramA = paramA,
            paramB = paramB,
        )
    }

    fun analyzeCompiled(
        curveId: String,
        curveLabel: String,
        expression: String,
        compiled: CompiledExpression,
        viewport: GraphViewport,
        angleMode: AngleMode,
        paramA: Double = 1.0,
        paramB: Double = 1.0,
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
        var prevY = compiled.evaluate(prevX, angleMode, 0.0, paramA, paramB)
        var prevSlope = compiled.derivativeAt(prevX, angleMode, paramA, paramB)

        if (prevY.isFinite()) {
            minY = minOf(minY, prevY)
            maxY = maxOf(maxY, prevY)
            if (abs(prevY) < 1e-7) {
                roots.add(prevX)
            }
        }

        for (i in 1..scanSteps) {
            val currX = xMin + i * dx
            val currY = compiled.evaluate(currX, angleMode, 0.0, paramA, paramB)
            val currSlope = compiled.derivativeAt(currX, angleMode, paramA, paramB)

            if (currY.isFinite()) {
                minY = minOf(minY, currY)
                maxY = maxOf(maxY, currY)
            }

            if (prevY.isFinite() && currY.isFinite()) {
                if (prevY * currY < 0.0) {
                    val root = bisectRoot(compiled, angleMode, prevX, currX, paramA, paramB)
                    if (root != null) addUniqueRoot(roots, root)
                } else if (abs(currY) < 1e-6) {
                    addUniqueRoot(roots, currX)
                }
            }

            if (prevSlope.isFinite() && currSlope.isFinite() && prevY.isFinite() && currY.isFinite()) {
                val looksContinuous = abs(currY - prevY) < maxOf(25.0, viewport.ySpan * 3.0)
                if (looksContinuous) {
                    if (prevSlope * currSlope < 0.0) {
                        val extX = bisectDerivativeRoot(compiled, angleMode, prevX, currX, paramA, paramB)
                        if (extX != null) {
                            val extY = compiled.evaluate(extX, angleMode, 0.0, paramA, paramB)
                            if (extY.isFinite()) {
                                val isMax = prevSlope > 0.0 && currSlope < 0.0
                                if (extrema.none { abs(it.x - extX) < 1e-3 }) {
                                    extrema.add(ExtremumPoint(extX, extY, isMax))
                                }
                            }
                        }
                    } else if (abs(currSlope) < 1e-6 && i < scanSteps) {
                        val eps = dx * 0.25
                        val leftS = compiled.derivativeAt(currX - eps, angleMode, paramA, paramB)
                        val rightS = compiled.derivativeAt(currX + eps, angleMode, paramA, paramB)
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

        val integral = computeSimpsonIntegral(compiled, angleMode, xMin, xMax, subIntervals = 200, paramA, paramB)
        val yIntercept = compiled.evaluate(0.0, angleMode, 0.0, paramA, paramB)

        val tableSteps = 20
        val tableRows = (0..tableSteps).map { i ->
            val x = xMin + (i.toDouble() / tableSteps) * span
            val y = compiled.evaluate(x, angleMode, 0.0, paramA, paramB)
            val m = compiled.derivativeAt(x, angleMode, paramA, paramB)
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

    private fun extractFunctionOfX(raw: String): CompiledExpression? {
        val parsed = ExpressionEngine.parseRelation(raw)
        if (parsed !is RelationParseResult.Success) return null
        return when (val rel = parsed.relation) {
            is ParsedRelation.YOfX -> rel.expression
            is ParsedRelation.ZOfXY -> rel.expression
            else -> null
        }
    }

    fun inspectPoint(
        primaryCurve: PlotCurve,
        secondaryCurve: PlotCurve?,
        x: Double,
        viewport: GraphViewport,
        angleMode: AngleMode,
        paramA: Double = 1.0,
        paramB: Double = 1.0,
    ): PointInspectionResult? {
        val parsedPrimary = extractFunctionOfX(primaryCurve.expression) ?: return null
        val parsedSecondary = secondaryCurve
            ?.takeIf { it.isVisible && it.expression.isNotBlank() && it.id != primaryCurve.id }
            ?.let { extractFunctionOfX(it.expression) }

        val tStart = System.nanoTime()

        val fx = parsedPrimary.evaluate(x, angleMode, 0.0, paramA, paramB)
        val dy = parsedPrimary.derivativeAt(x, angleMode, paramA, paramB)
        val d2y = parsedPrimary.secondDerivativeAt(x, angleMode, paramA, paramB)

        val scanSteps = 240
        val xMin = viewport.xMin
        val xMax = viewport.xMax
        val span = (xMax - xMin).coerceAtLeast(1e-6)
        val dx = span / scanSteps

        val roots = mutableListOf<Double>()
        val intersections = mutableListOf<Double>()
        var branchCount = 0
        var inBranch = false

        var prevX = xMin
        var prevY = parsedPrimary.evaluate(prevX, angleMode, 0.0, paramA, paramB)
        var prevDiff = parsedSecondary?.let { prevY - it.evaluate(prevX, angleMode, 0.0, paramA, paramB) } ?: Double.NaN
        if (prevY.isFinite()) {
            inBranch = true
            branchCount = 1
            if (abs(prevY) < 1e-7) addUniqueRoot(roots, prevX)
        }

        for (i in 1..scanSteps) {
            val currX = xMin + i * dx
            val currY = parsedPrimary.evaluate(currX, angleMode, 0.0, paramA, paramB)
            val currDiff = parsedSecondary?.let { currY - it.evaluate(currX, angleMode, 0.0, paramA, paramB) } ?: Double.NaN

            val jumpTooLarge = prevY.isFinite() && currY.isFinite() && abs(currY - prevY) > maxOf(25.0, viewport.ySpan * 3.0)
            if (currY.isFinite()) {
                if (!inBranch || jumpTooLarge) {
                    branchCount++
                    inBranch = true
                }
            } else {
                inBranch = false
            }

            if (prevY.isFinite() && currY.isFinite()) {
                if (prevY * currY < 0.0) {
                    bisectRoot(parsedPrimary, angleMode, prevX, currX, paramA, paramB)?.let { addUniqueRoot(roots, it) }
                } else if (abs(currY) < 1e-6) {
                    addUniqueRoot(roots, currX)
                }
            }

            if (parsedSecondary != null && prevDiff.isFinite() && currDiff.isFinite()) {
                val diffJump = abs(currDiff - prevDiff)
                if (diffJump < maxOf(25.0, viewport.ySpan * 3.0)) {
                    if (prevDiff * currDiff < 0.0) {
                        bisectIntersection(parsedPrimary, parsedSecondary, angleMode, prevX, currX, paramA, paramB)
                            ?.let { addUniqueRoot(intersections, it) }
                    } else if (abs(currDiff) < 1e-6) {
                        addUniqueRoot(intersections, currX)
                    }
                }
            }

            prevX = currX
            prevY = currY
            prevDiff = currDiff
        }

        val stepOffset = if (angleMode == AngleMode.DEG) 5.0 else 0.1
        val samples = listOf(-stepOffset, 0.0, stepOffset).map { offset ->
            val xi = x + offset
            InspectionSampleRow(
                x = xi,
                fx = parsedPrimary.evaluate(xi, angleMode, 0.0, paramA, paramB),
                gx = parsedSecondary?.evaluate(xi, angleMode, 0.0, paramA, paramB),
                isCenter = offset == 0.0,
            )
        }

        val elapsedMs = ((System.nanoTime() - tStart) / 1_000_000.0).coerceAtLeast(0.1)

        return PointInspectionResult(
            curveLabel = primaryCurve.label,
            expression = primaryCurve.expression,
            x = x,
            fx = fx,
            derivative = dy,
            secondDerivative = d2y,
            nearestRoot = roots.minByOrNull { abs(it - x) },
            intersectionX = intersections.minByOrNull { abs(it - x) },
            secondCurveLabel = if (parsedSecondary != null) secondaryCurve?.label else null,
            secondCurveExpression = if (parsedSecondary != null) secondaryCurve?.expression else null,
            samples = samples,
            branchCount = branchCount.coerceAtLeast(1),
            sampleCount = scanSteps + 1 + (if (parsedSecondary != null) scanSteps + 1 else 0),
            computeTimeMs = elapsedMs,
        )
    }

    fun buildSummaryBadge(
        curves: List<PlotCurve>,
        viewport: GraphViewport,
        angleMode: AngleMode,
        paramA: Double = 1.0,
        paramB: Double = 1.0,
    ): String {
        val primary = curves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
            ?: return "No active curves"
        val parsed = ExpressionEngine.parseRelation(primary.expression)
        if (parsed !is RelationParseResult.Success) return "Syntax check pending"
        val compiled = when (val rel = parsed.relation) {
            is ParsedRelation.YOfX -> rel.expression
            is ParsedRelation.ZOfXY -> return "3D surface · z(x, y)"
            is ParsedRelation.XOfY -> return "Relation · x = f(y)"
            is ParsedRelation.Implicit -> return "Implicit contour · F(x, y) = 0"
            is ParsedRelation.Inequality -> return "Region ${rel.op.symbol} boundary"
        }
        val result = analyzeCompiled(
            paramA = paramA,
            paramB = paramB,
            curveId = primary.id,
            curveLabel = primary.label,
            expression = primary.expression,
            compiled = compiled,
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
        paramA: Double,
        paramB: Double,
    ): Double? {
        var a = leftStart
        var b = rightStart
        var fa = compiled.evaluate(a, angleMode, 0.0, paramA, paramB)
        val fb = compiled.evaluate(b, angleMode, 0.0, paramA, paramB)
        if (!fa.isFinite() || !fb.isFinite() || fa * fb > 0.0) return null
        // At a real root |f| shrinks towards zero. At a pole or a step it does not.
        val tolerance = 1e-6 * maxOf(1.0, abs(fa), abs(fb))
        repeat(60) {
            val mid = 0.5 * (a + b)
            val fm = compiled.evaluate(mid, angleMode, 0.0, paramA, paramB)
            if (!fm.isFinite()) return null
            if (abs(fm) < 1e-10) return mid
            if (fa * fm <= 0.0) {
                b = mid
            } else {
                a = mid
                fa = fm
            }
        }
        val mid = 0.5 * (a + b)
        val value = compiled.evaluate(mid, angleMode, 0.0, paramA, paramB)
        return if (value.isFinite() && abs(value) <= tolerance) mid else null
    }

    private fun bisectIntersection(
        f: CompiledExpression,
        g: CompiledExpression,
        angleMode: AngleMode,
        leftStart: Double,
        rightStart: Double,
        paramA: Double,
        paramB: Double,
    ): Double? {
        var a = leftStart
        var b = rightStart
        var fa = f.evaluate(a, angleMode, 0.0, paramA, paramB) - g.evaluate(a, angleMode, 0.0, paramA, paramB)
        val fb = f.evaluate(b, angleMode, 0.0, paramA, paramB) - g.evaluate(b, angleMode, 0.0, paramA, paramB)
        if (!fa.isFinite() || !fb.isFinite() || fa * fb > 0.0) return null
        repeat(32) {
            val mid = 0.5 * (a + b)
            val fm = f.evaluate(mid, angleMode, 0.0, paramA, paramB) - g.evaluate(mid, angleMode, 0.0, paramA, paramB)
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
        val finalVal = f.evaluate(finalMid, angleMode, 0.0, paramA, paramB) - g.evaluate(finalMid, angleMode, 0.0, paramA, paramB)
        return if (finalVal.isFinite() && abs(finalVal) < 0.05) finalMid else null
    }

    private fun bisectDerivativeRoot(
        compiled: CompiledExpression,
        angleMode: AngleMode,
        leftStart: Double,
        rightStart: Double,
        paramA: Double,
        paramB: Double,
    ): Double? {
        var a = leftStart
        var b = rightStart
        var fa = compiled.derivativeAt(a, angleMode, paramA, paramB)
        val fb = compiled.derivativeAt(b, angleMode, paramA, paramB)
        if (!fa.isFinite() || !fb.isFinite() || fa * fb > 0.0) return null
        repeat(28) {
            val mid = 0.5 * (a + b)
            val fm = compiled.derivativeAt(mid, angleMode, paramA, paramB)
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
        paramA: Double,
        paramB: Double,
    ): Double {
        val n = if (subIntervals % 2 == 0) subIntervals else subIntervals + 1
        val h = (b - a) / n
        val f0 = compiled.evaluate(a, angleMode, 0.0, paramA, paramB)
        val fn = compiled.evaluate(b, angleMode, 0.0, paramA, paramB)
        if (!f0.isFinite() || !fn.isFinite()) return Double.NaN
        if (hasPole(compiled, angleMode, a, b, paramA, paramB)) return Double.NaN
        var sum = f0 + fn
        for (i in 1 until n) {
            val x = a + i * h
            val fx = compiled.evaluate(x, angleMode, 0.0, paramA, paramB)
            if (!fx.isFinite()) return Double.NaN
            sum += (if (i % 2 == 0) 2.0 else 4.0) * fx
        }
        return sum * (h / 3.0)
    }

    /** Searches around every sampled peak of |f| for a value that blows up. */
    private fun hasPole(
        compiled: CompiledExpression,
        angleMode: AngleMode,
        a: Double,
        b: Double,
        paramA: Double,
        paramB: Double,
    ): Boolean {
        val samples = 2000
        val h = (b - a) / samples
        fun f(x: Double) = abs(compiled.evaluate(x, angleMode, 0.0, paramA, paramB))
        val values = DoubleArray(samples + 1) { f(a + it * h) }
        if (values.any { !it.isFinite() }) return true
        for (i in 1 until samples) {
            if (values[i] <= values[i - 1] || values[i] < values[i + 1]) continue
            var lo = a + (i - 1) * h
            var hi = a + (i + 1) * h
            repeat(80) {
                val m1 = lo + (hi - lo) / 3.0
                val m2 = hi - (hi - lo) / 3.0
                if (f(m1) < f(m2)) lo = m1 else hi = m2
            }
            val peak = f(0.5 * (lo + hi))
            if (!peak.isFinite()) return true
            if (peak > 1e7 && peak > 1e4 * maxOf(1.0, values[i - 1], values[i + 1])) return true
        }
        return false
    }
}
