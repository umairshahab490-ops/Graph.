package com.example.ui.components

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.Key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.focusable
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.CompiledExpression
import com.example.math.ExpressionEngine
import com.example.math.GraphViewport
import com.example.math.InequalityOp
import com.example.math.NumberFormatMode
import com.example.math.ParsedRelation
import com.example.math.PlotCurve
import com.example.math.RelationParseResult
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.log10
import kotlin.math.pow

private fun computeNiceStep(span: Double, targetLines: Int = 6): Double {
    if (!span.isFinite() || span <= 0.0) return 1.0
    val rawStep = span / targetLines
    val magnitude = 10.0.pow(floor(log10(rawStep)))
    val normalized = rawStep / magnitude
    val nice = when {
        normalized <= 1.5 -> 1.0
        normalized <= 3.0 -> 2.0
        normalized <= 7.0 -> 5.0
        else -> 10.0
    }
    return nice * magnitude
}

private fun DrawScope.drawYOfXPath(
    compiled: CompiledExpression,
    viewport: GraphViewport,
    angleMode: AngleMode,
    color: Color,
    strokeWidthPx: Float,
    sampleStepPx: Float = 2f,
    paramA: Double = 1.0,
    paramB: Double = 1.0,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val path = Path()
    var hasPrev = false
    var prevPy = 0f

    var px = 0f
    while (px <= w + sampleStepPx) {
        val clampedPx = px.coerceAtMost(w)
        val x = viewport.xMin + (clampedPx / w) * viewport.xSpan
        val y = compiled.evaluate(x, angleMode, 0.0, paramA, paramB, y = 0.0)
        if (y.isFinite()) {
            val py = ((viewport.yMax - y) / viewport.ySpan * h).toFloat()
            val jumpTooLarge = hasPrev && abs(py - prevPy) > h * 0.9f
            if (!hasPrev || jumpTooLarge) {
                path.moveTo(clampedPx, py.coerceIn(-h * 2f, h * 3f))
            } else {
                path.lineTo(clampedPx, py.coerceIn(-h * 2f, h * 3f))
            }
            prevPy = py
            hasPrev = true
        } else {
            hasPrev = false
        }
        px += sampleStepPx
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun DrawScope.drawXOfYPath(
    compiled: CompiledExpression,
    viewport: GraphViewport,
    angleMode: AngleMode,
    color: Color,
    strokeWidthPx: Float,
    sampleStepPx: Float = 2f,
    paramA: Double = 1.0,
    paramB: Double = 1.0,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val path = Path()
    var hasPrev = false
    var prevPx = 0f

    var py = 0f
    while (py <= h + sampleStepPx) {
        val clampedPy = py.coerceAtMost(h)
        val y = viewport.yMax - (clampedPy / h) * viewport.ySpan
        val x = compiled.evaluate(0.0, angleMode, 0.0, paramA, paramB, y = y)
        if (x.isFinite()) {
            val px = ((x - viewport.xMin) / viewport.xSpan * w).toFloat()
            val jumpTooLarge = hasPrev && abs(px - prevPx) > w * 0.9f
            if (!hasPrev || jumpTooLarge) {
                path.moveTo(px.coerceIn(-w * 2f, w * 3f), clampedPy)
            } else {
                path.lineTo(px.coerceIn(-w * 2f, w * 3f), clampedPy)
            }
            prevPx = px
            hasPrev = true
        } else {
            hasPrev = false
        }
        py += sampleStepPx
    }

    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun DrawScope.drawImplicitOrInequality(
    diffExpr: CompiledExpression,
    inequalityOp: InequalityOp?,
    viewport: GraphViewport,
    angleMode: AngleMode,
    color: Color,
    strokeWidthPx: Float,
    paramA: Double,
    paramB: Double,
    cols: Int = 78,
    rows: Int = 58,
) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return

    val cellW = w / cols
    val cellH = h / rows
    val values = Array(cols + 1) { DoubleArray(rows + 1) }

    for (i in 0..cols) {
        val x = viewport.xMin + (i.toDouble() / cols) * viewport.xSpan
        for (j in 0..rows) {
            val y = viewport.yMax - (j.toDouble() / rows) * viewport.ySpan
            values[i][j] = diffExpr.evaluate(x, angleMode, 0.0, paramA, paramB, y = y)
        }
    }

    if (inequalityOp != null) {
        val fillColor = color.copy(alpha = 0.14f)
        val cellSize = androidx.compose.ui.geometry.Size(cellW + 0.8f, cellH + 0.8f)
        for (i in 0 until cols) {
            for (j in 0 until rows) {
                val center = values[i][j] + values[i + 1][j] + values[i][j + 1] + values[i + 1][j + 1]
                if (!center.isFinite()) continue
                val d = center * 0.25
                val satisfied = when (inequalityOp) {
                    InequalityOp.LT, InequalityOp.LE -> d <= 0.0
                    InequalityOp.GT, InequalityOp.GE -> d >= 0.0
                }
                if (satisfied) {
                    drawRect(
                        color = fillColor,
                        topLeft = Offset(i * cellW, j * cellH),
                        size = cellSize,
                    )
                }
            }
        }
    }

    val contourPath = Path()
    fun edgePoint(x0: Float, y0: Float, v0: Double, x1: Float, y1: Float, v1: Double): Offset {
        val denom = v0 - v1
        val t = if (abs(denom) < 1e-12) 0.5 else (v0 / denom).coerceIn(0.0, 1.0)
        return Offset(
            x = x0 + (x1 - x0) * t.toFloat(),
            y = y0 + (y1 - y0) * t.toFloat(),
        )
    }

    for (i in 0 until cols) {
        val px0 = i * cellW
        val px1 = (i + 1) * cellW
        for (j in 0 until rows) {
            val py0 = j * cellH
            val py1 = (j + 1) * cellH
            val v00 = values[i][j]
            val v10 = values[i + 1][j]
            val v11 = values[i + 1][j + 1]
            val v01 = values[i][j + 1]
            if (!v00.isFinite() || !v10.isFinite() || !v11.isFinite() || !v01.isFinite()) continue

            val crossings = ArrayList<Offset>(4)
            if ((v00 <= 0.0) != (v10 <= 0.0)) crossings.add(edgePoint(px0, py0, v00, px1, py0, v10))
            if ((v10 <= 0.0) != (v11 <= 0.0)) crossings.add(edgePoint(px1, py0, v10, px1, py1, v11))
            if ((v11 <= 0.0) != (v01 <= 0.0)) crossings.add(edgePoint(px1, py1, v11, px0, py1, v01))
            if ((v01 <= 0.0) != (v00 <= 0.0)) crossings.add(edgePoint(px0, py1, v01, px0, py0, v00))

            if (crossings.size >= 2) {
                contourPath.moveTo(crossings[0].x, crossings[0].y)
                contourPath.lineTo(crossings[1].x, crossings[1].y)
                if (crossings.size == 4) {
                    contourPath.moveTo(crossings[2].x, crossings[2].y)
                    contourPath.lineTo(crossings[3].x, crossings[3].y)
                }
            }
        }
    }

    val isStrict = inequalityOp == InequalityOp.LT || inequalityOp == InequalityOp.GT
    drawPath(
        path = contourPath,
        color = color,
        style = Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = if (isStrict) PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f) else null,
        ),
    )
}

