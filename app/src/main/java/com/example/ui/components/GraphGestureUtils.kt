package com.example.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import com.example.math.GraphViewport
import kotlin.math.abs

const val GRAPH_MIN_SPAN = 0.05
const val GRAPH_MAX_SPAN = 2000.0
const val GRAPH_3D_MIN_ZOOM = 0.4f
const val GRAPH_3D_MAX_ZOOM = 3.5f

/**
 * Pure focal-point transform for any 2D graph viewport.
 * Anchors the world coordinate beneath [oldFocalPx] so that after scaling by [zoomFactor]
 * it sits precisely beneath [newFocalPx], eliminating drift during pinch-zoom and two-finger pan.
 */
fun GraphViewport.zoomAroundFocalPoint(
    oldFocalX: Double,
    oldFocalY: Double,
    newFocalX: Double,
    newFocalY: Double,
    zoomFactor: Double,
    canvasWidth: Double,
    canvasHeight: Double,
    minSpan: Double = GRAPH_MIN_SPAN,
    maxSpan: Double = GRAPH_MAX_SPAN,
): GraphViewport {
    if (canvasWidth <= 0.0 || canvasHeight <= 0.0) return this
    val safeZoom = if (zoomFactor.isFinite() && zoomFactor > 0.0) zoomFactor else 1.0
    val newXSpan = (xSpan / safeZoom).coerceIn(minSpan, maxSpan)
    val newYSpan = (ySpan / safeZoom).coerceIn(minSpan, maxSpan)

    val worldX = xMin + (oldFocalX / canvasWidth) * xSpan
    val worldY = yMax - (oldFocalY / canvasHeight) * ySpan

    val newXMin = worldX - (newFocalX / canvasWidth) * newXSpan
    val newYMax = worldY + (newFocalY / canvasHeight) * newYSpan

    return GraphViewport(
        centerX = newXMin + newXSpan * 0.5,
        centerY = newYMax - newYSpan * 0.5,
        xSpan = newXSpan,
        ySpan = newYSpan,
    )
}

/**
 * Pure pixel-pan transform for a 2D viewport.
 */
fun GraphViewport.panByPixels(
    panX: Double,
    panY: Double,
    canvasWidth: Double,
    canvasHeight: Double,
): GraphViewport {
    if (canvasWidth <= 0.0 || canvasHeight <= 0.0) return this
    return copy(
        centerX = centerX - (panX / canvasWidth) * xSpan,
        centerY = centerY + (panY / canvasHeight) * ySpan,
    )
}

/**
 * Reusable Compose transform helper wrapping [zoomAroundFocalPoint] with Offset coordinates.
 */
fun GraphViewport.transformedAround(
    oldCentroid: Offset,
    newCentroid: Offset,
    zoom: Float,
    width: Int,
    height: Int,
    minSpan: Double = GRAPH_MIN_SPAN,
    maxSpan: Double = GRAPH_MAX_SPAN,
): GraphViewport {
    if (width <= 0 || height <= 0) return this
    val safeZoom = if (zoom.isFinite() && zoom > 0f) zoom.toDouble() else 1.0
    val validOld = oldCentroid != Offset.Unspecified && oldCentroid.x.isFinite() && oldCentroid.y.isFinite()
    val validNew = newCentroid != Offset.Unspecified && newCentroid.x.isFinite() && newCentroid.y.isFinite()
    if (!validOld || !validNew) {
        return zoomAroundFocalPoint(
            oldFocalX = width * 0.5,
            oldFocalY = height * 0.5,
            newFocalX = width * 0.5,
            newFocalY = height * 0.5,
            zoomFactor = safeZoom,
            canvasWidth = width.toDouble(),
            canvasHeight = height.toDouble(),
            minSpan = minSpan,
            maxSpan = maxSpan,
        )
    }
    return zoomAroundFocalPoint(
        oldFocalX = oldCentroid.x.toDouble(),
        oldFocalY = oldCentroid.y.toDouble(),
        newFocalX = newCentroid.x.toDouble(),
        newFocalY = newCentroid.y.toDouble(),
        zoomFactor = safeZoom,
        canvasWidth = width.toDouble(),
        canvasHeight = height.toDouble(),
        minSpan = minSpan,
        maxSpan = maxSpan,
    )
}

/**
 * Shared multi-touch pinch-to-zoom and pan modifier for any graph canvas inside the app.
 *
 * - Two fingers ALWAYS pinch-zoom smoothly around the exact centroid and pan simultaneously,
 *   immediately consuming events so parent scroll containers never steal the pinch.
 * - Single-finger pan runs only when [allowSingleFingerPan] returns true (e.g., always on main
 *   studios, or when zoomed in inside scrollable cards so normal page scrolling keeps working).
 * - When [onDoubleTap] is provided, double-tapping triggers contextual zoom-in or reset.
 */
