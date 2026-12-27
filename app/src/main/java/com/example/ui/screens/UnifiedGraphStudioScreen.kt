package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.R
import com.example.math.AngleMode
import com.example.math.ExpressionEngine
import com.example.math.GraphViewport
import com.example.math.NumberFormatMode
import com.example.math.ParsedRelation
import com.example.math.Render3DStyle
import com.example.math.RelationParseResult
import com.example.math.ViewDimensionMode
import com.example.ui.components.NumberFormatToggle
import com.example.ui.components.Surface3DCanvas
import com.example.ui.components.formatMathAnnotatedString
import com.example.ui.components.transformedAround
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun UnifiedGraphStudioScreen(
    expression: String,
    viewMode: ViewDimensionMode,
    viewport2D: GraphViewport,
    angleMode: AngleMode,
    numberFormatMode: NumberFormatMode,
    sliceY: Double,
    paramA: Double,
    paramB: Double,
    traceX: Double,
    azimuthDeg: Float,
    elevationDeg: Float,
    zoom3D: Float,
    isWireframe: Boolean,
    onBack: () -> Unit,
    onViewModeChange: (ViewDimensionMode) -> Unit,
    onExpressionChange: (String) -> Unit,
    onNumberFormatChange: (NumberFormatMode) -> Unit,
    onSliceYChange: (Double) -> Unit,
    onParamAChange: (Double) -> Unit,
    onTraceXChange: (Double) -> Unit,
    onViewport2DChange: (GraphViewport) -> Unit = {},
    onOrbitChange: (Float, Float) -> Unit,
    onZoom3DChange: (Float) -> Unit,
    onToggleWireframe: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    var showKeyboard by remember { mutableStateOf(false) }

    val parsedResult = remember(expression) {
        ExpressionEngine.parseRelation(expression)
    }
    val compiledExpr = remember(parsedResult) {
        when (val rel = (parsedResult as? RelationParseResult.Success)?.relation) {
            is ParsedRelation.ZOfXY -> rel.expression
            is ParsedRelation.YOfX -> rel.expression
            is ParsedRelation.XOfY -> rel.expression
            is ParsedRelation.Implicit -> rel.diffExpression
            is ParsedRelation.Inequality -> rel.diffExpression
            null -> null
        }
    }
    val parseError = (parsedResult as? RelationParseResult.Error)?.message

    val traceZ = remember(compiledExpr, traceX, sliceY, angleMode, paramA, paramB) {
        compiledExpr?.evaluate(traceX, angleMode, 0.0, paramA, paramB, y = sliceY) ?: Double.NaN
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
        ) {
            // Compact Header with Split / 2D / 3D Switcher
            Surface(
                color = extras.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("unified_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = if (viewMode == ViewDimensionMode.MODE_3D) {
                                    stringResource(R.string.studio_3d_title)
                                } else {
                                    stringResource(R.string.unified_studio_title)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(extras.surfaceContainer)
                                    .padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ViewDimensionMode.entries.forEach { mode ->
                                    val selected = viewMode == mode
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (selected) extras.surfaceContainerLowest
                                                else colorScheme.surface.copy(alpha = 0f),
                                            )
                                            .clickable(role = Role.Button) { onViewModeChange(mode) }
                                            .testTag("unified_view_${mode.name.lowercase()}")
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onResetAll,
                                modifier = Modifier.testTag("unified_reset_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CenterFocusStrong,
                                    contentDescription = stringResource(R.string.cd_reset_view),
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                }
            }

            // Interactive Viewport Stack (Split, 2D only, or 3D only)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (viewMode != ViewDimensionMode.MODE_3D) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(extras.surfaceContainerLowest),
                    ) {
                        val latestViewport2D by rememberUpdatedState(viewport2D)
                        val latestOnViewport2DChange by rememberUpdatedState(onViewport2DChange)
                        val latestOnTraceXChange by rememberUpdatedState(onTraceXChange)
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("unified_canvas_2d")
                                .pointerInput(Unit) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        var view = latestViewport2D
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
                                                        )
                                                        latestOnViewport2DChange(view)
                                                    }
                                                }
                                                prevCentroid = newCentroid
                                                event.changes.forEach { it.consume() }
                                            } else if (pressed.size == 1 && !multiTouch) {
                                                val change = pressed.first()
                                                val delta = change.positionChange()
                                                if (abs(delta.x) > abs(delta.y) && abs(delta.x) > 0.5f) {
                                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                    latestOnTraceXChange(view.xMin + frac * view.xSpan)
                                                    change.consume()
                                                }
                                            }
                                        } while (event.changes.any { it.pressed })
                                    }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures(
                                        onTap = { offset ->
                                            val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                            latestOnTraceXChange(latestViewport2D.xMin + frac * latestViewport2D.xSpan)
                                        },
                                        onDoubleTap = { offset ->
                                            val zoomed = latestViewport2D.transformedAround(
                                                oldCentroid = offset,
                                                newCentroid = offset,
                                                zoom = 2.0f,
                                                width = size.width,
                                                height = size.height,
                                            )
                                            latestOnViewport2DChange(zoomed)
                                        },
                                    )
                                },
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 0f || h <= 0f) return@Canvas

                            val gridStroke = 1.dp.toPx()
                            for (i in 1 until 8) {
                                val gx = w * (i / 8f)
                                drawLine(extras.gridLine, Offset(gx, 0f), Offset(gx, h), gridStroke)
                            }
                            for (j in 1 until 4) {
                                val gy = h * (j / 4f)
                                drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), gridStroke)
                            }

                            val yAxisPx = (((0.0 - viewport2D.xMin) / viewport2D.xSpan) * w).toFloat()
                            val xAxisPx = (((viewport2D.yMax - 0.0) / viewport2D.ySpan) * h).toFloat()
                            if (xAxisPx in 0f..h) {
                                drawLine(extras.axisLine, Offset(0f, xAxisPx), Offset(w, xAxisPx), 1.4.dp.toPx())
                            }
                            if (yAxisPx in 0f..w) {
                                drawLine(extras.axisLine, Offset(yAxisPx, 0f), Offset(yAxisPx, h), 1.4.dp.toPx())
                            }

                            if (compiledExpr != null) {
                                val path = Path()
                                var penDown = false
                                var prevPy = 0f
                                var px = 0f
                                while (px <= w) {
                                    val xv = viewport2D.xMin + (px / w) * viewport2D.xSpan
                                    val zv = compiledExpr.evaluate(xv, angleMode, 0.0, paramA, paramB, y = sliceY)
                                    if (zv.isFinite()) {
                                        val py = ((viewport2D.yMax - zv) / viewport2D.ySpan * h).toFloat()
                                        val jump = penDown && abs(py - prevPy) > h * 0.9f
                                        if (!penDown || jump) {
                                            path.moveTo(px, py.coerceIn(-h, h * 2f))
                                            penDown = true
                                        } else {
                                            path.lineTo(px, py.coerceIn(-h, h * 2f))
                                        }
                                        prevPy = py
                                    } else {
                                        penDown = false
                                    }
                                    px += 2f
                                }
                                drawPath(
                                    path = path,
                                    color = colorScheme.tertiary,
                                    style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }

                            if (traceX in viewport2D.xMin..viewport2D.xMax && traceZ.isFinite()) {
                                val tx = ((traceX - viewport2D.xMin) / viewport2D.xSpan * w).toFloat()
                                val ty = ((viewport2D.yMax - traceZ) / viewport2D.ySpan * h).toFloat()
                                drawLine(
                                    color = colorScheme.tertiary.copy(alpha = 0.65f),
                                    start = Offset(tx, 0f),
                                    end = Offset(tx, h),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f),
                                )
                                drawCircle(extras.surfaceContainerLowest, 6.dp.toPx(), Offset(tx, ty))
                                drawCircle(colorScheme.tertiary, 4.dp.toPx(), Offset(tx, ty))
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                                modifier = Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.tertiary),
                                    )
                                    val xText = ExpressionEngine.formatValue(
                                        traceX, numberFormatMode, decimals = 2, allowPi = true, angleMode = angleMode,
                                    )
                                    val zText = ExpressionEngine.formatValue(traceZ, numberFormatMode, decimals = 2)
                                    Text(
                                        text = "x = $xText · z = $zText",
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                                modifier = Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append("R")
                                        withStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.72.em)) {
                                            append("2")
                                        }
                                        append(" Slice")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    if (viewMode == ViewDimensionMode.SPLIT) {
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                    }
                }

                if (viewMode != ViewDimensionMode.MODE_2D) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .background(extras.surfaceContainerLowest),
                    ) {
                        Surface3DCanvas(
                            evalZ = { x, y ->
                                compiledExpr?.evaluate(x, angleMode, 0.0, paramA, paramB, y = y) ?: 0.0
                            },
                            azimuthDeg = azimuthDeg,
                            elevationDeg = elevationDeg,
                            zoom = zoom3D,
                            renderStyle = if (isWireframe) Render3DStyle.WIRE else Render3DStyle.SHADED,
                            onOrbitChange = onOrbitChange,
                            onZoomChange = onZoom3DChange,
                            sliceY = sliceY,
                            domainRadius = 3.2,
                            gridResolution = 18,
                            normalizeHeight = false,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("unified_canvas_3d"),
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                                modifier = Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colorScheme.primary),
                                    )
                                    Text(
                                        text = "θ = ${azimuthDeg.roundToInt()}° · φ = ${elevationDeg.roundToInt()}°",
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button, onClick = onToggleWireframe)
                                    .testTag("unified_toggle_wire_button"),
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append("R")
                                        withStyle(SpanStyle(baselineShift = BaselineShift.Superscript, fontSize = 0.72.em)) {
                                            append("3")
                                        }
                                        append(if (isWireframe) " Wire" else " Shaded")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Coupled Equation & Slice Dock
            Surface(
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                color = extras.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 310.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Shared Surface & Slice Equation Input
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extras.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primary),
                            )
                            Text("z =", style = MonoSmallStyle, color = colorScheme.onSurfaceVariant)
                            BasicTextField(
                                value = expression,
                                onValueChange = onExpressionChange,
                                singleLine = true,
                                textStyle = MonoMediumStyle.copy(color = colorScheme.onSurface),
                                cursorBrush = SolidColor(colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 8.dp)
                                    .testTag("unified_expr_input"),
                            )
                            IconButton(
                                onClick = { showKeyboard = !showKeyboard },
                                modifier = Modifier.testTag("unified_toggle_kb_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Keyboard,
                                    contentDescription = "Toggle equation keyboard",
                                    tint = if (showKeyboard) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    if (parseError != null) {
                        Text(
                            text = parseError,
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    // Live Formatted Math Preview Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(extras.surfaceContainer.copy(alpha = 0.7f))
                            .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Coupled",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.width(8.dp))
                        val previewSrc = if (expression.trim().contains("=")) expression else "z = $expression"
                        Text(
                            text = formatMathAnnotatedString(previewSrc),
                            style = MonoSmallStyle,
                            color = colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    // Toggleable 17-Key Equation Keyboard
                    if (showKeyboard) {
                        UnifiedInlineKeyboard(
                            onInsert = { tok -> onExpressionChange(expression + tok) },
                            onBackspace = { if (expression.isNotEmpty()) onExpressionChange(expression.dropLast(1)) },
                            onDone = { showKeyboard = false },
                        )
                    }

                    // Coupled Controls & Output Format Card
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = extras.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Output Format",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurfaceVariant,
                                )
                                NumberFormatToggle(
                                    mode = numberFormatMode,
                                    onModeChange = onNumberFormatChange,
                                    testTagPrefix = "unified_format",
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        append("y")
                                        withStyle(SpanStyle(baselineShift = BaselineShift.Subscript, fontSize = 0.72.em)) {
                                            append("0")
                                        }
                                        append(" =")
                                    },
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.width(38.dp),
                                )
                                Slider(
                                    value = sliceY.toFloat().coerceIn(-3f, 3f),
                                    onValueChange = { onSliceYChange(it.toDouble()) },
                                    valueRange = -3f..3f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = colorScheme.tertiary,
                                        activeTrackColor = colorScheme.tertiary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("unified_slice_y_slider"),
                                )
                                Text(
                                    text = ExpressionEngine.formatValue(sliceY, numberFormatMode, decimals = 2),
                                    style = MonoSmallStyle,
                                    color = colorScheme.tertiary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(52.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "a =",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.width(38.dp),
                                )
                                Slider(
                                    value = paramA.toFloat().coerceIn(-2.5f, 2.5f),
                                    onValueChange = { onParamAChange(it.toDouble()) },
                                    valueRange = -2.5f..2.5f,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("unified_param_a_slider"),
                                )
                                Text(
                                    text = ExpressionEngine.formatValue(paramA, numberFormatMode, decimals = 2),
                                    style = MonoSmallStyle,
                                    color = colorScheme.primary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.width(52.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UnifiedInlineKeyboard(
    onInsert: (String) -> Unit,
    onBackspace: () -> Unit,
    onDone: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = extras.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("x" to "x", "y" to "y", "□²" to "^2", "xⁿ" to "^(", "√" to "sqrt(", "eˣ" to "exp(").forEach { (disp, tok) ->
                    InlineKbButton(
                        label = disp,
                        accent = disp == "x" || disp == "y",
                        modifier = Modifier.weight(1f),
                        onClick = { onInsert(tok) },
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("sin" to "sin(", "cos" to "cos(", "(" to "(", ")" to ")", "π" to "pi").forEach { (disp, tok) ->
                    InlineKbButton(
                        label = disp,
                        lowSurface = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onInsert(tok) },
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = extras.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onBackspace)
                        .testTag("unified_kb_backspace"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("+" to "+", "−" to "-", "×" to "*", "÷" to "/").forEach { (disp, tok) ->
                    InlineKbButton(
                        label = disp,
                        modifier = Modifier.weight(1f),
                        onClick = { onInsert(tok) },
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onDone)
                        .testTag("unified_kb_plot"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text("Plot", style = MaterialTheme.typography.labelSmall, color = colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineKbButton(
    label: String,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    lowSurface: Boolean = false,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (lowSurface) extras.surfaceContainerLow else extras.surfaceContainer,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (lowSurface) Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                else Modifier
            )
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = label,
                style = MonoSmallStyle,
                color = if (accent) colorScheme.primary else colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}
