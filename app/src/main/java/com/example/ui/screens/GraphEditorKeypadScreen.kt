package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.ExpressionEngine
import com.example.math.GraphViewport
import com.example.math.NumberFormatMode
import com.example.math.ParsedRelation
import com.example.math.PlotCurve
import com.example.math.RelationParseResult
import com.example.math.Render3DStyle
import com.example.math.ViewDimensionMode
import com.example.ui.components.InteractiveGraphCanvas
import com.example.ui.components.Surface3DCanvas
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle
import kotlin.math.roundToInt

@Composable
fun GraphEditorKeypadScreen(
    curves: List<PlotCurve>,
    viewport: GraphViewport,
    angleMode: AngleMode,
    numberFormatMode: NumberFormatMode,
    showGrid: Boolean,
    traceEnabled: Boolean,
    traceX: Double,
    selectedCurveId: String,
    paramA: Double,
    paramB: Double,
    canUndo: Boolean,
    canRedo: Boolean,
    dimMode: ViewDimensionMode,
    style3D: Render3DStyle,
    azimuth3D: Float,
    elevation3D: Float,
    zoom3D: Float,
    onBack: () -> Unit,
    onOpenProjects: () -> Unit,
    onSaveProject: (title: String, note: String) -> Unit,
    onOpenInspection: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onViewportChange: (GraphViewport) -> Unit,
    onTraceXChange: (Double) -> Unit,
    onClearTrace: () -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetView: () -> Unit,
    onSelectCurve: (String) -> Unit,
    onUpdateCurveExpression: (String, String) -> Unit,
    onToggleCurveVisibility: (String) -> Unit,
    onAddCurve: () -> Unit,
    onRemoveCurve: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDimModeChange: (ViewDimensionMode) -> Unit,
    onStyle3DChange: (Render3DStyle) -> Unit,
    onOrbitChange3D: (Float, Float) -> Unit,
    onZoomChange3D: (Float) -> Unit,
    onLoad3DSample: () -> Unit,
    onResetCamera3D: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    var showSaveDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showFuncsBar by remember { mutableStateOf(false) }
    var isAlphaKeyboard by remember { mutableStateOf(false) }

    // Track cursor selection per curve so left/right arrows & token insertion edit accurately
    var selections by remember { mutableStateOf<Map<String, TextRange>>(emptyMap()) }

    val activeCurve = curves.firstOrNull { it.id == selectedCurveId } ?: curves.firstOrNull()
    val graphTitle = curves.firstOrNull { it.expression.isNotBlank() }?.let { "y = ${it.expression}" }
        ?: "Untitled Graph"

    fun currentSelection(curve: PlotCurve): TextRange {
        val raw = selections[curve.id]
        val len = curve.expression.length
        return if (raw == null) TextRange(len) else TextRange(raw.start.coerceIn(0, len), raw.end.coerceIn(0, len))
    }

    fun insertAtCursor(token: String) {
        val target = activeCurve ?: return
        val sel = currentSelection(target)
        val expr = target.expression
        val start = minOf(sel.start, sel.end)
        val end = maxOf(sel.start, sel.end)
        val updated = expr.substring(0, start) + token + expr.substring(end)
        val newCursor = start + token.length
        selections = selections + (target.id to TextRange(newCursor))
        onUpdateCurveExpression(target.id, updated)
    }

    fun backspaceAtCursor() {
        val target = activeCurve ?: return
        val sel = currentSelection(target)
        val expr = target.expression
        if (expr.isEmpty()) return
        val start = minOf(sel.start, sel.end)
        val end = maxOf(sel.start, sel.end)
        val (updated, newCursor) = if (start != end) {
            expr.substring(0, start) + expr.substring(end) to start
        } else if (start > 0) {
            expr.substring(0, start - 1) + expr.substring(start) to (start - 1)
        } else {
            expr to 0
        }
        selections = selections + (target.id to TextRange(newCursor))
        onUpdateCurveExpression(target.id, updated)
    }

    fun moveCursor(delta: Int) {
        val target = activeCurve ?: return
        val sel = currentSelection(target)
        val next = (sel.end + delta).coerceIn(0, target.expression.length)
        selections = selections + (target.id to TextRange(next))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(extras.surfaceContainerLowest),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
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
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            IconButton(
                                onClick = onOpenProjects,
                                modifier = Modifier.testTag("keypad_open_projects_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FolderOpen,
                                    contentDescription = "Open saved graphs",
                                    tint = colorScheme.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Text(
                                text = graphTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = colorScheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) { showSaveDialog = true }
                                    .testTag("keypad_save_button"),
                            ) {
                                Text(
                                    text = stringResource(R.string.action_save),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }

                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier.testTag("keypad_more_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreHoriz,
                                        contentDescription = "Graph options",
                                        tint = colorScheme.onSurface,
                                    )
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Angle Mode (${angleMode.label})") },
                                        onClick = {
                                            showMoreMenu = false
                                            onToggleAngleMode()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Inspect Point Calculus") },
                                        onClick = {
                                            showMoreMenu = false
                                            onOpenInspection()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Reset Viewport") },
                                        onClick = {
                                            showMoreMenu = false
                                            onResetView()
                                        },
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                }
            }

            // Upper Interactive Graph Canvas (2D or 3D) with Floating Controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 180.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
            ) {
                if (dimMode != ViewDimensionMode.MODE_3D) {
                    InteractiveGraphCanvas(
                        curves = curves,
                        viewport = viewport,
                        angleMode = angleMode,
                        showGrid = showGrid,
                        traceEnabled = traceEnabled,
                        traceX = traceX,
                        selectedCurveId = selectedCurveId,
                        paramA = paramA,
                        paramB = paramB,
                        numberFormatMode = numberFormatMode,
                        onViewportChange = onViewportChange,
                        onTraceXChange = onTraceXChange,
                        onOpenInspection = onOpenInspection,
                        onClearTrace = onClearTrace,
                        onZoomIn = onZoomIn,
                        onZoomOut = onZoomOut,
                        onResetView = onResetView,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    val surfaceTarget = remember(curves, selectedCurveId) {
                        val curve = curves.firstOrNull { it.id == selectedCurveId && it.isVisible && it.expression.isNotBlank() }
                            ?: curves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
                        val parsed = curve?.expression?.let { ExpressionEngine.parseRelation(it) }
                        when (val rel = (parsed as? RelationParseResult.Success)?.relation) {
                            is ParsedRelation.ZOfXY -> rel.expression
                            is ParsedRelation.YOfX -> rel.expression
                            is ParsedRelation.XOfY -> rel.expression
                            is ParsedRelation.Implicit -> rel.diffExpression
                            is ParsedRelation.Inequality -> rel.diffExpression
                            null -> null
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extras.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxSize()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                    ) {
                        Surface3DCanvas(
                            evalZ = { x, y ->
                                surfaceTarget?.evaluate(x, angleMode, 0.0, paramA, paramB, y = y) ?: 0.0
                            },
                            azimuthDeg = azimuth3D,
                            elevationDeg = elevation3D,
                            zoom = zoom3D,
                            renderStyle = style3D,
                            onOrbitChange = onOrbitChange3D,
                            onZoomChange = onZoomChange3D,
                            domainRadius = 3.2,
                            gridResolution = 18,
                            normalizeHeight = false,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("editor_canvas_3d"),
                        )
                    }

                    // Bottom floating 3D Angle HUD & Style selector
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainerLowest.copy(alpha = 0.94f),
                            modifier = Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                        ) {
                            Text(
                                text = "θ = ${azimuth3D.roundToInt()}° · φ = ${elevation3D.roundToInt()}°",
                                style = MonoSmallStyle,
                                color = colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(extras.surfaceContainerLowest.copy(alpha = 0.94f))
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Render3DStyle.entries.forEach { st ->
                                val selected = style3D == st
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (selected) colorScheme.primary else colorScheme.surface.copy(alpha = 0f))
                                        .clickable(role = Role.Button) { onStyle3DChange(st) }
                                        .testTag("editor_3d_style_${st.name.lowercase()}")
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = st.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // Floating top-left 2D | 3D dimension switcher
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = if (dimMode == ViewDimensionMode.MODE_3D) 10.dp else 54.dp, start = 10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(extras.surfaceContainerLowest.copy(alpha = 0.95f))
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    listOf(ViewDimensionMode.MODE_2D, ViewDimensionMode.MODE_3D).forEach { mode ->
                        val selected = dimMode == mode
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) colorScheme.primary else colorScheme.surface.copy(alpha = 0f))
                                .clickable(role = Role.Button) { onDimModeChange(mode) }
                                .testTag("editor_dim_${mode.label.lowercase()}")
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = if (dimMode == ViewDimensionMode.MODE_3D) onResetCamera3D else onOpenInspection,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (dimMode == ViewDimensionMode.MODE_3D) 6.dp else 52.dp, end = 6.dp)
                        .clip(CircleShape)
                        .background(extras.surfaceContainerLowest.copy(alpha = 0.92f))
                        .border(1.dp, colorScheme.outlineVariant, CircleShape)
                        .testTag("keypad_canvas_inspect_button"),
                ) {
                    Icon(
                        imageVector = if (dimMode == ViewDimensionMode.MODE_3D) Icons.Rounded.CenterFocusStrong else Icons.Outlined.Build,
                        contentDescription = if (dimMode == ViewDimensionMode.MODE_3D) "Reset 3D camera" else "Inspect curve calculus",
                        tint = colorScheme.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Expression List Toolbar & Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.surfaceContainerLow),
            ) {
                HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = onAddCurve,
                            modifier = Modifier.testTag("keypad_add_row_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_curve),
                                tint = colorScheme.primary,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainerLowest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onLoad3DSample)
                                .testTag("keypad_3d_sample_button"),
                        ) {
                            Text(
                                text = "z = sin(x)cos(y)",
                                style = MonoSmallStyle,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onUndo,
                            enabled = canUndo,
                            modifier = Modifier.testTag("keypad_undo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Undo",
                                tint = if (canUndo) colorScheme.onSurface else colorScheme.outline,
                            )
                        }
                        IconButton(
                            onClick = onRedo,
                            enabled = canRedo,
                            modifier = Modifier.testTag("keypad_redo_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Redo,
                                contentDescription = "Redo",
                                tint = if (canRedo) colorScheme.onSurface else colorScheme.outline,
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(
                            onClick = onOpenInspection,
                            modifier = Modifier.testTag("keypad_inspect_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Inspection Detail",
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("keypad_collapse_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardDoubleArrowDown,
                                contentDescription = "Collapse keypad",
                                tint = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)

                // Numbered Expression Rows
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 128.dp)
                        .verticalScroll(rememberScrollState())
                        .background(colorScheme.background)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    curves.forEachIndexed { idx, curve ->
                        val isSelected = curve.id == selectedCurveId
                        val curveColor = extras.plotPalette[curve.colorIndex.mod(extras.plotPalette.size)]
                        val parseError = if (curve.expression.isBlank()) {
                            null
                        } else {
                            (ExpressionEngine.parseRelation(curve.expression) as? RelationParseResult.Error)?.message
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extras.surfaceContainerLowest)
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colorScheme.primary else colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp),
                                    )
                                    .clickable(role = Role.Button) { onSelectCurve(curve.id) },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Left numbered color badge
                                Column(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .background(if (isSelected) colorScheme.primary else extras.surfaceContainer)
                                        .clickable(role = Role.Button) { onToggleCurveVisibility(curve.id) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        style = MonoSmallStyle,
                                        color = if (isSelected) colorScheme.onPrimary else colorScheme.onSurfaceVariant,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (curve.isVisible) {
                                                    if (isSelected) colorScheme.onPrimary else curveColor
                                                } else {
                                                    colorScheme.outline.copy(alpha = 0.4f)
                                                },
                                            ),
                                    )
                                }

                                val sel = currentSelection(curve)
                                BasicTextField(
                                    value = TextFieldValue(text = curve.expression, selection = sel),
                                    onValueChange = { tfv ->
                                        onSelectCurve(curve.id)
                                        selections = selections + (curve.id to tfv.selection)
                                        if (tfv.text != curve.expression) {
                                            onUpdateCurveExpression(curve.id, tfv.text)
                                        }
                                    },
                                    singleLine = true,
                                    textStyle = MonoMediumStyle.copy(color = colorScheme.onSurface),
                                    cursorBrush = SolidColor(colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                        .testTag("keypad_row_input_$idx"),
                                    decorationBox = { inner ->
                                        if (curve.expression.isEmpty()) {
                                            Text(
                                                text = "e.g. a*sin(b*x)",
                                                style = MonoMediumStyle,
                                                color = colorScheme.outline,
                                            )
                                        }
                                        inner()
                                    },
                                )

                                IconButton(
                                    onClick = {
                                        onSelectCurve(curve.id)
                                        if (curve.expression.isNotEmpty()) {
                                            selections = selections + (curve.id to TextRange(0))
                                            onUpdateCurveExpression(curve.id, "")
                                        } else if (curves.size > 1) {
                                            onRemoveCurve(curve.id)
                                        }
                                    },
                                    modifier = Modifier.testTag("keypad_clear_row_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear expression ${idx + 1}",
                                        tint = colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            if (parseError != null) {
                                Text(
                                    text = parseError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.error,
                                    modifier = Modifier.padding(start = 44.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Optional Expanded Functions Palette Row (when user taps "funcs")
            if (showFuncsBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(extras.surfaceContainerLow)
                        .border(1.dp, colorScheme.outlineVariant)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(
                        "sin(", "cos(", "tan(", "asin(", "acos(", "atan(",
                        "ln(", "log(", "exp(", "sqrt(", "abs(", "min(", "max(",
                    ).forEach { fnToken ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extras.surfaceContainerLowest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) {
                                    insertAtCursor(fnToken)
                                    showFuncsBar = false
                                },
                        ) {
                            Text(
                                text = fnToken.removeSuffix("("),
                                style = MonoSmallStyle,
                                color = colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // 10-Column Ergonomic iOS Math Keyboard
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(extras.surfaceContainer)
                    .border(1.dp, colorScheme.outlineVariant)
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (!isAlphaKeyboard) {
                    // Row 1: x, y, x², xʸ, 7, 8, 9, ÷, funcs (span 2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeypadCell("x", Modifier.weight(1f)) { insertAtCursor("x") }
                        KeypadCell("y", Modifier.weight(1f)) { insertAtCursor("y") }
                        KeypadCell("x²", Modifier.weight(1f)) { insertAtCursor("^2") }
                        KeypadCell("xʸ", Modifier.weight(1f)) { insertAtCursor("^") }
                        KeypadCell("7", Modifier.weight(1f), isNumeric = true) { insertAtCursor("7") }
                        KeypadCell("8", Modifier.weight(1f), isNumeric = true) { insertAtCursor("8") }
                        KeypadCell("9", Modifier.weight(1f), isNumeric = true) { insertAtCursor("9") }
                        KeypadCell("÷", Modifier.weight(1f), isOp = true) { insertAtCursor("/") }
                        KeypadCell(
                            label = "funcs",
                            modifier = Modifier.weight(2f),
                            isAccentText = true,
                            testTag = "keypad_funcs_button",
                        ) { showFuncsBar = !showFuncsBar }
                    }
                    // Row 2: (, ), <, >, 4, 5, 6, ×, ←, →
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeypadCell("(", Modifier.weight(1f)) { insertAtCursor("(") }
                        KeypadCell(")", Modifier.weight(1f)) { insertAtCursor(")") }
                        KeypadCell("<", Modifier.weight(1f)) { insertAtCursor("<") }
                        KeypadCell(">", Modifier.weight(1f)) { insertAtCursor(">") }
                        KeypadCell("4", Modifier.weight(1f), isNumeric = true) { insertAtCursor("4") }
                        KeypadCell("5", Modifier.weight(1f), isNumeric = true) { insertAtCursor("5") }
                        KeypadCell("6", Modifier.weight(1f), isNumeric = true) { insertAtCursor("6") }
                        KeypadCell("×", Modifier.weight(1f), isOp = true) { insertAtCursor("*") }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Move cursor left",
                            modifier = Modifier.weight(1f),
                            testTag = "keypad_cursor_left",
                        ) { moveCursor(-1) }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Move cursor right",
                            modifier = Modifier.weight(1f),
                            testTag = "keypad_cursor_right",
                        ) { moveCursor(1) }
                    }
                    // Row 3: |x|, ,, ≤, ≥, 1, 2, 3, −, ⌫ (span 2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeypadCell("|x|", Modifier.weight(1f)) { insertAtCursor("abs(") }
                        KeypadCell(",", Modifier.weight(1f)) { insertAtCursor(",") }
                        KeypadCell("≤", Modifier.weight(1f)) { insertAtCursor("<=") }
                        KeypadCell("≥", Modifier.weight(1f)) { insertAtCursor(">=") }
                        KeypadCell("1", Modifier.weight(1f), isNumeric = true) { insertAtCursor("1") }
                        KeypadCell("2", Modifier.weight(1f), isNumeric = true) { insertAtCursor("2") }
                        KeypadCell("3", Modifier.weight(1f), isNumeric = true) { insertAtCursor("3") }
                        KeypadCell("−", Modifier.weight(1f), isOp = true) { insertAtCursor("-") }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.weight(2f),
                            isAction = true,
                            testTag = "keypad_backspace",
                        ) { backspaceAtCursor() }
                    }
                    // Row 4: ABC, √, π, e, 0, ., =, +, ⏎ (span 2)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeypadCell(
                            label = "ABC",
                            modifier = Modifier.weight(1f),
                            isAction = true,
                            testTag = "keypad_toggle_alpha",
                        ) { isAlphaKeyboard = true }
                        KeypadCell("√", Modifier.weight(1f)) { insertAtCursor("sqrt(") }
                        KeypadCell("π", Modifier.weight(1f)) { insertAtCursor("pi") }
                        KeypadCell("e", Modifier.weight(1f)) { insertAtCursor("e") }
                        KeypadCell("0", Modifier.weight(1f), isNumeric = true) { insertAtCursor("0") }
                        KeypadCell(".", Modifier.weight(1f), isNumeric = true) { insertAtCursor(".") }
                        KeypadCell("=", Modifier.weight(1f), isNumeric = true) { insertAtCursor("=") }
                        KeypadCell("+", Modifier.weight(1f), isOp = true) { insertAtCursor("+") }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = "Plot expression",
                            modifier = Modifier.weight(2f),
                            isPrimary = true,
                            testTag = "keypad_enter_plot",
                        ) { onBack() }
                    }
                } else {
                    // Variable & Scientific Alpha Keyboard (reachable via ABC key)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("a", "b", "x", "t", "y", "sin(", "cos(", "tan(").forEach { tok ->
                            KeypadCell(tok.removeSuffix("("), Modifier.weight(1f), isNumeric = true) { insertAtCursor(tok) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("ln(", "log(", "exp(", "abs(", "sqrt(", "min(", "max(", "pow(").forEach { tok ->
                            KeypadCell(tok.removeSuffix("("), Modifier.weight(1f)) { insertAtCursor(tok) }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeypadCell("pi", Modifier.weight(1f)) { insertAtCursor("pi") }
                        KeypadCell("e", Modifier.weight(1f)) { insertAtCursor("e") }
                        KeypadCell("tau", Modifier.weight(1f)) { insertAtCursor("tau") }
                        KeypadCell("!", Modifier.weight(1f)) { insertAtCursor("!") }
                        KeypadCell("%", Modifier.weight(1f)) { insertAtCursor("%") }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Move cursor left",
                            modifier = Modifier.weight(1f),
                        ) { moveCursor(-1) }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Move cursor right",
                            modifier = Modifier.weight(1f),
                        ) { moveCursor(1) }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Backspace",
                            modifier = Modifier.weight(1f),
                            isAction = true,
                        ) { backspaceAtCursor() }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        KeypadCell(
                            label = "123",
                            modifier = Modifier.weight(1.5f),
                            isAction = true,
                            testTag = "keypad_toggle_numeric",
                        ) { isAlphaKeyboard = false }
                        KeypadCell("(", Modifier.weight(1f)) { insertAtCursor("(") }
                        KeypadCell(")", Modifier.weight(1f)) { insertAtCursor(")") }
                        KeypadCell(",", Modifier.weight(1f)) { insertAtCursor(",") }
                        KeypadCell("+", Modifier.weight(1f), isOp = true) { insertAtCursor("+") }
                        KeypadCell("−", Modifier.weight(1f), isOp = true) { insertAtCursor("-") }
                        KeypadIconCell(
                            icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                            contentDescription = "Plot expression",
                            modifier = Modifier.weight(1.5f),
                            isPrimary = true,
                        ) { onBack() }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var title by remember { mutableStateOf(graphTitle) }
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text(stringResource(R.string.save_project_dialog_title), style = MaterialTheme.typography.headlineMedium) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.save_project_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(stringResource(R.string.save_project_note_label)) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProject(title.ifBlank { "Untitled Graph" }, note)
                        showSaveDialog = false
                    },
                ) {
                    Text(stringResource(R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun KeypadCell(
    label: String,
    modifier: Modifier = Modifier,
    isNumeric: Boolean = false,
    isOp: Boolean = false,
    isAction: Boolean = false,
    isAccentText: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    val bg = when {
        isOp -> colorScheme.secondaryContainer
        isNumeric -> extras.surfaceContainerLowest
        isAction -> extras.surfaceContainerHigh
        else -> extras.surfaceContainerLow
    }
    val fg = when {
        isOp -> colorScheme.onSecondaryContainer
        isAccentText -> colorScheme.primary
        else -> colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
            .height(48.dp)
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = if (isNumeric || isOp) MonoMediumStyle else MonoSmallStyle,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun KeypadIconCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isAction: Boolean = false,
    testTag: String? = null,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    val bg = when {
        isPrimary -> colorScheme.primary
        isAction -> extras.surfaceContainerHigh
        else -> extras.surfaceContainerLow
    }
    val tint = if (isPrimary) colorScheme.onPrimary else colorScheme.onSurface
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
            .height(48.dp)
            .border(
                1.dp,
                if (isPrimary) colorScheme.primary else colorScheme.outlineVariant,
                RoundedCornerShape(8.dp),
            )
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