private fun DrawScope.drawRelation(
    relation: ParsedRelation,
    viewport: GraphViewport,
    angleMode: AngleMode,
    color: Color,
    strokeWidthPx: Float,
    paramA: Double,
    paramB: Double,
    isMini: Boolean = false,
) {
    when (relation) {
        is ParsedRelation.YOfX -> drawYOfXPath(
            compiled = relation.expression,
            viewport = viewport,
            angleMode = angleMode,
            color = color,
            strokeWidthPx = strokeWidthPx,
            paramA = paramA,
            paramB = paramB,
        )
        is ParsedRelation.ZOfXY -> drawYOfXPath(
            compiled = relation.expression,
            viewport = viewport,
            angleMode = angleMode,
            color = color,
            strokeWidthPx = strokeWidthPx,
            paramA = paramA,
            paramB = paramB,
        )
        is ParsedRelation.XOfY -> drawXOfYPath(
            compiled = relation.expression,
            viewport = viewport,
            angleMode = angleMode,
            color = color,
            strokeWidthPx = strokeWidthPx,
            paramA = paramA,
            paramB = paramB,
        )
        is ParsedRelation.Implicit -> drawImplicitOrInequality(
            diffExpr = relation.diffExpression,
            inequalityOp = null,
            viewport = viewport,
            angleMode = angleMode,
            color = color,
            strokeWidthPx = strokeWidthPx,
            paramA = paramA,
            paramB = paramB,
            cols = if (isMini) 42 else 78,
            rows = if (isMini) 28 else 58,
        )
        is ParsedRelation.Inequality -> drawImplicitOrInequality(
            diffExpr = relation.diffExpression,
            inequalityOp = relation.op,
            viewport = viewport,
            angleMode = angleMode,
            color = color,
            strokeWidthPx = strokeWidthPx,
            paramA = paramA,
            paramB = paramB,
            cols = if (isMini) 42 else 78,
            rows = if (isMini) 28 else 58,
        )
    }
}

