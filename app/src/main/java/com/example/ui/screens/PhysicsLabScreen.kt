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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.ExpressionEngine
import com.example.math.PhysicsMode
import com.example.math.UnitSystem
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun PhysicsLabScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    var mode by remember { mutableStateOf(PhysicsMode.PROJECTILE) }
    var unitSystem by remember { mutableStateOf(UnitSystem.SI) }

    // Projectile parameters (internal SI)
    var velocityMps by remember { mutableFloatStateOf(22f) }
    var angleDeg by remember { mutableFloatStateOf(45f) }
    var heightM by remember { mutableFloatStateOf(2f) }

    // Harmonic oscillator parameters
    var amplitude by remember { mutableFloatStateOf(1.6f) }
    var omega by remember { mutableFloatStateOf(3.2f) }
    var damping by remember { mutableFloatStateOf(0.22f) }

    val g = 9.80665
    val distFactor = if (unitSystem == UnitSystem.SI) 1.0 else 3.28084
    val distUnit = if (unitSystem == UnitSystem.SI) "m" else "ft"
    val velUnit = if (unitSystem == UnitSystem.SI) "m/s" else "ft/s"

    val thetaRad = angleDeg * PI / 180.0
    val vx = velocityMps * cos(thetaRad)
    val vy = velocityMps * sin(thetaRad)
    val timeOfFlight = (vy + sqrt(max(0.0, vy * vy + 2.0 * g * heightM))) / g
    val maxHeightM = heightM + (vy * vy) / (2.0 * g)
    val rangeM = vx * timeOfFlight
    val impactVy = vy - g * timeOfFlight
    val impactSpeedMps = sqrt(vx * vx + impactVy * impactVy)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                    Column {
                        Text(
                            text = stringResource(R.string.module_physics_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = "Unit-aware mechanics simulator",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = extras.surfaceContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            unitSystem = if (unitSystem == UnitSystem.SI) UnitSystem.IMPERIAL else UnitSystem.SI
                        }
                        .testTag("physics_unit_toggle"),
                ) {
                    Text(
                        text = if (unitSystem == UnitSystem.SI) "SI" else "IMP",
                        style = MonoSmallStyle,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Segmented mode selector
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
                            .clickable { mode = item }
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

            // Live simulation canvas
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extras.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(extras.surfaceContainerLow)
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                    ) {
                        if (mode == PhysicsMode.PROJECTILE) {
                            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                val w = size.width
                                val h = size.height
                                // Gridlines
                                for (i in 1..4) {
                                    val gy = h * (i / 4f)
                                    drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                                }
                                // Ground
                                drawLine(extras.axisLine, Offset(0f, h), Offset(w, h), 1.5.dp.toPx())
                                val xMaxPlot = max(10.0, rangeM * 1.1)
                                val yMaxPlot = max(5.0, maxHeightM * 1.18)

                                val path = Path()
                                val steps = 80
                                for (i in 0..steps) {
                                    val t = timeOfFlight * (i.toDouble() / steps)
                                    val xm = vx * t
                                    val ym = max(0.0, heightM + vy * t - 0.5 * g * t * t)
                                    val px = ((xm / xMaxPlot) * w).toFloat()
                                    val py = (h - (ym / yMaxPlot) * h).toFloat()
                                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                                }
                                drawPath(
                                    path = path,
                                    color = colorScheme.primary,
                                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                                // Apex dot
                                val apexT = max(0.0, vy / g)
                                val apexPx = (((vx * apexT) / xMaxPlot) * w).toFloat()
                                val apexPy = (h - (maxHeightM / yMaxPlot) * h).toFloat()
                                drawCircle(extras.surfaceContainerLowest, 6.dp.toPx(), Offset(apexPx, apexPy))
                                drawCircle(colorScheme.tertiary, 4.dp.toPx(), Offset(apexPx, apexPy))
                            }
                            Text(
                                text = "g = ${ExpressionEngine.formatNumber(g * distFactor, 2)} $distUnit/s²",
                                style = MonoSmallStyle,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                            )
                        } else {
                            Canvas(modifier = Modifier.fillMaxSize().padding(14.dp)) {
                                val w = size.width
                                val h = size.height
                                val midY = h / 2f
                                drawLine(extras.axisLine, Offset(0f, midY), Offset(w, midY), 1.3.dp.toPx())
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
                                    val px = ((t / tMax) * w).toFloat()
                                    val py = (midY - (xVal / yMaxPlot) * (h * 0.45)).toFloat()
                                    val pyEnvP = (midY - (env / yMaxPlot) * (h * 0.45)).toFloat()
                                    val pyEnvN = (midY + (env / yMaxPlot) * (h * 0.45)).toFloat()
                                    if (i == 0) {
                                        wave.moveTo(px, py)
                                        envPos.moveTo(px, pyEnvP)
                                        envNeg.moveTo(px, pyEnvN)
                                    } else {
                                        wave.lineTo(px, py)
                                        envPos.lineTo(px, pyEnvP)
                                        envNeg.lineTo(px, pyEnvN)
                                    }
                                }
                                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                drawPath(envPos, colorScheme.tertiary.copy(alpha = 0.65f), style = Stroke(1.5.dp.toPx(), pathEffect = dash))
                                drawPath(envNeg, colorScheme.tertiary.copy(alpha = 0.65f), style = Stroke(1.5.dp.toPx(), pathEffect = dash))
                                drawPath(wave, colorScheme.primary, style = Stroke(2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                            Text(
                                text = "x(t) = A·e^(−γt)·cos(ωt)",
                                style = MonoSmallStyle,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp),
                            )
                        }
                    }

                    // Telemetry readout grid
                    if (mode == PhysicsMode.PROJECTILE) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricTile("Range", "${ExpressionEngine.formatNumber(rangeM * distFactor, 1)} $distUnit", Modifier.weight(1f))
                            MetricTile("Max Height", "${ExpressionEngine.formatNumber(maxHeightM * distFactor, 1)} $distUnit", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricTile("Flight Time", "${ExpressionEngine.formatNumber(timeOfFlight, 2)} s", Modifier.weight(1f))
                            MetricTile("Impact Speed", "${ExpressionEngine.formatNumber(impactSpeedMps * distFactor, 1)} $velUnit", Modifier.weight(1f))
                        }
                    } else {
                        val period = (2.0 * PI) / omega
                        val freq = omega / (2.0 * PI)
                        val qFactor = if (damping > 0.01f) omega / (2.0 * damping) else Double.POSITIVE_INFINITY
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricTile("Period (T)", "${ExpressionEngine.formatNumber(period, 2)} s", Modifier.weight(1f))
                            MetricTile("Freq (f)", "${ExpressionEngine.formatNumber(freq, 2)} Hz", Modifier.weight(1f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MetricTile("Decay τ", if (damping > 0.01f) "${ExpressionEngine.formatNumber(1.0 / damping, 2)} s" else "∞", Modifier.weight(1f))
                            MetricTile("Q Factor", if (qFactor.isFinite()) ExpressionEngine.formatNumber(qFactor, 1) else "∞", Modifier.weight(1f))
                        }
                    }
                }
            }

            // Parameter Sliders Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extras.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (mode == PhysicsMode.PROJECTILE) {
                        ParameterSlider(
                            label = "Initial Velocity (v₀)",
                            valueText = "${ExpressionEngine.formatNumber(velocityMps * distFactor, 1)} $velUnit",
                            value = velocityMps,
                            range = 5f..45f,
                            onValueChange = { velocityMps = it },
                        )
                        ParameterSlider(
                            label = "Launch Angle (θ)",
                            valueText = "${ExpressionEngine.formatNumber(angleDeg.toDouble(), 0)}°",
                            value = angleDeg,
                            range = 10f..85f,
                            onValueChange = { angleDeg = it },
                        )
                        ParameterSlider(
                            label = "Initial Height (h₀)",
                            valueText = "${ExpressionEngine.formatNumber(heightM * distFactor, 1)} $distUnit",
                            value = heightM,
                            range = 0f..25f,
                            onValueChange = { heightM = it },
                        )
                    } else {
                        ParameterSlider(
                            label = "Amplitude (A)",
                            valueText = "${ExpressionEngine.formatNumber(amplitude * distFactor, 2)} $distUnit",
                            value = amplitude,
                            range = 0.5f..3.0f,
                            onValueChange = { amplitude = it },
                        )
                        ParameterSlider(
                            label = "Angular Freq (ω)",
                            valueText = "${ExpressionEngine.formatNumber(omega.toDouble(), 2)} rad/s",
                            value = omega,
                            range = 1.0f..8.0f,
                            onValueChange = { omega = it },
                        )
                        ParameterSlider(
                            label = "Damping (γ)",
                            valueText = "${ExpressionEngine.formatNumber(damping.toDouble(), 2)} s⁻¹",
                            value = damping,
                            range = 0f..0.8f,
                            onValueChange = { damping = it },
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
    modifier: Modifier = Modifier,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(extras.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
        Text(text = value, style = MonoMediumStyle, color = colorScheme.onSurface)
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
