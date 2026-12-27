package com.example.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.ExpressionEngine
import com.example.math.NumberFormatMode
import com.example.math.PhysicsMode
import com.example.math.UnitSystem
import com.example.ui.components.NumberFormatToggle
import com.example.ui.components.PhysicsFormulaGrapherCard
import com.example.ui.components.PlotZoomState
import com.example.ui.components.plotPinchZoomPan
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun PhysicsLabScreen(
    numberFormatMode: NumberFormatMode,
    onNumberFormatChange: (NumberFormatMode) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    var mode by rememberSaveable { mutableStateOf(PhysicsMode.PROJECTILE) }
    var unitSystem by rememberSaveable { mutableStateOf(UnitSystem.SI) }

    // Projectile parameters (internal SI)
    var velocityMps by rememberSaveable { mutableFloatStateOf(20f) }
    var angleDeg by rememberSaveable { mutableFloatStateOf(45f) }
    var heightM by rememberSaveable { mutableFloatStateOf(0f) }
    var gravityMps2 by rememberSaveable { mutableDoubleStateOf(9.81) }

    // Harmonic oscillator parameters
    var amplitude by rememberSaveable { mutableFloatStateOf(1.6f) }
    var omega by rememberSaveable { mutableFloatStateOf(3.2f) }
    var damping by rememberSaveable { mutableFloatStateOf(0.22f) }

    // Live simulation playback
    var simTimeSec by rememberSaveable { mutableDoubleStateOf(0.0) }
    var isRunning by rememberSaveable { mutableStateOf(false) }

    val distFactor = if (unitSystem == UnitSystem.SI) 1.0 else 3.28084
    val distUnit = if (unitSystem == UnitSystem.SI) "m" else "ft"
    val velUnit = if (unitSystem == UnitSystem.SI) "m/s" else "ft/s"

    val thetaRad = angleDeg * PI / 180.0
    val vx = velocityMps * cos(thetaRad)
    val vy = velocityMps * sin(thetaRad)
    val timeOfFlight = (vy + sqrt(max(0.0, vy * vy + 2.0 * gravityMps2 * heightM))) / gravityMps2
    val maxHeightM = heightM + (vy * vy) / (2.0 * gravityMps2)
    val rangeM = vx * timeOfFlight
    val totalDuration = if (mode == PhysicsMode.PROJECTILE) timeOfFlight else 10.0

    LaunchedEffect(isRunning, mode, totalDuration) {
        if (!isRunning) return@LaunchedEffect
        var lastNanos = 0L
        while (isActive && isRunning) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000.0).coerceAtMost(0.05)
                    val nextT = simTimeSec + dt
                    if (nextT >= totalDuration) {
                        simTimeSec = totalDuration
                        isRunning = false
                    } else {
                        simTimeSec = nextT
                    }
                }
                lastNanos = frameNanos
            }
        }
    }

    fun resetSim() {
        isRunning = false
        simTimeSec = 0.0
    }

    val isCompleted = simTimeSec >= totalDuration - 1e-3 && totalDuration > 0.0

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
                                modifier = Modifier.testTag("physics_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = stringResource(R.string.module_physics_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // SI | FT/S segmented pill
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(extras.surfaceContainer)
                                    .padding(3.dp),
                            ) {
                                UnitSystem.entries.forEach { sys ->
                                    val selected = unitSystem == sys
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (selected) extras.surfaceContainerLowest
                                                else colorScheme.surface.copy(alpha = 0f),
                                            )
                                            .clickable(role = Role.Button) { unitSystem = sys }
                                            .testTag("physics_unit_${sys.name.lowercase()}")
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = if (sys == UnitSystem.SI) "SI" else "FT/S",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = { resetSim() },
                                modifier = Modifier.testTag("physics_reset_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Reset simulation",
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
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
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Segmented mode selector (Projectile vs Oscillator)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(extras.surfaceContainer)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    PhysicsMode.entries.forEach { item ->
                        val active = mode == item
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) extras.surfaceContainerLowest else colorScheme.surface.copy(alpha = 0f),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    mode = item
                                    resetSim()
                                }
                                .testTag("physics_mode_${item.name.lowercase()}"),
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (active) colorScheme.primary else colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                // Trajectory / Oscillation Canvas Card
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
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primary),
                                )
                                Text(
                                    text = if (mode == PhysicsMode.PROJECTILE) "Projectile Motion" else "Damped Harmonic Oscillator",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colorScheme.onSurface,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainer,
                            ) {
                                val timeStr = ExpressionEngine.formatValue(
                                    value = simTimeSec,
                                    formatMode = numberFormatMode,
                                    decimals = 2,
                                    fixedDecimals = true,
                                    maxDenominator = 16,
                                    maxError = 0.03,
                                )
                                Text(
                                    text = "t = $timeStr s",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                        .testTag("physics_sim_time"),
                                )
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)

                        var simPlotZoom by remember(mode) { mutableStateOf(PlotZoomState()) }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(216.dp)
                                .clipToBounds()
                                .background(extras.surfaceContainerLow)
                                .plotPinchZoomPan(
                                    state = simPlotZoom,
                                    onStateChange = { simPlotZoom = it },
                                ),
                        ) {
                            if (mode == PhysicsMode.PROJECTILE) {
                                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val z = simPlotZoom.zoom
                                    val pxOff = simPlotZoom.panX
                                    val pyOff = simPlotZoom.panY
                                    // Subtle grid
                                    for (i in 1..5) {
                                        val gx = pxOff + w * (i / 5f) * z
                                        drawLine(extras.gridLine, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                                    }
                                    for (j in 1..3) {
                                        val gy = pyOff + h * (j / 4f) * z
                                        drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                                    }
                                    // Ground
                                    val groundY = pyOff + h * z
                                    drawLine(extras.axisLine, Offset(0f, groundY), Offset(w, groundY), 1.5.dp.toPx())

                                    val maxWorldX = max(rangeM * 1.08, 40.0)
                                    val maxWorldY = max(maxHeightM * 1.2, 15.0)
                                    val scale = minOf(w / maxWorldX, h / maxWorldY)

                                    fun toPx(wx: Double, wy: Double): Offset = Offset(
                                        x = pxOff + (wx * scale).toFloat() * z,
                                        y = pyOff + (h - wy * scale).toFloat() * z,
                                    )

                                    // Full predicted dashed trajectory
                                    val predicted = Path()
                                    val steps = 64
                                    for (i in 0..steps) {
                                        val t = (timeOfFlight * i) / steps
                                        val wx = vx * t
                                        val wy = max(0.0, heightM + vy * t - 0.5 * gravityMps2 * t * t)
                                        val pt = toPx(wx, wy)
                                        if (i == 0) predicted.moveTo(pt.x, pt.y) else predicted.lineTo(pt.x, pt.y)
                                    }
                                    drawPath(
                                        path = predicted,
                                        color = colorScheme.secondaryContainer,
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                                        ),
                                    )

                                    // Active travelled solid path
                                    val activeT = simTimeSec.coerceIn(0.0, timeOfFlight)
                                    if (activeT > 0.0) {
                                        val travelled = Path()
                                        for (i in 0..48) {
                                            val t = (activeT * i) / 48
                                            val wx = vx * t
                                            val wy = max(0.0, heightM + vy * t - 0.5 * gravityMps2 * t * t)
                                            val pt = toPx(wx, wy)
                                            if (i == 0) travelled.moveTo(pt.x, pt.y) else travelled.lineTo(pt.x, pt.y)
                                        }
                                        drawPath(
                                            path = travelled,
                                            color = colorScheme.primary,
                                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                        )
                                    }

                                    // Projectile sphere & velocity vector
                                    val curX = vx * activeT
                                    val curY = max(0.0, heightM + vy * activeT - 0.5 * gravityMps2 * activeT * activeT)
                                    val curPt = toPx(curX, curY)
                                    val curVy = vy - gravityMps2 * activeT
                                    val mag = hypot(vx, curVy).coerceAtLeast(1.0)
                                    val vecPx = 24.dp.toPx()
                                    val tipPt = Offset(
                                        x = curPt.x + ((vx / mag) * vecPx).toFloat(),
                                        y = curPt.y - ((curVy / mag) * vecPx).toFloat(),
                                    )
                                    drawLine(colorScheme.tertiary, curPt, tipPt, strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)
                                    drawCircle(extras.surfaceContainerLowest, 7.dp.toPx(), curPt)
                                    drawCircle(colorScheme.primary, 5.dp.toPx(), curPt)
                                }
                            } else {
                                Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val z = simPlotZoom.zoom
                                    val pxOff = simPlotZoom.panX
                                    val pyOff = simPlotZoom.panY
                                    val midY = h / 2f
                                    fun toOscPx(baseX: Float, baseY: Float): Offset = Offset(
                                        x = pxOff + baseX * z,
                                        y = pyOff + baseY * z,
                                    )
                                    val axisY = pyOff + midY * z
                                    drawLine(extras.axisLine, Offset(0f, axisY), Offset(w, axisY), 1.3.dp.toPx())
                                    val tMax = 10.0
                                    val yMaxPlot = max(1.0, amplitude * 1.25)

                                    val wave = Path()
                                    val envPos = Path()
                                    val envNeg = Path()
                                    val steps = 160
                                    for (i in 0..steps) {
                                        val t = tMax * (i.toDouble() / steps)
                                        val env = amplitude * exp(-damping * t)
                                        val xVal = env * cos(omega * t)
                                        val pWave = toOscPx(((t / tMax) * w).toFloat(), (midY - (xVal / yMaxPlot) * (h * 0.45)).toFloat())
                                        val pEnvP = toOscPx(((t / tMax) * w).toFloat(), (midY - (env / yMaxPlot) * (h * 0.45)).toFloat())
                                        val pEnvN = toOscPx(((t / tMax) * w).toFloat(), (midY + (env / yMaxPlot) * (h * 0.45)).toFloat())
                                        if (i == 0) {
                                            wave.moveTo(pWave.x, pWave.y)
                                            envPos.moveTo(pEnvP.x, pEnvP.y)
                                            envNeg.moveTo(pEnvN.x, pEnvN.y)
                                        } else {
                                            wave.lineTo(pWave.x, pWave.y)
                                            envPos.lineTo(pEnvP.x, pEnvP.y)
                                            envNeg.lineTo(pEnvN.x, pEnvN.y)
                                        }
                                    }
                                    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                    drawPath(envPos, colorScheme.tertiary.copy(alpha = 0.65f), style = Stroke(1.5.dp.toPx(), pathEffect = dash))
                                    drawPath(envNeg, colorScheme.tertiary.copy(alpha = 0.65f), style = Stroke(1.5.dp.toPx(), pathEffect = dash))
                                    drawPath(wave, colorScheme.primary, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

                                    val curT = simTimeSec.coerceIn(0.0, tMax)
                                    val curVal = amplitude * exp(-damping * curT) * cos(omega * curT)
                                    val dotPt = toOscPx(
                                        ((curT / tMax) * w).toFloat(),
                                        (midY - (curVal / yMaxPlot) * (h * 0.45)).toFloat(),
                                    )
                                    drawCircle(extras.surfaceContainerLowest, 7.dp.toPx(), dotPt)
                                    drawCircle(colorScheme.tertiary, 4.8.dp.toPx(), dotPt)
                                }
                            }

                            if (simPlotZoom.isZoomed) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(10.dp)
                                        .minimumInteractiveComponentSize()
                                        .border(1.dp, colorScheme.primary.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button) { simPlotZoom = PlotZoomState() }
                                        .testTag("physics_sim_zoom_reset"),
                                ) {
                                    Text(
                                        text = "Reset ${(simPlotZoom.zoom * 10).toInt() / 10f}×",
                                        style = MonoSmallStyle,
                                        color = colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            // Launch / Pause / Replay button top-right
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.primary,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) {
                                        if (isCompleted) {
                                            simTimeSec = 0.0
                                            isRunning = true
                                        } else {
                                            isRunning = !isRunning
                                        }
                                    }
                                    .testTag("physics_play_pause_button"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isRunning -> Icons.Rounded.Pause
                                            isCompleted -> Icons.Rounded.Replay
                                            else -> Icons.Rounded.PlayArrow
                                        },
                                        contentDescription = "Play or pause simulation",
                                        tint = colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = when {
                                            isRunning -> "Pause"
                                            isCompleted -> "Replay"
                                            simTimeSec > 0.0 -> "Resume"
                                            else -> "Launch"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colorScheme.onPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Live Telemetry Readout Grid (Header + 3-col tiles matching Stitch)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Telemetry",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        NumberFormatToggle(
                            mode = numberFormatMode,
                            onModeChange = onNumberFormatChange,
                            testTagPrefix = "physics_format",
                        )
                    }

                    if (mode == PhysicsMode.PROJECTILE) {
                        val rangeStr = ExpressionEngine.formatValue(
                            value = rangeM * distFactor,
                            formatMode = numberFormatMode,
                            decimals = 1,
                            fixedDecimals = true,
                            maxDenominator = 16,
                            maxError = 0.03,
                        )
                        val peakStr = ExpressionEngine.formatValue(
                            value = maxHeightM * distFactor,
                            formatMode = numberFormatMode,
                            decimals = 1,
                            fixedDecimals = true,
                            maxDenominator = 16,
                            maxError = 0.03,
                        )
                        val flightStr = ExpressionEngine.formatValue(
                            value = timeOfFlight,
                            formatMode = numberFormatMode,
                            decimals = 2,
                            fixedDecimals = true,
                            maxDenominator = 16,
                            maxError = 0.03,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricTile(
                                label = "Range (R)",
                                value = "$rangeStr $distUnit",
                                valueColor = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "Peak (H)",
                                value = "$peakStr $distUnit",
                                valueColor = colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = "Flight (T)",
                                value = "$flightStr s",
                                valueColor = colorScheme.tertiary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    } else {
                        val period = (2.0 * PI) / omega
                        val freq = omega / (2.0 * PI)
                        val qFactor = if (damping > 0.01f) omega / (2.0 * damping) else Double.POSITIVE_INFINITY
                        val periodStr = ExpressionEngine.formatValue(period, numberFormatMode, decimals = 2, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)
                        val freqStr = ExpressionEngine.formatValue(freq, numberFormatMode, decimals = 2, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)
                        val qStr = if (qFactor.isFinite()) {
                            ExpressionEngine.formatValue(qFactor, numberFormatMode, decimals = 1, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)
                        } else {
                            "∞"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricTile("Period (T)", "$periodStr s", colorScheme.onSurface, Modifier.weight(1f))
                            MetricTile("Freq (f)", "$freqStr Hz", colorScheme.primary, Modifier.weight(1f))
                            MetricTile("Q Factor", qStr, colorScheme.tertiary, Modifier.weight(1f))
                        }
                    }
                }

                // Unit-Aware Initial Conditions & Gravity Presets Card
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (mode == PhysicsMode.PROJECTILE) "Initial Conditions" else "Oscillator Parameters",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (mode == PhysicsMode.PROJECTILE) "Air drag: Off" else "Underdamped",
                            style = MonoSmallStyle,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extras.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    ) {
                        Column {
                            if (mode == PhysicsMode.PROJECTILE) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    ParameterSlider(
                                        label = "Launch Speed (v₀)",
                                        valueText = "${ExpressionEngine.formatValue(velocityMps * distFactor, numberFormatMode, decimals = 1, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)} $velUnit",
                                        value = velocityMps,
                                        range = 5f..40f,
                                        onValueChange = {
                                            velocityMps = it
                                            resetSim()
                                        },
                                    )
                                }
                                HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    ParameterSlider(
                                        label = "Launch Angle (θ)",
                                        valueText = "${ExpressionEngine.formatValue(angleDeg.toDouble(), numberFormatMode, decimals = 1, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)}°",
                                        value = angleDeg,
                                        range = 10f..85f,
                                        onValueChange = {
                                            angleDeg = it
                                            resetSim()
                                        },
                                    )
                                }
                                HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                // Gravity Presets (Earth / Moon / Mars)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column {
                                        Text(
                                            text = "Gravity (g)",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${ExpressionEngine.formatValue(gravityMps2 * distFactor, numberFormatMode, decimals = 2, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)} $distUnit/s²",
                                            style = MonoSmallStyle,
                                            color = colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        listOf(
                                            "Earth" to 9.81,
                                            "Moon" to 1.62,
                                            "Mars" to 3.72,
                                        ).forEach { (name, gVal) ->
                                            val active = kotlin.math.abs(gravityMps2 - gVal) < 0.05
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (active) colorScheme.primary else extras.surfaceContainer,
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable(role = Role.Button) {
                                                        gravityMps2 = gVal
                                                        resetSim()
                                                    }
                                                    .testTag("gravity_preset_${name.lowercase()}"),
                                            ) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (active) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    ParameterSlider(
                                        label = "Amplitude (A)",
                                        valueText = "${ExpressionEngine.formatValue(amplitude * distFactor, numberFormatMode, decimals = 2, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)} $distUnit",
                                        value = amplitude,
                                        range = 0.5f..3.0f,
                                        onValueChange = {
                                            amplitude = it
                                            resetSim()
                                        },
                                    )
                                    ParameterSlider(
                                        label = "Angular Freq (ω)",
                                        valueText = "${ExpressionEngine.formatValue(omega.toDouble(), numberFormatMode, decimals = 2, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)} rad/s",
                                        value = omega,
                                        range = 1.0f..8.0f,
                                        onValueChange = {
                                            omega = it
                                            resetSim()
                                        },
                                    )
                                    ParameterSlider(
                                        label = "Damping (γ)",
                                        valueText = "${ExpressionEngine.formatValue(damping.toDouble(), numberFormatMode, decimals = 2, fixedDecimals = true, maxDenominator = 16, maxError = 0.03)} s⁻¹",
                                        value = damping,
                                        range = 0f..0.8f,
                                        onValueChange = {
                                            damping = it
                                            resetSim()
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Physics Formula Plotter & Dynamic 2D/3D Graph
                PhysicsFormulaGrapherCard(
                    velocityMps = velocityMps,
                    angleDeg = angleDeg,
                    gravityMps2 = gravityMps2,
                )

                // Governing Equations Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extras.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (mode == PhysicsMode.PROJECTILE) "Kinematics Model" else "Differential Equation",
                            style = MaterialTheme.typography.labelMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (mode == PhysicsMode.PROJECTILE) {
                                "y(t) = v₀·sin(θ)·t − ½·g·t²"
                            } else {
                                "x(t) = A·e^(−γt)·cos(ωt)"
                            },
                            style = MonoSmallStyle,
                            color = colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extras.surfaceContainerLowest,
        modifier = modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(text = value, style = MonoMediumStyle, color = valueColor)
        }
    }
}

@Composable
private fun ParameterSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurface)
            Text(text = valueText, style = MonoSmallStyle, color = colorScheme.primary)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
        )
    }
}