@Composable
fun MiniGraphPreview(
    curves: List<Pair<String, Int>>,
    viewport: GraphViewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 12.566, ySpan = 2.94),
    angleMode: AngleMode = AngleMode.RAD,
    modifier: Modifier = Modifier,
    strokeWidth: Dp = 2.5.dp,
    paramA: Double = 1.0,
    paramB: Double = 1.0,
) {
    val extras = GraphLabThemeExtras.colors
    val compiledCurves = remember(curves) {
        curves.mapNotNull { (expr, colorIdx) ->
            when (val res = ExpressionEngine.parseRelation(expr)) {
                is RelationParseResult.Success -> res.relation to colorIdx
                is RelationParseResult.Error -> null
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Subtle gridlines matching Stitch HTML (6 cols x 4 rows)
        val gridStroke = 1.dp.toPx()
        for (i in 1 until 6) {
            val gx = w * (i / 6f)
            drawLine(extras.gridLine, Offset(gx, 0f), Offset(gx, h), strokeWidth = gridStroke)
        }
        for (j in 1 until 4) {
            val gy = h * (j / 4f)
            drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), strokeWidth = gridStroke)
        }

        // Hairline axes
        val axisStroke = 1.25.dp.toPx()
        val yAxisPx = (((0.0 - viewport.xMin) / viewport.xSpan) * w).toFloat()
        val xAxisPx = (((viewport.yMax - 0.0) / viewport.ySpan) * h).toFloat()
        if (xAxisPx in 0f..h) {
            drawLine(extras.axisLine, Offset(0f, xAxisPx), Offset(w, xAxisPx), strokeWidth = axisStroke)
        }
        if (yAxisPx in 0f..w) {
            drawLine(extras.axisLine, Offset(yAxisPx, 0f), Offset(yAxisPx, h), strokeWidth = axisStroke)
        }

        // Smooth plotted curves
        val pxStroke = strokeWidth.toPx()
        compiledCurves.forEach { (relation, colorIdx) ->
            val curveColor = extras.plotPalette[colorIdx.mod(extras.plotPalette.size)]
            drawRelation(relation, viewport, angleMode, curveColor, pxStroke, paramA = paramA, paramB = paramB, isMini = true)
        }
    }
}

