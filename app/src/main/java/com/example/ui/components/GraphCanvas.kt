package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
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
import com.example.math.ParseResult
import com.example.math.PlotCurve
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

private fun DrawScope.drawCurvePath(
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
        val y = compiled.evaluate(x, angleMode, 0.0, paramA, paramB)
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
            when (val res = ExpressionEngine.parse(expr)) {
                is ParseResult.Success -> res.expression to colorIdx
                is ParseResult.Error -> null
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
        compiledCurves.forEach { (compiled, colorIdx) ->
            val curveColor = extras.plotPalette[colorIdx.mod(extras.plotPalette.size)]
            drawCurvePath(compiled, viewport, angleMode, curveColor, pxStroke, sampleStepPx = 2f, paramA = paramA, paramB = paramB)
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
    onOpenInspection: (() -> Unit)? = null,
    onClearTrace: (() -> Unit)? = null,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme

    val compiledMap = remember(curves) {
        curves.associate { curve ->
            val result = ExpressionEngine.parse(curve.expression)
            curve.id to (result as? ParseResult.Success)?.expression
        }
    }

    val tickTextColor = colorScheme.onSurfaceVariant.toArgb()
    val tickPaint = remember(tickTextColor) {
        Paint().apply {
            isAntiAlias = true
            color = tickTextColor
            textSize = 26f
            typeface = Typeface.MONOSPACE
        }
    }

    val selectedCurve = curves.firstOrNull { it.id == selectedCurveId } ?: curves.firstOrNull()
    val selectedCompiled = selectedCurve?.let { compiledMap[it.id] }
    val traceY = remember(selectedCompiled, traceX, angleMode, paramA, paramB) {
        selectedCompiled?.evaluate(traceX, angleMode, 0.0, paramA, paramB) ?: Double.NaN
    }
    val traceSlope = remember(selectedCompiled, traceX, angleMode, paramA, paramB) {
        selectedCompiled?.derivativeAt(traceX, angleMode, paramA, paramB) ?: Double.NaN
    }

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
                .pointerInput(traceEnabled, viewport.xMin, viewport.xMax, viewport.yMin, viewport.yMax) {
                    if (traceEnabled) {
                        detectHorizontalDragGestures { change, _ ->
                            change.consume()
                            val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onTraceXChange(viewport.xMin + frac * viewport.xSpan)
                        }
                    } else {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newXSpan = (viewport.xSpan / zoom).coerceIn(0.4, 1000.0)
                            val newYSpan = (viewport.ySpan / zoom).coerceIn(0.4, 1000.0)
                            val dx = -(pan.x / size.width.toFloat()) * newXSpan
                            val dy = (pan.y / size.height.toFloat()) * newYSpan
                            onViewportChange(
                                GraphViewport(
                                    centerX = viewport.centerX + dx,
                                    centerY = viewport.centerY + dy,
                                    xSpan = newXSpan,
                                    ySpan = newYSpan,
                                )
                            )
                        }
                    }
                }
                .pointerInput(traceEnabled, viewport.xMin, viewport.xSpan) {
                    detectTapGestures { offset ->
                        if (traceEnabled) {
                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            onTraceXChange(viewport.xMin + frac * viewport.xSpan)
                        }
                    }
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
                val compiled = compiledMap[curve.id] ?: return@forEach
                val isSelected = curve.id == selectedCurve?.id
                val color = extras.plotPalette[curve.colorIndex.mod(extras.plotPalette.size)]
                val strokePx = if (isSelected) 3.dp.toPx() else 2.2.dp.toPx()
                drawCurvePath(compiled, viewport, angleMode, color, strokePx, sampleStepPx = 2f, paramA = paramA, paramB = paramB)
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
                    val compiled = compiledMap[curve.id] ?: return@forEach
                    val yVal = compiled.evaluate(traceX, angleMode, 0.0, paramA, paramB)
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
                                if (onOpenInspection != null) Modifier.clickable(onClick = onOpenInspection)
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
                            text = "x = ${ExpressionEngine.formatNumber(traceX, 4)} · y = ${ExpressionEngine.formatNumber(traceY, 4)}",
                            style = MonoSmallStyle,
                            color = colorScheme.onSurface,
                        )
                        if (traceSlope.isFinite()) {
                            Text(
                                text = "m=${ExpressionEngine.formatNumber(traceSlope, 2)}",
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
                                    .clickable(onClick = onOpenInspection)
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
                                    .clickable(onClick = onClearTrace)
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
                text = if (traceEnabled) "Drag to trace · $angleMode" else "Pinch/drag to pan · $angleMode",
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
