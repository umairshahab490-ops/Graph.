package com.example.ui.components

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.example.math.Render3DStyle
import com.example.ui.theme.GraphLabThemeExtras
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class Projected3DPoint(
    val x: Float,
    val y: Float,
    val depth: Float,
)

private data class SurfaceQuad(
    val p0: Projected3DPoint,
    val p1: Projected3DPoint,
    val p2: Projected3DPoint,
    val p3: Projected3DPoint,
    val depth: Float,
    val t: Float,
)

@Composable
fun Surface3DCanvas(
    evalZ: (Double, Double) -> Double,
    azimuthDeg: Float,
    elevationDeg: Float,
    zoom: Float,
    renderStyle: Render3DStyle,
    onOrbitChange: (azimuthDeg: Float, elevationDeg: Float) -> Unit,
    modifier: Modifier = Modifier,
    onZoomChange: ((Float) -> Unit)? = null,
    sliceY: Double? = null,
    domainRadius: Double = 3.2,
    gridResolution: Int = 18,
    normalizeHeight: Boolean = true,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    val axisLabelColor = colorScheme.onSurfaceVariant.toArgb()
    val axisLabelPaint = remember(axisLabelColor) {
        Paint().apply {
            isAntiAlias = true
            color = axisLabelColor
            textSize = 24f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    val latestAzimuth by rememberUpdatedState(azimuthDeg)
    val latestElevation by rememberUpdatedState(elevationDeg)
    val latestZoom by rememberUpdatedState(zoom)
    val latestOnOrbitChange by rememberUpdatedState(onOrbitChange)
    val latestOnZoomChange by rememberUpdatedState(onZoomChange)

    val gestureModifier = Modifier
        .pointerInput(onZoomChange != null) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var multiTouch = false
                do {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2) {
                        multiTouch = true
                        if (pressed.all { it.previousPressed }) {
                            val pan = event.calculatePan()
                            val zoomFactor = event.calculateZoom()
                            if (abs(pan.x) > 0.1f || abs(pan.y) > 0.1f) {
                                val nextAz = ((latestAzimuth - pan.x * 0.45f) % 360f + 360f) % 360f
                                val nextEl = (latestElevation + pan.y * 0.35f).coerceIn(-85f, 85f)
                                latestOnOrbitChange(nextAz, nextEl)
                            }
                            if (zoomFactor.isFinite() && zoomFactor > 0f && abs(zoomFactor - 1f) > 0.001f) {
                                latestOnZoomChange?.invoke(
                                    (latestZoom * zoomFactor).coerceIn(GRAPH_3D_MIN_ZOOM, GRAPH_3D_MAX_ZOOM)
                                )
                            }
                        }
                        event.changes.forEach { it.consume() }
                    } else if (pressed.size == 1 && !multiTouch) {
                        val change = pressed.first()
                        val dragAmount = change.positionChange()
                        if (dragAmount.x != 0f || dragAmount.y != 0f) {
                            change.consume()
                            val nextAz = ((latestAzimuth - dragAmount.x * 0.45f) % 360f + 360f) % 360f
                            val nextEl = (latestElevation + dragAmount.y * 0.35f).coerceIn(-85f, 85f)
                            latestOnOrbitChange(nextAz, nextEl)
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
        .then(
            if (onZoomChange != null) {
                Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { latestOnZoomChange?.invoke(1.0f) },
                    )
                }
            } else {
                Modifier
            }
        )

    Canvas(modifier = modifier.then(gestureModifier)) {
        val w = size.width
        val h = size.height
        if (w <= 10f || h <= 10f) return@Canvas

        val n = gridResolution.coerceIn(10, 26)
        val rMin = -domainRadius
        val rMax = domainRadius
        val zGrid = Array(n + 1) { DoubleArray(n + 1) }

        var zMin = Double.POSITIVE_INFINITY
        var zMax = Double.NEGATIVE_INFINITY
        for (i in 0..n) {
            val x = rMin + ((rMax - rMin) * i) / n
            for (j in 0..n) {
                val y = rMin + ((rMax - rMin) * j) / n
                val z = evalZ(x, y)
                zGrid[i][j] = z
                if (z.isFinite()) {
                    if (z < zMin) zMin = z
                    if (z > zMax) zMax = z
                }
            }
        }
        if (!zMin.isFinite() || !zMax.isFinite()) {
            zMin = -1.0
            zMax = 1.0
        }
        val zSpan = (zMax - zMin).coerceAtLeast(1e-4)

        val azRad = Math.toRadians(azimuthDeg.toDouble())
        val elRad = Math.toRadians(elevationDeg.toDouble())
        val cosA = cos(azRad)
        val sinA = sin(azRad)
        val cosE = cos(elRad)
        val sinE = sin(elRad)
        val scale = min(w, h) * 0.095f * zoom
        val cx = w * 0.5f
        val cy = h * 0.55f

        fun normZ(zRaw: Double): Double {
            return if (normalizeHeight) {
                ((zRaw - zMin) / zSpan - 0.5) * 3.0
            } else {
                zRaw.coerceIn(-4.5, 4.5)
            }
        }

        fun project(x: Double, y: Double, zRaw: Double): Projected3DPoint {
            val zn = normZ(zRaw)
            val rx = x * cosA - y * sinA
            val ry = x * sinA + y * cosA
            val sy = ry * sinE - zn * cosE
            val depth = (ry * cosE + zn * sinE).toFloat()
            return Projected3DPoint(
                x = cx + (rx * scale).toFloat(),
                y = cy + (sy * scale).toFloat(),
                depth = depth,
            )
        }

        val baseZ = if (normalizeHeight) zMin else -1.5

        // Bounding floor frame
        val c00 = project(rMin, rMin, baseZ)
        val c10 = project(rMax, rMin, baseZ)
        val c11 = project(rMax, rMax, baseZ)
        val c01 = project(rMin, rMax, baseZ)
        val floorPath = Path().apply {
            moveTo(c00.x, c00.y)
            lineTo(c10.x, c10.y)
            lineTo(c11.x, c11.y)
            lineTo(c01.x, c01.y)
            close()
        }
        drawPath(
            path = floorPath,
            color = extras.gridLine,
            style = Stroke(width = 1.dp.toPx()),
        )

        // Axes rays & labels
        val origin = project(0.0, 0.0, baseZ)
        val axX = project(rMax * 1.05, 0.0, baseZ)
        val axY = project(0.0, rMax * 1.05, baseZ)
        val axZ = project(0.0, 0.0, if (normalizeHeight) zMax else 2.2)
        val axisStroke = 1.dp.toPx()
        drawLine(extras.axisLine.copy(alpha = 0.7f), Offset(origin.x, origin.y), Offset(axX.x, axX.y), strokeWidth = axisStroke)
        drawLine(extras.axisLine.copy(alpha = 0.7f), Offset(origin.x, origin.y), Offset(axY.x, axY.y), strokeWidth = axisStroke)
        drawLine(extras.axisLine.copy(alpha = 0.7f), Offset(origin.x, origin.y), Offset(axZ.x, axZ.y), strokeWidth = axisStroke)

        drawContext.canvas.nativeCanvas.apply {
            drawText("x", axX.x + 6f, axX.y + 4f, axisLabelPaint)
            drawText("y", axY.x + 6f, axY.y + 4f, axisLabelPaint)
            drawText("z", axZ.x + 6f, axZ.y - 6f, axisLabelPaint)
        }

        fun colorForFraction(tRaw: Float): Color {
            val t = tRaw.coerceIn(0f, 1f)
            return if (extras.isDark) {
                val r = (74 + t * 180).roundToInt().coerceIn(0, 255)
                val g = (140 + (1f - abs(t - 0.5f) * 2f) * 60).roundToInt().coerceIn(0, 255)
                val b = (240 - t * 145).roundToInt().coerceIn(0, 255)
                Color(r, g, b)
            } else {
                val r = (24 + t * 148).roundToInt().coerceIn(0, 255)
                val g = (84 + (1f - abs(t - 0.5f) * 2f) * 48).roundToInt().coerceIn(0, 255)
                val b = (168 - t * 115).roundToInt().coerceIn(0, 255)
                Color(r, g, b)
            }
        }

        if (renderStyle == Render3DStyle.POINTS) {
            val radius = 2.6.dp.toPx()
            for (i in 0..n) {
                val x = rMin + ((rMax - rMin) * i) / n
                for (j in 0..n) {
                    val y = rMin + ((rMax - rMin) * j) / n
                    val z = zGrid[i][j]
                    if (!z.isFinite()) continue
                    val p = project(x, y, z)
                    val t = if (normalizeHeight) ((z - zMin) / zSpan).toFloat() else ((z + 2.0) / 4.0).toFloat()
                    drawCircle(
                        color = colorForFraction(t),
                        radius = radius,
                        center = Offset(p.x, p.y),
                    )
                }
            }
        } else {
            val quads = ArrayList<SurfaceQuad>(n * n)
            for (i in 0 until n) {
                val x0 = rMin + ((rMax - rMin) * i) / n
                val x1 = rMin + ((rMax - rMin) * (i + 1)) / n
                for (j in 0 until n) {
                    val y0 = rMin + ((rMax - rMin) * j) / n
                    val y1 = rMin + ((rMax - rMin) * (j + 1)) / n
                    val z00 = zGrid[i][j]
                    val z10 = zGrid[i + 1][j]
                    val z11 = zGrid[i + 1][j + 1]
                    val z01 = zGrid[i][j + 1]
                    if (!z00.isFinite() || !z10.isFinite() || !z11.isFinite() || !z01.isFinite()) continue
                    val p00 = project(x0, y0, z00)
                    val p10 = project(x1, y0, z10)
                    val p11 = project(x1, y1, z11)
                    val p01 = project(x0, y1, z01)
                    val avgDepth = (p00.depth + p10.depth + p11.depth + p01.depth) * 0.25f
                    val avgZ = (z00 + z10 + z11 + z01) * 0.25
                    val t = if (normalizeHeight) ((avgZ - zMin) / zSpan).toFloat() else ((avgZ + 2.0) / 4.0).toFloat()
                    quads.add(SurfaceQuad(p00, p10, p11, p01, avgDepth, t))
                }
            }
            // Painter's sort: draw back-to-front (smaller depth in view coords or descending depth depending on projection;
            // here depth increases into/away consistently so sorting ascending matches HTML unified view)
            quads.sortBy { it.depth }

            val gridStrokeColor = if (extras.isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.38f)
            val wireWidth = 0.9.dp.toPx()
            val quadPath = Path()
            for (q in quads) {
                val baseColor = colorForFraction(q.t)
                quadPath.reset()
                quadPath.moveTo(q.p0.x, q.p0.y)
                quadPath.lineTo(q.p1.x, q.p1.y)
                quadPath.lineTo(q.p2.x, q.p2.y)
                quadPath.lineTo(q.p3.x, q.p3.y)
                quadPath.close()
                if (renderStyle == Render3DStyle.SHADED) {
                    drawPath(path = quadPath, color = baseColor.copy(alpha = 0.85f), style = Fill)
                    drawPath(path = quadPath, color = gridStrokeColor, style = Stroke(width = 0.6.dp.toPx()))
                } else {
                    drawPath(path = quadPath, color = baseColor.copy(alpha = 0.9f), style = Stroke(width = wireWidth))
                }
            }
        }

        // Highlighted 2D slice curve on the 3D surface (y = sliceY)
        if (sliceY != null) {
            val slicePath = Path()
            var penDown = false
            val sliceSamples = 48
            for (i in 0..sliceSamples) {
                val x = rMin + ((rMax - rMin) * i) / sliceSamples
                val z = evalZ(x, sliceY)
                if (!z.isFinite()) {
                    penDown = false
                    continue
                }
                val p = project(x, sliceY, z)
                if (!penDown) {
                    slicePath.moveTo(p.x, p.y)
                    penDown = true
                } else {
                    slicePath.lineTo(p.x, p.y)
                }
            }
            drawPath(
                path = slicePath,
                color = colorScheme.tertiary,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}