@Composable
fun InteractiveGraphCanvas(
    curves: List<PlotCurve>,
    viewport: GraphViewport,
    angleMode: AngleMode,
    showGrid: Boolean,
    traceEnabled: Boolean,
    traceX: Double,
    selectedCurveId: String,
    onViewportChange: (GraphViewport) -> Unit,
    onTraceXChange: (Double) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetView: () -> Unit,
    modifier: Modifier = Modifier,
    paramA: Double = 1.0,
    paramB: Double = 1.0,
    numberFormatMode: NumberFormatMode = NumberFormatMode.DEC,
    onOpenInspection: (() -> Unit)? = null,
    onClearTrace: (() -> Unit)? = null,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme

    val relationMap = remember(curves) {
        curves.associate { curve ->
            val result = ExpressionEngine.parseRelation(curve.expression)
            curve.id to (result as? RelationParseResult.Success)?.relation
        }
    }

    val tickTextColor = colorScheme.onSurfaceVariant.toArgb()
    val tickTextSize = with(LocalDensity.current) { 11.sp.toPx() }
    val tickPaint = remember(tickTextColor, tickTextSize) {
        Paint().apply {
            isAntiAlias = true
            color = tickTextColor
            textSize = tickTextSize
            typeface = Typeface.MONOSPACE
        }
    }

    val selectedCurve = curves.firstOrNull { it.id == selectedCurveId } ?: curves.firstOrNull()
    val selectedRelation = selectedCurve?.let { relationMap[it.id] }
    val selectedYOfX = when (selectedRelation) {
        is ParsedRelation.YOfX -> selectedRelation.expression
        is ParsedRelation.ZOfXY -> selectedRelation.expression
        else -> null
    }
    val traceY = remember(selectedYOfX, traceX, angleMode, paramA, paramB) {
        selectedYOfX?.evaluate(traceX, angleMode, 0.0, paramA, paramB, y = 0.0) ?: Double.NaN
    }
    val traceSlope = remember(selectedYOfX, traceX, angleMode, paramA, paramB) {
        selectedYOfX?.derivativeAt(traceX, angleMode, paramA, paramB, y = 0.0) ?: Double.NaN
    }

    val latestViewport by rememberUpdatedState(viewport)
    val latestTraceX by rememberUpdatedState(traceX)
    val latestOnViewportChange by rememberUpdatedState(onViewportChange)
    val latestOnTraceXChange by rememberUpdatedState(onTraceXChange)
    val moveTrace = { direction: Int ->
        val v = latestViewport
        latestOnTraceXChange((latestTraceX + direction * v.xSpan / 50.0).coerceIn(v.xMin, v.xMax))
    }
    val graphDescription = buildString {
        append("Graph. ")
        val visible = curves.filter { it.isVisible && it.expression.isNotBlank() }
        if (visible.isEmpty()) append("No visible curves. ")
        visible.forEach { append("${it.label} = ${it.expression}. ") }
        val f = { v: Double -> ExpressionEngine.formatNumber(v, 2) }
        append("x from ${f(viewport.xMin)} to ${f(viewport.xMax)}, y from ${f(viewport.yMin)} to ${f(viewport.yMax)}.")
        if (traceEnabled && traceY.isFinite()) append(" Trace at x ${f(traceX)}, y ${f(traceY)}.")
    }
    val traceLeftLabel = "Move trace left"
    val traceRightLabel = "Move trace right"

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(extras.surfaceContainerLow)
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("graph_studio_canvas")
                .focusable()
                .onKeyEvent { event ->
                    if (!traceEnabled || event.type != KeyEventType.KeyDown) return@onKeyEvent false
                    when (event.key) {
                        Key.DirectionLeft -> { moveTrace(-1); true }
                        Key.DirectionRight -> { moveTrace(1); true }
                        else -> false
                    }
                }
                .semantics {
                    contentDescription = graphDescription
                    if (traceEnabled) {
                        customActions = listOf(
                            CustomAccessibilityAction(traceLeftLabel) { moveTrace(-1); true },
                            CustomAccessibilityAction(traceRightLabel) { moveTrace(1); true },
                        )
                    }
                }
                // Not keyed on the viewport: that would restart the detector in mid-gesture.
                .pointerInput(traceEnabled) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        var view = latestViewport
                        var travel = Offset.Zero
                        var active = false
                        var multiTouch = false
                        var prevCentroid = Offset.Unspecified
                        do {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                // Two fingers ALWAYS focal-point zoom and pan, with trace on or off.
                                multiTouch = true
                                val newCentroid = event.calculateCentroid(useCurrent = true)
                                if (pressed.all { it.previousPressed } && prevCentroid != Offset.Unspecified && newCentroid != Offset.Unspecified) {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val shouldUpdate = (zoom.isFinite() && zoom > 0f && abs(zoom - 1f) > 0.0005f) ||
                                        pan.getDistance() > 0.1f ||
                                        (newCentroid - prevCentroid).getDistance() > 0.1f
                                    if (shouldUpdate) {
                                        view = view.transformedAround(prevCentroid, newCentroid, zoom, size.width, size.height)
                                        latestOnViewportChange(view)
                                    }
                                }
                                prevCentroid = newCentroid
                                event.changes.forEach { it.consume() }
                            } else if (pressed.size == 1 && !multiTouch) {
                                val change = pressed.first()
                                if (change.isConsumed) break
                                val delta = change.positionChange()
                                travel += delta
                                if (!active && travel.getDistance() > viewConfiguration.touchSlop) {
                                    // With trace on, leave vertical swipes to the surrounding scroll container.
                                    active = !traceEnabled || abs(travel.x) > abs(travel.y)
                                }
                                if (active) {
                                    if (traceEnabled) {
                                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        latestOnTraceXChange(view.xMin + frac * view.xSpan)
                                    } else {
                                        view = view.panByPixels(
                                            panX = delta.x.toDouble(),
                                            panY = delta.y.toDouble(),
                                            canvasWidth = size.width.toDouble(),
                                            canvasHeight = size.height.toDouble(),
                                        )
                                        latestOnViewportChange(view)
                                    }
                                    change.consume()
                                }
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
                .pointerInput(traceEnabled) {
                    detectTapGestures(
                        onTap = { offset ->
                            if (traceEnabled) {
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                latestOnTraceXChange(latestViewport.xMin + frac * latestViewport.xSpan)
                            }
                        },
                        onDoubleTap = { offset ->
                            val zoomed = latestViewport.transformedAround(
                                oldCentroid = offset,
                                newCentroid = offset,
                                zoom = 2.0f,
                                width = size.width,
                                height = size.height,
                            )
                            latestOnViewportChange(zoomed)
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            val xStep = computeNiceStep(viewport.xSpan, 6)
            val yStep = computeNiceStep(viewport.ySpan, 5)

            if (showGrid) {
                val gridStroke = 1.dp.toPx()
                val startX = ceil(viewport.xMin / xStep) * xStep
                var gxVal = startX
                while (gxVal <= viewport.xMax) {
                    val px = ((gxVal - viewport.xMin) / viewport.xSpan * w).toFloat()
                    drawLine(extras.gridLine, Offset(px, 0f), Offset(px, h), strokeWidth = gridStroke)
                    gxVal += xStep
                }
                val startY = ceil(viewport.yMin / yStep) * yStep
                var gyVal = startY
                while (gyVal <= viewport.yMax) {
                    val py = ((viewport.yMax - gyVal) / viewport.ySpan * h).toFloat()
                    drawLine(extras.gridLine, Offset(0f, py), Offset(w, py), strokeWidth = gridStroke)
                    gyVal += yStep
                }
            }

            // Principal coordinate axes
            val yAxisPx = (((0.0 - viewport.xMin) / viewport.xSpan) * w).toFloat()
            val xAxisPx = (((viewport.yMax - 0.0) / viewport.ySpan) * h).toFloat()
            val axisStroke = 1.4.dp.toPx()
            if (xAxisPx in 0f..h) {
                drawLine(extras.axisLine, Offset(0f, xAxisPx), Offset(w, xAxisPx), strokeWidth = axisStroke)
            }
            if (yAxisPx in 0f..w) {
                drawLine(extras.axisLine, Offset(yAxisPx, 0f), Offset(yAxisPx, h), strokeWidth = axisStroke)
            }

            // Axis tick labels
            val clampedXLabelY = (xAxisPx + 30f).coerceIn(32f, h - 14f)
            val startXLabel = ceil(viewport.xMin / xStep) * xStep
            var lx = startXLabel
            while (lx <= viewport.xMax) {
                if (abs(lx) > xStep * 0.01) {
                    val px = ((lx - viewport.xMin) / viewport.xSpan * w).toFloat()
                    if (px in 24f..(w - 24f)) {
                        drawContext.canvas.nativeCanvas.drawText(
                            ExpressionEngine.formatNumber(lx, 2),
                            px - 14f,
                            clampedXLabelY,
                            tickPaint,
                        )
                    }
                }
                lx += xStep
            }

            val clampedYLabelX = (yAxisPx + 10f).coerceIn(12f, w - 72f)
            val startYLabel = ceil(viewport.yMin / yStep) * yStep
            var ly = startYLabel
            while (ly <= viewport.yMax) {
                if (abs(ly) > yStep * 0.01) {
                    val py = ((viewport.yMax - ly) / viewport.ySpan * h).toFloat()
                    if (py in 28f..(h - 24f)) {
                        drawContext.canvas.nativeCanvas.drawText(
                            ExpressionEngine.formatNumber(ly, 2),
                            clampedYLabelX,
                            py + 8f,
                            tickPaint,
                        )
                    }
                }
                ly += yStep
            }

            // Curves
            curves.forEach { curve ->
                if (!curve.isVisible) return@forEach
                val relation = relationMap[curve.id] ?: return@forEach
                val isSelected = curve.id == selectedCurve?.id
                val color = extras.plotPalette[curve.colorIndex.mod(extras.plotPalette.size)]
                val strokePx = if (isSelected) 3.dp.toPx() else 2.2.dp.toPx()
                drawRelation(relation, viewport, angleMode, color, strokePx, paramA = paramA, paramB = paramB, isMini = false)
            }

            // Live trace crosshair
            if (traceEnabled && traceX in viewport.xMin..viewport.xMax) {
                val txPx = ((traceX - viewport.xMin) / viewport.xSpan * w).toFloat()
                drawLine(
                    color = colorScheme.tertiary.copy(alpha = 0.7f),
                    start = Offset(txPx, 0f),
                    end = Offset(txPx, h),
                    strokeWidth = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )
                curves.forEach { curve ->
                    if (!curve.isVisible) return@forEach
                    val rel = relationMap[curve.id] ?: return@forEach
                    val evalExpr = when (rel) {
                        is ParsedRelation.YOfX -> rel.expression
                        is ParsedRelation.ZOfXY -> rel.expression
                        else -> null
                    } ?: return@forEach
                    val yVal = evalExpr.evaluate(traceX, angleMode, 0.0, paramA, paramB, y = 0.0)
                    if (yVal.isFinite()) {
                        val py = ((viewport.yMax - yVal) / viewport.ySpan * h).toFloat()
                        if (py in -12f..(h + 12f)) {
                            val dotColor = extras.plotPalette[curve.colorIndex.mod(extras.plotPalette.size)]
                            drawCircle(color = extras.surfaceContainerLowest, radius = 7.dp.toPx(), center = Offset(txPx, py))
                            drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = Offset(txPx, py))
                        }
                    }
                }
            }
        }

        // Top floating coordinate trace pill (tappable to open Inspection Detail, with Clear button)
        if (traceEnabled && selectedCurve != null) {
            val dotColor = extras.plotPalette[selectedCurve.colorIndex.mod(extras.plotPalette.size)]
            val traceXStr = ExpressionEngine.formatValue(
                value = traceX,
                formatMode = numberFormatMode,
                decimals = 4,
                allowPi = true,
                angleMode = angleMode,
            )
            val traceYStr = ExpressionEngine.formatValue(
                value = traceY,
                formatMode = numberFormatMode,
                decimals = 4,
            )
            val slopeStr = ExpressionEngine.formatValue(
                value = traceSlope,
                formatMode = numberFormatMode,
                decimals = 2,
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = extras.surfaceContainerLowest.copy(alpha = 0.95f),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp)
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .then(
                                if (onOpenInspection != null) Modifier.clickable(role = Role.Button, onClick = onOpenInspection)
                                else Modifier
                            )
                            .testTag("graph_trace_inspect_pill")
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor),
                        )
                        Text(
                            text = if (selectedYOfX != null) "x = $traceXStr · y = $traceYStr" else selectedCurve.expression,
                            style = MonoSmallStyle,
                            color = colorScheme.onSurface,
                        )
                        if (selectedYOfX != null && traceSlope.isFinite()) {
                            Text(
                                text = "m=$slopeStr",
                                style = MonoSmallStyle,
                                color = colorScheme.primary,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (onOpenInspection != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.primaryContainer.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button, onClick = onOpenInspection)
                                    .testTag("graph_trace_inspect_chip"),
                            ) {
                                Text(
                                    text = "Inspect",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        if (onClearTrace != null) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button, onClick = onClearTrace)
                                    .testTag("graph_trace_clear_button"),
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mode indicator hint bottom-left
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = extras.surfaceContainerLowest.copy(alpha = 0.88f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
                .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.7f), RoundedCornerShape(999.dp)),
        ) {
            Text(
                text = if (traceEnabled) "Drag trace · Pinch zoom · $angleMode" else "Pinch zoom · Drag pan · $angleMode",
                style = MonoSmallStyle,
                color = colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }

        // Zoom & Reset Controls bottom-right (accessible 48.dp touch targets)
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = extras.surfaceContainerLowest.copy(alpha = 0.92f),
                modifier = Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IconButton(
                        onClick = onZoomIn,
                        modifier = Modifier.testTag("graph_zoom_in_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Zoom in",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onZoomOut,
                        modifier = Modifier.testTag("graph_zoom_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Zoom out",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onResetView,
                        modifier = Modifier.testTag("graph_reset_view_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = stringResource(R.string.cd_reset_view),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
