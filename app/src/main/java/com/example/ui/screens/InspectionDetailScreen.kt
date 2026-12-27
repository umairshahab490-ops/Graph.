package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.ExpressionEngine
import com.example.math.GraphAnalysisEngine
import com.example.math.GraphViewport
import com.example.math.NumberFormatMode
import com.example.math.ParseResult
import com.example.math.PlotCurve
import com.example.ui.components.NumberFormatToggle
import com.example.ui.components.formatMathAnnotatedString
import com.example.ui.components.pinchZoomPan
import com.example.ui.components.transformedAround
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.abs

@Composable
fun InspectionDetailScreen(
    curves: List<PlotCurve>,
    selectedCurveId: String,
    viewport: GraphViewport,
    angleMode: AngleMode,
    numberFormatMode: NumberFormatMode,
    traceX: Double,
    paramA: Double,
    paramB: Double,
    onBack: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onNumberFormatChange: (NumberFormatMode) -> Unit,
    onTraceXChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    val primaryCurve = curves.firstOrNull { it.id == selectedCurveId && it.expression.isNotBlank() }
        ?: curves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
        ?: PlotCurve("inspect_fallback", "f(x)", "sin(x)", 0, true)

    val secondaryCurve = curves.firstOrNull {
        it.id != primaryCurve.id && it.isVisible && it.expression.isNotBlank()
    }

    val inspection = remember(
        primaryCurve,
        secondaryCurve,
        traceX,
        viewport,
        angleMode,
        paramA,
        paramB,
    ) {
        GraphAnalysisEngine.inspectPoint(
            primaryCurve = primaryCurve,
            secondaryCurve = secondaryCurve,
            x = traceX,
            viewport = viewport,
            angleMode = angleMode,
            paramA = paramA,
            paramB = paramB,
        )
    }

    val compiledPrimary = remember(primaryCurve.expression) {
        (ExpressionEngine.parse(primaryCurve.expression) as? ParseResult.Success)?.expression
    }
    val compiledSecondary = remember(secondaryCurve?.expression) {
        secondaryCurve?.let {
            (ExpressionEngine.parse(it.expression) as? ParseResult.Success)?.expression
        }
    }

    val scrubberMin = viewport.xMin.toFloat()
    val scrubberMax = viewport.xMax.toFloat().coerceAtLeast(scrubberMin + 0.1f)
    val clampedTraceX = traceX.coerceIn(scrubberMin.toDouble(), scrubberMax.toDouble())

    val primaryColor = extras.plotPalette[primaryCurve.colorIndex.mod(extras.plotPalette.size)]
    val secondaryColor = secondaryCurve?.let { extras.plotPalette[it.colorIndex.mod(extras.plotPalette.size)] }
        ?: colorScheme.tertiary

    val fxVal = inspection?.fx ?: Double.NaN
    val dyVal = inspection?.derivative ?: Double.NaN
    val d2yVal = inspection?.secondDerivative ?: Double.NaN

    val yNote = when {
        !fxVal.isFinite() -> "Undefined at x"
        dyVal.isFinite() && abs(dyVal) < 0.05 -> {
            if (d2yVal.isFinite() && d2yVal < 0) "Near local max" else "Near local min"
        }
        dyVal.isFinite() && dyVal > 0 -> "Increasing"
        dyVal.isFinite() && dyVal < 0 -> "Decreasing"
        else -> "Evaluated"
    }

    val dyNote = when {
        !dyVal.isFinite() -> "Undefined slope"
        abs(dyVal) < 0.05 -> "Horizontal tangent"
        dyVal > 0 -> "Positive slope"
        else -> "Negative slope"
    }

    val d2yNote = when {
        !d2yVal.isFinite() -> "Undefined curvature"
        d2yVal < -0.02 -> "Concave down"
        d2yVal > 0.02 -> "Concave up"
        else -> "Inflection zone"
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
                .widthIn(max = 640.dp),
        ) {
            // Compact Navigation Header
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
                                modifier = Modifier.testTag("inspection_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = stringResource(R.string.inspection_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }

                        // Segmented RAD | DEG pill
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(extras.surfaceContainer)
                                .padding(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AngleMode.entries.forEach { mode ->
                                val selected = angleMode == mode
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(
                                            if (selected) extras.surfaceContainerLowest
                                            else colorScheme.surface.copy(alpha = 0f),
                                        )
                                        .clickable(role = Role.Button) {
                                            if (!selected) onToggleAngleMode()
                                        }
                                        .testTag("inspection_angle_${mode.name.lowercase()}")
                                        .padding(horizontal = 12.dp, vertical = 5.dp),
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
                    }
                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Local Neighborhood Zoom & Tangent Card
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Local Neighborhood",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor),
                            )
                            Text(
                                text = formatMathAnnotatedString("${primaryCurve.label} = ${primaryCurve.expression}"),
                                style = MonoSmallStyle,
                                color = colorScheme.onSurface,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extras.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            val baseSpanX = if (angleMode == AngleMode.DEG) 120.0 else 4.2
                            val baseSpanY = 2.6
                            val baseCenterY = if (fxVal.isFinite()) fxVal else 0.0
                            val defaultInspectionViewport = remember(clampedTraceX, baseCenterY, baseSpanX, baseSpanY) {
                                GraphViewport(
                                    centerX = clampedTraceX,
                                    centerY = baseCenterY,
                                    xSpan = baseSpanX,
                                    ySpan = baseSpanY,
                                )
                            }
                            var customInspectionViewport by remember(angleMode) { mutableStateOf<GraphViewport?>(null) }
                            val activeViewport = customInspectionViewport ?: defaultInspectionViewport
                            val isInspectionZoomed = customInspectionViewport != null
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(176.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extras.surfaceContainerLow)
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pinchZoomPan(
                                            viewport = activeViewport,
                                            onViewportChange = { customInspectionViewport = it },
                                            allowSingleFingerPan = { isInspectionZoomed },
                                            onDoubleTap = { tapOffset, w, h ->
                                                customInspectionViewport = if (isInspectionZoomed && activeViewport.xSpan < baseSpanX * 0.7) {
                                                    null
                                                } else {
                                                    activeViewport.transformedAround(tapOffset, tapOffset, 2.0f, w, h)
                                                }
                                            },
                                        )
                                        .testTag("inspection_zoom_canvas"),
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    if (w <= 0f || h <= 0f) return@Canvas

                                    // Subtle grid (6 cols x 4 rows)
                                    val gridStroke = 1.dp.toPx()
                                    for (i in 1 until 6) {
                                        val gx = (w / 6f) * i
                                        drawLine(extras.gridLine, Offset(gx, 0f), Offset(gx, h), gridStroke)
                                    }
                                    for (j in 1 until 4) {
                                        val gy = (h / 4f) * j
                                        drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), gridStroke)
                                    }

                                    val xMin = activeViewport.xMin
                                    val xMax = activeViewport.xMax
                                    val yMin = activeViewport.yMin
                                    val yMax = activeViewport.yMax

                                    fun sx(xv: Double) = (((xv - xMin) / (xMax - xMin)) * w).toFloat()
                                    fun sy(yv: Double) = (h - ((yv - yMin) / (yMax - yMin)) * h).toFloat()

                                    // Local x-axis if in view
                                    val zeroY = sy(0.0)
                                    if (zeroY in 0f..h) {
                                        drawLine(extras.axisLine, Offset(0f, zeroY), Offset(w, zeroY), 1.2.dp.toPx())
                                    }

                                    // Secondary curve in local window if present
                                    if (compiledSecondary != null) {
                                        val gPath = Path()
                                        var gPen = false
                                        var px = 0f
                                        while (px <= w) {
                                            val xv = xMin + (px / w) * (xMax - xMin)
                                            val yv = compiledSecondary.evaluate(xv, angleMode, 0.0, paramA, paramB)
                                            if (yv.isFinite()) {
                                                val py = sy(yv).coerceIn(-h, h * 2f)
                                                if (!gPen) {
                                                    gPath.moveTo(px, py)
                                                    gPen = true
                                                } else {
                                                    gPath.lineTo(px, py)
                                                }
                                            } else {
                                                gPen = false
                                            }
                                            px += 2f
                                        }
                                        drawPath(
                                            path = gPath,
                                            color = secondaryColor.copy(alpha = 0.65f),
                                            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                        )
                                    }

                                    // Primary curve
                                    if (compiledPrimary != null) {
                                        val path = Path()
                                        var penDown = false
                                        var prevPy = 0f
                                        var px = 0f
                                        while (px <= w) {
                                            val xv = xMin + (px / w) * (xMax - xMin)
                                            val yv = compiledPrimary.evaluate(xv, angleMode, 0.0, paramA, paramB)
                                            if (yv.isFinite()) {
                                                val py = sy(yv)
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
                                            px += 1.5f
                                        }
                                        drawPath(
                                            path = path,
                                            color = primaryColor,
                                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                        )
                                    }

                                    // Dashed tangent line at traceX
                                    if (fxVal.isFinite() && dyVal.isFinite()) {
                                        val tY1 = fxVal + dyVal * (xMin - clampedTraceX)
                                        val tY2 = fxVal + dyVal * (xMax - clampedTraceX)
                                        drawLine(
                                            color = colorScheme.tertiary,
                                            start = Offset(sx(xMin), sy(tY1)),
                                            end = Offset(sx(xMax), sy(tY2)),
                                            strokeWidth = 1.75.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                        )
                                    }

                                    // Highlight point
                                    if (fxVal.isFinite()) {
                                        val pt = Offset(sx(clampedTraceX), sy(fxVal))
                                        drawCircle(extras.surfaceContainerLowest, 7.dp.toPx(), pt)
                                        drawCircle(colorScheme.tertiary, 4.5.dp.toPx(), pt)
                                    }
                                }

                                // Top-left legend pill
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = extras.surfaceContainerLowest.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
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
                                        Text(
                                            text = "Tangent & Point",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurface,
                                        )
                                    }
                                }

                                if (isInspectionZoomed) {
                                    val zoomRatio = ((baseSpanX / activeViewport.xSpan) * 10).toInt() / 10f
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp)
                                            .minimumInteractiveComponentSize()
                                            .border(1.dp, colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(role = Role.Button) { customInspectionViewport = null }
                                            .testTag("inspection_zoom_reset"),
                                    ) {
                                        Text(
                                            text = "Reset ${zoomRatio}×",
                                            style = MonoSmallStyle,
                                            color = colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                            }

                            // Interactive Point Scrubber
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Scrub x-coordinate",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "x = ${ExpressionEngine.formatValue(clampedTraceX, numberFormatMode, decimals = 4, fixedDecimals = true, allowPi = true, angleMode = angleMode)}",
                                        style = MonoSmallStyle,
                                        color = colorScheme.primary,
                                        modifier = Modifier.testTag("inspection_scrubber_value"),
                                    )
                                }
                                Slider(
                                    value = clampedTraceX.toFloat(),
                                    onValueChange = { onTraceXChange(it.toDouble()) },
                                    valueRange = scrubberMin..scrubberMax,
                                    modifier = Modifier.testTag("inspection_x_scrubber"),
                                )
                            }
                        }
                    }
                }

                // Point Analysis 2x2 Readout Grid
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Point Analysis",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        NumberFormatToggle(
                            mode = numberFormatMode,
                            onModeChange = onNumberFormatChange,
                            testTagPrefix = "inspection_format",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InspectionMetricCard(
                            label = "Coordinate x",
                            value = ExpressionEngine.formatValue(
                                value = clampedTraceX,
                                formatMode = numberFormatMode,
                                decimals = 4,
                                fixedDecimals = true,
                                allowPi = true,
                                angleMode = angleMode,
                            ),
                            note = if (angleMode == AngleMode.RAD) "Radians" else "Degrees",
                            noteColor = colorScheme.primary,
                            modifier = Modifier.weight(1f),
                        )
                        InspectionMetricCard(
                            label = "Value ${primaryCurve.label}",
                            value = ExpressionEngine.formatValue(
                                value = fxVal,
                                formatMode = numberFormatMode,
                                decimals = 4,
                                fixedDecimals = true,
                            ),
                            note = yNote,
                            noteColor = colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        InspectionMetricCard(
                            label = "Derivative f'(x)",
                            value = ExpressionEngine.formatValue(
                                value = dyVal,
                                formatMode = numberFormatMode,
                                decimals = 4,
                                fixedDecimals = true,
                            ),
                            note = dyNote,
                            noteColor = colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        InspectionMetricCard(
                            label = "Curvature f''(x)",
                            value = ExpressionEngine.formatValue(
                                value = d2yVal,
                                formatMode = numberFormatMode,
                                decimals = 4,
                                fixedDecimals = true,
                            ),
                            note = d2yNote,
                            noteColor = colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Notable Curve Features (Grouped Inset List)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Notable Curve Features",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extras.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp)),
                    ) {
                        Column {
                            val nearestRoot = inspection?.nearestRoot
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (nearestRoot != null) Modifier.clickable(role = Role.Button) { onTraceXChange(nearestRoot) }
                                        else Modifier
                                    )
                                    .testTag("inspection_nearest_root_row")
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Nearest Root",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "x-axis intercept (y = 0)",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = extras.surfaceContainer,
                                ) {
                                    Text(
                                        text = if (nearestRoot != null) {
                                            "x = ${ExpressionEngine.formatValue(nearestRoot, numberFormatMode, decimals = 4, fixedDecimals = true, allowPi = true, angleMode = angleMode)}"
                                        } else {
                                            "None in view"
                                        },
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }

                            if (secondaryCurve != null) {
                                HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                val interX = inspection?.intersectionX
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(
                                            if (interX != null) Modifier.clickable(role = Role.Button) { onTraceXChange(interX) }
                                            else Modifier
                                        )
                                        .testTag("inspection_intersection_row")
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "Intersection ${secondaryCurve.label}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colorScheme.onSurface,
                                        )
                                        Text(
                                            text = formatMathAnnotatedString("${primaryCurve.expression} = ${secondaryCurve.expression}"),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = extras.surfaceContainer,
                                    ) {
                                        Text(
                                            text = if (interX != null) {
                                                "x = ${ExpressionEngine.formatValue(interX, numberFormatMode, decimals = 4, fixedDecimals = true, allowPi = true, angleMode = angleMode)}"
                                            } else {
                                                "No crossing"
                                            },
                                            style = MonoSmallStyle,
                                            color = colorScheme.tertiary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sampled Neighborhood Table
                if (inspection != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Sampled Values",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = extras.surfaceContainerLowest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp)),
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(extras.surfaceContainerLow)
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = "x",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = primaryCurve.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (secondaryCurve != null) {
                                        Text(
                                            text = secondaryCurve.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                inspection.samples.forEach { sample ->
                                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(
                                                if (sample.isCenter) colorScheme.primaryContainer.copy(alpha = 0.1f)
                                                else extras.surfaceContainerLowest,
                                            )
                                            .clickable(role = Role.Button) { onTraceXChange(sample.x) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp),
                                    ) {
                                        val rowColor = if (sample.isCenter) colorScheme.primary else colorScheme.onSurface
                                        val weight = if (sample.isCenter) FontWeight.SemiBold else FontWeight.Medium
                                        Text(
                                            text = ExpressionEngine.formatValue(
                                                value = sample.x,
                                                formatMode = numberFormatMode,
                                                decimals = 3,
                                                fixedDecimals = true,
                                                allowPi = true,
                                                angleMode = angleMode,
                                            ),
                                            style = MonoSmallStyle.copy(fontWeight = weight),
                                            color = rowColor,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = ExpressionEngine.formatValue(
                                                value = sample.fx,
                                                formatMode = numberFormatMode,
                                                decimals = 4,
                                                fixedDecimals = true,
                                            ),
                                            style = MonoSmallStyle.copy(fontWeight = weight),
                                            color = rowColor,
                                            modifier = Modifier.weight(1f),
                                        )
                                        if (secondaryCurve != null) {
                                            Text(
                                                text = sample.gx?.let {
                                                    ExpressionEngine.formatValue(
                                                        value = it,
                                                        formatMode = numberFormatMode,
                                                        decimals = 4,
                                                        fixedDecimals = true,
                                                    )
                                                } ?: "—",
                                                style = MonoSmallStyle.copy(fontWeight = weight),
                                                color = rowColor,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Diagnostics Footer
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${inspection.branchCount} branch${if (inspection.branchCount == 1) "" else "es"} · ${inspection.sampleCount} samples",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${ExpressionEngine.formatNumber(inspection.computeTimeMs, 1)} ms",
                            style = MonoSmallStyle,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun InspectionMetricCard(
    label: String,
    value: String,
    note: String,
    noteColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extras.surfaceContainerLowest,
        modifier = modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MonoMediumStyle,
                color = colorScheme.onSurface,
            )
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = noteColor,
            )
        }
    }
}
