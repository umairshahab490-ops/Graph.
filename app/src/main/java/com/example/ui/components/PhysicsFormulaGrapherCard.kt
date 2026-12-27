package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.math.AngleMode
import com.example.math.ExpressionEngine
import com.example.math.GraphViewport
import com.example.math.ParsedRelation
import com.example.math.PhysicsCurriculumCatalog
import com.example.math.PhysicsFormulaCategory
import com.example.math.RelationParseResult
import com.example.math.Render3DStyle
import com.example.math.ViewDimensionMode
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun PhysicsFormulaGrapherCard(
    velocityMps: Float,
    angleDeg: Float,
    gravityMps2: Double,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    var viewMode by remember { mutableStateOf(ViewDimensionMode.SPLIT) }
    var draftFormula by remember { mutableStateOf("v0*sin(theta)*x - 0.5*g*x^2") }
    var committedFormula by remember { mutableStateOf("v0*sin(theta)*x - 0.5*g*x^2") }
    var selectedCategory by remember { mutableStateOf(PhysicsFormulaCategory.MECHANICS) }
    var activePresetId by remember { mutableStateOf("mech_proj") }
    var parseError by remember { mutableStateOf<String?>(null) }

    var azimuthDeg by remember { mutableFloatStateOf(36f) }
    var elevationDeg by remember { mutableFloatStateOf(24f) }
    var zoom3D by remember { mutableFloatStateOf(1.0f) }
    var customViewport2D by remember(committedFormula) { mutableStateOf<GraphViewport?>(null) }

    val parsedRelation = remember(committedFormula) {
        ExpressionEngine.parseRelation(committedFormula)
    }

    val compiledExpr = remember(parsedRelation) {
        when (val res = parsedRelation) {
            is RelationParseResult.Success -> when (val rel = res.relation) {
                is ParsedRelation.ZOfXY -> rel.expression
                is ParsedRelation.YOfX -> rel.expression
                is ParsedRelation.XOfY -> rel.expression
                is ParsedRelation.Implicit -> rel.diffExpression
                is ParsedRelation.Inequality -> rel.diffExpression
            }
            is RelationParseResult.Error -> null
        }
    }

    val thetaRad = angleDeg * PI / 180.0
    val categoryPresets = remember(selectedCategory) {
        PhysicsCurriculumCatalog.byCategory(selectedCategory)
    }

    fun applyFormula(expr: String, presetId: String? = null) {
        draftFormula = expr
        if (presetId != null) activePresetId = presetId else activePresetId = ""
        when (val check = ExpressionEngine.parseRelation(expr)) {
            is RelationParseResult.Success -> {
                committedFormula = expr
                parseError = null
            }
            is RelationParseResult.Error -> {
                parseError = check.message
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Section header: Formula Grapher + Split | 2D | 3D switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Formula Grapher",
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(extras.surfaceContainer)
                    .padding(2.dp),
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
                            .clickable(role = Role.Button) { viewMode = mode }
                            .testTag("physics_dim_${mode.label.lowercase()}")
                            .padding(horizontal = 10.dp, vertical = 4.dp),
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

        // Equation Input, Preview, Curriculum Library & Quick Symbols Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = extras.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Input + Plot button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(extras.surfaceContainerLow)
                        .border(
                            width = 1.dp,
                            color = if (parseError != null) colorScheme.error else colorScheme.outlineVariant,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colorScheme.primary),
                    )
                    BasicTextField(
                        value = draftFormula,
                        onValueChange = { next ->
                            draftFormula = next
                            activePresetId = ""
                            parseError = null
                            if (ExpressionEngine.parseRelation(next) is RelationParseResult.Success) {
                                committedFormula = next
                            }
                        },
                        singleLine = true,
                        textStyle = MonoSmallStyle.copy(color = colorScheme.onSurface),
                        cursorBrush = SolidColor(colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("physics_formula_input"),
                        decorationBox = { inner ->
                            if (draftFormula.isEmpty()) {
                                Text(
                                    text = "e.g. v0*sin(theta)*x - 0.5*g*x^2",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            inner()
                        },
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colorScheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button) { applyFormula(draftFormula) }
                            .testTag("physics_plot_formula_button"),
                    ) {
                        Text(
                            text = "Plot",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                if (parseError != null) {
                    Text(
                        text = parseError ?: "",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.error,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                // Formatted Math Preview Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(extras.surfaceContainerLow)
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = formatMathAnnotatedString(
                            raw = if (draftFormula.contains("=")) draftFormula else "f(x,y) = $draftFormula",
                            physicsNotation = true,
                        ),
                        style = MonoSmallStyle,
                        color = colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Curriculum Library Header & 4-Tab Category Picker
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Curriculum Library",
                            style = MaterialTheme.typography.labelSmall,
                            color = colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${selectedCategory.label} · ${categoryPresets.size}",
                            style = MonoSmallStyle,
                            color = colorScheme.primary,
                            modifier = Modifier.testTag("physics_curriculum_badge"),
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(999.dp))
                            .background(extras.surfaceContainer)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        PhysicsFormulaCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (selected) extras.surfaceContainerLowest
                                        else colorScheme.surface.copy(alpha = 0f),
                                    )
                                    .clickable(role = Role.Button) { selectedCategory = cat }
                                    .testTag("physics_cat_${cat.name.lowercase()}")
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    // 2-Column Preset Grid
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        categoryPresets.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowItems.forEach { preset ->
                                    val isSelected = activePresetId == preset.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) {
                                            colorScheme.primaryContainer.copy(alpha = 0.14f)
                                        } else {
                                            extras.surfaceContainerLow
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
                                                shape = RoundedCornerShape(10.dp),
                                            )
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(role = Role.Button) { applyFormula(preset.expression, preset.id) }
                                            .testTag("physics_preset_${preset.id}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                            verticalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            Text(
                                                text = preset.name,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = if (isSelected) colorScheme.primary else colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = preset.formulaDisplay,
                                                style = MonoSmallStyle,
                                                color = colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                if (rowItems.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // 7 Quick Physics & Math Symbol Keys
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val quickSymbols = remember {
                        listOf(
                            Triple("x", "x", false),
                            Triple("y", "y", false),
                            Triple("v", "v0", true),
                            Triple("g", "g", false),
                            Triple("x", "^2", false),
                            Triple("sin", "sin(", false),
                            Triple("cos", "cos(", false),
                        )
                    }
                    quickSymbols.forEachIndexed { idx, (label, tok, isSub) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extras.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .height(40.dp)
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    val next = draftFormula + tok
                                    draftFormula = next
                                    activePresetId = ""
                                    parseError = null
                                    if (ExpressionEngine.parseRelation(next) is RelationParseResult.Success) {
                                        committedFormula = next
                                    }
                                }
                                .testTag("physics_sym_$idx"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                when {
                                    isSub -> MathSubSupText(base = "v", script = "0", isSubscript = true)
                                    tok == "^2" -> MathSubSupText(base = "x", script = "2", isSubscript = false)
                                    else -> Text(
                                        text = label,
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dynamic 2D Slice & 3D Surface Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = extras.surfaceContainerLowest,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp)),
        ) {
            Column {
                if (viewMode != ViewDimensionMode.MODE_3D) {
                    val autoViewport2D = remember(compiledExpr, velocityMps, thetaRad, gravityMps2) {
                        val xMinAuto = -4.0
                        val xMaxAuto = 4.0
                        var yMinAuto = Double.POSITIVE_INFINITY
                        var yMaxAuto = Double.NEGATIVE_INFINITY
                        if (compiledExpr != null) {
                            for (i in 0..80) {
                                val xv = xMinAuto + (xMaxAuto - xMinAuto) * (i.toDouble() / 80)
                                val yv = compiledExpr.evaluate(
                                    x = xv,
                                    angleMode = AngleMode.RAD,
                                    y = 0.0,
                                    v0 = velocityMps.toDouble(),
                                    theta = thetaRad,
                                    g = gravityMps2,
                                )
                                if (yv.isFinite()) {
                                    if (yv < yMinAuto) yMinAuto = yv
                                    if (yv > yMaxAuto) yMaxAuto = yv
                                }
                            }
                        }
                        if (!yMinAuto.isFinite() || !yMaxAuto.isFinite()) {
                            yMinAuto = -2.0
                            yMaxAuto = 2.0
                        }
                        if (abs(yMaxAuto - yMinAuto) < 1e-3) {
                            yMinAuto -= 1.0
                            yMaxAuto += 1.0
                        } else {
                            val pad = (yMaxAuto - yMinAuto) * 0.16
                            yMinAuto -= pad
                            yMaxAuto += pad
                        }
                        GraphViewport(
                            centerX = (xMinAuto + xMaxAuto) * 0.5,
                            centerY = (yMinAuto + yMaxAuto) * 0.5,
                            xSpan = xMaxAuto - xMinAuto,
                            ySpan = yMaxAuto - yMinAuto,
                        )
                    }
                    val activeViewport2D = customViewport2D ?: autoViewport2D
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(extras.surfaceContainerLowest),
                    ) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pinchZoomPan(
                                    viewport = activeViewport2D,
                                    onViewportChange = { customViewport2D = it },
                                    allowSingleFingerPan = { customViewport2D != null },
                                    onDoubleTap = { tapOffset, w, h ->
                                        customViewport2D = if (customViewport2D != null && activeViewport2D.xSpan < autoViewport2D.xSpan * 0.7) {
                                            null
                                        } else {
                                            activeViewport2D.transformedAround(tapOffset, tapOffset, 2.0f, w, h)
                                        }
                                    },
                                )
                                .testTag("physics_formula_2d_canvas"),
                        ) {
                            val w = size.width
                            val h = size.height
                            if (w <= 10f || h <= 10f) return@Canvas

                            for (i in 1..5) {
                                val gx = w * (i / 6f)
                                drawLine(extras.gridLine, Offset(gx, 0f), Offset(gx, h), 1.dp.toPx())
                            }
                            for (j in 1..3) {
                                val gy = h * (j / 4f)
                                drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), 1.dp.toPx())
                            }

                            val compiled = compiledExpr ?: return@Canvas
                            val xMin = activeViewport2D.xMin
                            val xMax = activeViewport2D.xMax
                            val yMin = activeViewport2D.yMin
                            val yMax = activeViewport2D.yMax
                            val sampleCount = 120
                            val xs = DoubleArray(sampleCount + 1)
                            val ys = DoubleArray(sampleCount + 1)
                            for (i in 0..sampleCount) {
                                val xv = xMin + (xMax - xMin) * (i.toDouble() / sampleCount)
                                val yv = compiled.evaluate(
                                    x = xv,
                                    angleMode = AngleMode.RAD,
                                    y = 0.0,
                                    v0 = velocityMps.toDouble(),
                                    theta = thetaRad,
                                    g = gravityMps2,
                                )
                                xs[i] = xv
                                ys[i] = yv
                            }

                            fun sx(xv: Double) = (((xv - xMin) / (xMax - xMin)) * w).toFloat()
                            fun sy(yv: Double) = (h - ((yv - yMin) / (yMax - yMin)) * h).toFloat()

                            val zeroX = sx(0.0)
                            if (zeroX in 0f..w) {
                                drawLine(extras.axisLine, Offset(zeroX, 0f), Offset(zeroX, h), 1.2.dp.toPx())
                            }
                            val zeroY = sy(0.0)
                            if (zeroY in 0f..h) {
                                drawLine(extras.axisLine, Offset(0f, zeroY), Offset(w, zeroY), 1.2.dp.toPx())
                            }

                            val path = Path()
                            var penDown = false
                            for (i in 0..sampleCount) {
                                val yv = ys[i]
                                if (yv.isFinite()) {
                                    val px = sx(xs[i])
                                    val py = sy(yv).coerceIn(-h, h * 2f)
                                    if (!penDown) {
                                        path.moveTo(px, py)
                                        penDown = true
                                    } else {
                                        path.lineTo(px, py)
                                    }
                                } else {
                                    penDown = false
                                }
                            }
                            drawPath(
                                path = path,
                                color = colorScheme.primary,
                                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                            )
                        }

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
                                        .background(colorScheme.primary),
                                )
                                Text(
                                    text = "2D Slice (y = 0)",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainerLowest.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .then(
                                    if (customViewport2D != null) {
                                        Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable(role = Role.Button) { customViewport2D = null }
                                    } else {
                                        Modifier
                                    }
                                )
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                        ) {
                            Text(
                                text = if (customViewport2D != null) "Reset" else "R² · Pinch",
                                style = MonoSmallStyle,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }

                if (viewMode == ViewDimensionMode.SPLIT) {
                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                }

                if (viewMode != ViewDimensionMode.MODE_2D) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
                            .background(extras.surfaceContainerLow),
                    ) {
                        Surface3DCanvas(
                            evalZ = { xVal, yVal ->
                                compiledExpr?.evaluate(
                                    x = xVal,
                                    angleMode = AngleMode.RAD,
                                    y = yVal,
                                    v0 = velocityMps.toDouble(),
                                    theta = thetaRad,
                                    g = gravityMps2,
                                ) ?: Double.NaN
                            },
                            azimuthDeg = azimuthDeg,
                            elevationDeg = elevationDeg,
                            zoom = zoom3D,
                            renderStyle = Render3DStyle.SHADED,
                            onOrbitChange = { az, el ->
                                azimuthDeg = az
                                elevationDeg = el
                            },
                            onZoomChange = { zoom3D = it },
                            sliceY = 0.0,
                            domainRadius = 4.0,
                            gridResolution = 18,
                            normalizeHeight = true,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("physics_formula_3d_canvas"),
                        )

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
                                    text = "θ = ${azimuthDeg.roundToInt()}° · φ = ${elevationDeg.roundToInt()}°",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainerLowest.copy(alpha = 0.92f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                        ) {
                            Text(
                                text = "R³ · Pinch",
                                style = MonoSmallStyle,
                                color = colorScheme.tertiary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
