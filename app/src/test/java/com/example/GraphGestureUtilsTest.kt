package com.example

import androidx.compose.ui.geometry.Offset
import com.example.math.GraphViewport
import com.example.ui.components.GRAPH_MAX_SPAN
import com.example.ui.components.GRAPH_MIN_SPAN
import com.example.ui.components.PlotZoomState
import com.example.ui.components.panByPixels
import com.example.ui.components.zoomAroundFocalPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphGestureUtilsTest {

    @Test
    fun zoomAroundFocalPointKeepsAnchorWorldCoordinatePixelLocked() {
        val initial = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 16.0, ySpan = 9.0)
        val width = 1000.0
        val height = 600.0
        val focalX = 250.0
        val focalY = 180.0

        val worldXBefore = initial.xMin + (focalX / width) * initial.xSpan
        val worldYBefore = initial.yMax - (focalY / height) * initial.ySpan

        // Pinch zoom IN 2.5x around off-center point (250, 180)
        val zoomedIn = initial.zoomAroundFocalPoint(
            oldFocalX = focalX,
            oldFocalY = focalY,
            newFocalX = focalX,
            newFocalY = focalY,
            zoomFactor = 2.5,
            canvasWidth = width,
            canvasHeight = height,
        )
        val worldXAfter = zoomedIn.xMin + (focalX / width) * zoomedIn.xSpan
        val worldYAfter = zoomedIn.yMax - (focalY / height) * zoomedIn.ySpan

        assertEquals(worldXBefore, worldXAfter, 1e-9)
        assertEquals(worldYBefore, worldYAfter, 1e-9)
        assertEquals(16.0 / 2.5, zoomedIn.xSpan, 1e-9)
        assertEquals(9.0 / 2.5, zoomedIn.ySpan, 1e-9)

        // Pinch zoom OUT 0.4x simultaneously panning centroid to (620, 410)
        val zoomedAndPanned = zoomedIn.zoomAroundFocalPoint(
            oldFocalX = focalX,
            oldFocalY = focalY,
            newFocalX = 620.0,
            newFocalY = 410.0,
            zoomFactor = 0.4,
            canvasWidth = width,
            canvasHeight = height,
        )
        val worldXMoved = zoomedAndPanned.xMin + (620.0 / width) * zoomedAndPanned.xSpan
        val worldYMoved = zoomedAndPanned.yMax - (410.0 / height) * zoomedAndPanned.ySpan

        assertEquals(worldXBefore, worldXMoved, 1e-9)
        assertEquals(worldYBefore, worldYMoved, 1e-9)
    }

    @Test
    fun zoomRespectsMinAndMaxSpanClampsAndHandlesInvalidZoomFactor() {
        val initial = GraphViewport(centerX = 2.0, centerY = -1.0, xSpan = 10.0, ySpan = 10.0)

        val superZoomIn = initial.zoomAroundFocalPoint(500.0, 500.0, 500.0, 500.0, 10_000.0, 1000.0, 1000.0)
        assertEquals(GRAPH_MIN_SPAN, superZoomIn.xSpan, 1e-9)
        assertEquals(GRAPH_MIN_SPAN, superZoomIn.ySpan, 1e-9)

        val superZoomOut = initial.zoomAroundFocalPoint(500.0, 500.0, 500.0, 500.0, 0.0001, 1000.0, 1000.0)
        assertEquals(GRAPH_MAX_SPAN, superZoomOut.xSpan, 1e-9)
        assertEquals(GRAPH_MAX_SPAN, superZoomOut.ySpan, 1e-9)

        val nanZoom = initial.zoomAroundFocalPoint(500.0, 500.0, 500.0, 500.0, Double.NaN, 1000.0, 1000.0)
        assertEquals(10.0, nanZoom.xSpan, 1e-9)
        assertEquals(2.0, nanZoom.centerX, 1e-9)
    }

    @Test
    fun panByPixelsMovesViewportInOppositeWorldDirection() {
        val initial = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 10.0, ySpan = 8.0)
        val panned = initial.panByPixels(panX = 100.0, panY = 50.0, canvasWidth = 1000.0, canvasHeight = 400.0)
        assertEquals(-1.0, panned.centerX, 1e-9)
        assertEquals(1.0, panned.centerY, 1e-9)
    }

    @Test
    fun plotZoomStateKeepsFocalPointFixedAndResetsAtMinZoom() {
        val s0 = PlotZoomState()
        assertFalse(s0.isZoomed)

        val anchor = Offset(120f, 80f)
        val s1 = s0.transformAround(anchor, anchor, 2.5f)
        assertTrue(s1.isZoomed)
        assertEquals(2.5f, s1.zoom, 1e-5f)
        // Base pixel mapped back through s1 must equal anchor
        assertEquals(anchor.x, s1.panX + anchor.x * s1.zoom, 1e-4f)
        assertEquals(anchor.y, s1.panY + anchor.y * s1.zoom, 1e-4f)

        val reset = s1.transformAround(anchor, anchor, 0.2f, minZoom = 1f)
        assertFalse(reset.isZoomed)
        assertEquals(1f, reset.zoom, 1e-5f)
        assertEquals(0f, reset.panX, 1e-5f)
        assertEquals(0f, reset.panY, 1e-5f)
    }
}