fun Modifier.pinchZoomPan(
    viewport: GraphViewport,
    onViewportChange: (GraphViewport) -> Unit,
    allowSingleFingerPan: () -> Boolean = { true },
    minSpan: Double = GRAPH_MIN_SPAN,
    maxSpan: Double = GRAPH_MAX_SPAN,
    onDoubleTap: ((Offset, Int, Int) -> Unit)? = null,
): Modifier = composed {
    val latestViewport by rememberUpdatedState(viewport)
    val latestOnViewportChange by rememberUpdatedState(onViewportChange)
    val latestAllowPan by rememberUpdatedState(allowSingleFingerPan)
    val latestOnDoubleTap by rememberUpdatedState(onDoubleTap)

    this
        .pointerInput(minSpan, maxSpan) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var view = latestViewport
                var travel = Offset.Zero
                var dragging = false
                var multiTouch = false
                var prevCentroid = Offset.Unspecified

                do {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2) {
                        multiTouch = true
                        val newCentroid = event.calculateCentroid(useCurrent = true)
                        if (pressed.all { it.previousPressed } && prevCentroid != Offset.Unspecified && newCentroid != Offset.Unspecified) {
                            val zoom = event.calculateZoom()
                            val pan = event.calculatePan()
                            val shouldUpdate = (zoom.isFinite() && zoom > 0f && abs(zoom - 1f) > 0.0005f) ||
                                pan.getDistance() > 0.1f ||
                                (newCentroid - prevCentroid).getDistance() > 0.1f

                            if (shouldUpdate) {
                                view = view.transformedAround(
                                    oldCentroid = prevCentroid,
                                    newCentroid = newCentroid,
                                    zoom = zoom,
                                    width = size.width,
                                    height = size.height,
                                    minSpan = minSpan,
                                    maxSpan = maxSpan,
                                )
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
                        if (!dragging && travel.getDistance() > viewConfiguration.touchSlop) {
                            dragging = latestAllowPan()
                        }
                        if (dragging) {
                            view = view.panByPixels(
                                panX = delta.x.toDouble(),
                                panY = delta.y.toDouble(),
                                canvasWidth = size.width.toDouble(),
                                canvasHeight = size.height.toDouble(),
                            )
                            latestOnViewportChange(view)
                            change.consume()
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
        .then(
            if (onDoubleTap != null) {
                Modifier.pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            latestOnDoubleTap?.invoke(offset, size.width, size.height)
                        },
                    )
                }
            } else {
                Modifier
            }
        )
}

/**
 * Simple normalized zoom+pan state for non-Cartesian canvases (e.g., Physics Lab projectile & oscillator plots).
 */
data class PlotZoomState(
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
) {
    val isZoomed: Boolean get() = zoom > 1.02f || abs(panX) > 1f || abs(panY) > 1f

    fun transformAround(
        oldCentroid: Offset,
        newCentroid: Offset,
        zoomFactor: Float,
        minZoom: Float = 1f,
        maxZoom: Float = 6f,
    ): PlotZoomState {
        val safeFactor = if (zoomFactor.isFinite() && zoomFactor > 0f) zoomFactor else 1f
        val nextZoom = (zoom * safeFactor).coerceIn(minZoom, maxZoom)
        val scaleRatio = nextZoom / zoom
        val nextPanX = if (oldCentroid != Offset.Unspecified && newCentroid != Offset.Unspecified) {
            newCentroid.x - (oldCentroid.x - panX) * scaleRatio
        } else {
            panX
        }
        val nextPanY = if (oldCentroid != Offset.Unspecified && newCentroid != Offset.Unspecified) {
            newCentroid.y - (oldCentroid.y - panY) * scaleRatio
        } else {
            panY
        }
        return if (nextZoom <= 1.01f && minZoom >= 1f) {
            PlotZoomState(zoom = 1f, panX = 0f, panY = 0f)
        } else {
            PlotZoomState(zoom = nextZoom, panX = nextPanX, panY = nextPanY)
        }
    }

    fun panBy(dx: Float, dy: Float): PlotZoomState = copy(panX = panX + dx, panY = panY + dy)
}

/**
 * Shared pinch-to-zoom + pan + double-tap modifier for normalized [PlotZoomState] canvases
 * (e.g., Physics Lab simulations & Learn thumbnails).
 */
fun Modifier.plotPinchZoomPan(
    state: PlotZoomState,
    onStateChange: (PlotZoomState) -> Unit,
    minZoom: Float = 1f,
    maxZoom: Float = 6f,
): Modifier = composed {
    val latestState by rememberUpdatedState(state)
    val latestOnChange by rememberUpdatedState(onStateChange)

    this
        .pointerInput(minZoom, maxZoom) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                var current = latestState
                var travel = Offset.Zero
                var dragging = false
                var multiTouch = false
                var prevCentroid = Offset.Unspecified
                do {
                    val event = awaitPointerEvent()
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size >= 2) {
                        multiTouch = true
                        val newCentroid = event.calculateCentroid(useCurrent = true)
                        if (pressed.all { it.previousPressed } && prevCentroid != Offset.Unspecified && newCentroid != Offset.Unspecified) {
                            val zoomFactor = event.calculateZoom()
                            current = current.transformAround(
                                oldCentroid = prevCentroid,
                                newCentroid = newCentroid,
                                zoomFactor = zoomFactor,
                                minZoom = minZoom,
                                maxZoom = maxZoom,
                            )
                            latestOnChange(current)
                        }
                        prevCentroid = newCentroid
                        event.changes.forEach { it.consume() }
                    } else if (pressed.size == 1 && !multiTouch) {
                        val change = pressed.first()
                        if (change.isConsumed) break
                        val delta = change.positionChange()
                        travel += delta
                        if (!dragging && travel.getDistance() > viewConfiguration.touchSlop) {
                            dragging = current.isZoomed
                        }
                        if (dragging) {
                            current = current.panBy(delta.x, delta.y)
                            latestOnChange(current)
                            change.consume()
                        }
                    }
                } while (event.changes.any { it.pressed })
            }
        }
        .pointerInput(minZoom, maxZoom) {
            detectTapGestures(
                onDoubleTap = { tapOffset ->
                    val s = latestState
                    if (s.zoom > 1.25f) {
                        latestOnChange(PlotZoomState())
                    } else {
                        latestOnChange(s.transformAround(tapOffset, tapOffset, 2.2f, minZoom, maxZoom))
                    }
                },
            )
        }
}
