package com.example.ui.screens

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Dialpad
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.CurveAnalysisResult
import com.example.math.ExportFormat
import com.example.math.ExportJobState
import com.example.math.ExpressionEngine
import com.example.math.GraphViewport
import com.example.math.NumberFormatMode
import com.example.math.PlotCurve
import com.example.math.RelationParseResult
import com.example.math.ThemeMode
import com.example.ui.components.InteractiveGraphCanvas
import com.example.ui.components.NumberFormatToggle
import com.example.ui.components.formatMathAnnotatedString
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GraphStudioScreen(
    curves: List<PlotCurve>,
    viewport: GraphViewport,
    angleMode: AngleMode,
    numberFormatMode: NumberFormatMode,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    showGrid: Boolean,
    traceEnabled: Boolean,
    traceX: Double,
    selectedCurveId: String,
    paramA: Double,
    paramB: Double,
    paramAAnimating: Boolean,
    paramBAnimating: Boolean,
    analysisResult: CurveAnalysisResult?,
    isAnalyzing: Boolean,
    exportJobState: ExportJobState,
    onToggleAngleMode: () -> Unit,
    onNumberFormatChange: (NumberFormatMode) -> Unit,
    onCycleThemeMode: () -> Unit,
    onToggleGrid: () -> Unit,
    onToggleTrace: () -> Unit,
    onClearTrace: () -> Unit,
    onViewportChange: (GraphViewport) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onResetView: () -> Unit,
    onTraceXChange: (Double) -> Unit,
    onSelectCurve: (String) -> Unit,
    onUpdateCurveExpression: (String, String) -> Unit,
    onToggleCurveVisibility: (String) -> Unit,
    onCycleCurveColor: (String) -> Unit,
    onAddCurve: () -> Unit,
    onRemoveCurve: (String) -> Unit,
    onAppendToken: (String) -> Unit,
    onParamAChange: (Double) -> Unit,
    onParamBChange: (Double) -> Unit,
    onToggleParamAAnimation: () -> Unit,
    onToggleParamBAnimation: () -> Unit,
    onOpenInspection: () -> Unit,
    onOpenKeypad: () -> Unit,
    onOpenScanner: () -> Unit,
    onSaveProject: (title: String, note: String) -> Unit,
    onAnalyzeCurve: () -> Unit,
    onStartExport: (ExportFormat) -> Unit,
    onShareExportedFile: (filePath: String, mimeType: String) -> Unit,
    onDismissExport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    var showSaveDialog by remember { mutableStateOf(false) }
    var showAnalysisSheet by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showInlineKeyboard by remember { mutableStateOf(false) }
    val selectedCurve = curves.firstOrNull { it.id == selectedCurveId } ?: curves.firstOrNull()

    val quickTokens = remember {
        listOf(
            "x" to "x",
            "x²" to "^2",
            "√" to "sqrt(",
            "π" to "pi",
            "sin" to "sin(",
            "cos" to "cos(",
            "1/x" to "1/",
        )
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
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Header toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.studio_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = "x: [${ExpressionEngine.formatNumber(viewport.xMin, 1)}, ${ExpressionEngine.formatNumber(viewport.xMax, 1)}]",
                        style = MonoSmallStyle,
                        color = colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = extras.surfaceContainer,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(role = Role.Button, onClick = onToggleAngleMode)
                            .testTag("studio_angle_mode_button"),
                    ) {
                        Text(
                            text = angleMode.label,
                            style = MonoSmallStyle,
                            color = colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    IconButton(
                        onClick = onCycleThemeMode,
                        modifier = Modifier.testTag("studio_theme_toggle"),
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = stringResource(R.string.cd_toggle_theme),
                            tint = colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = { showSaveDialog = true },
                        modifier = Modifier.testTag("studio_save_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkBorder,
                            contentDescription = stringResource(R.string.cd_save_project),
                            tint = colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            // Studio Tools Strip (Grid, Trace, Inspect, Keypad, Analyze, Background Export)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StudioToolChip(
                    label = "Keypad",
                    icon = Icons.Outlined.Dialpad,
                    active = false,
                    onClick = onOpenKeypad,
                    testTag = "studio_keypad_button",
                )
                StudioToolChip(
                    label = "Inspect",
                    icon = Icons.Outlined.Tune,
                    active = false,
                    onClick = onOpenInspection,
                    testTag = "studio_inspect_button",
                )
                StudioToolChip(
                    label = "Grid",
                    icon = Icons.Outlined.GridOn,
                    active = showGrid,
                    onClick = onToggleGrid,
                    testTag = "studio_grid_toggle",
                )
                StudioToolChip(
                    label = "Trace",
                    icon = Icons.Outlined.Timeline,
                    active = traceEnabled,
                    onClick = onToggleTrace,
                    testTag = "studio_trace_toggle",
                )
                StudioToolChip(
                    label = stringResource(R.string.action_analyze),
                    icon = Icons.Outlined.Analytics,
                    active = showAnalysisSheet,
                    onClick = {
                        onAnalyzeCurve()
                        showAnalysisSheet = true
                    },
                    testTag = "studio_analyze_button",
                )
                StudioToolChip(
                    label = stringResource(R.string.action_export),
                    icon = Icons.Outlined.Share,
                    active = exportJobState is ExportJobState.Running,
                    onClick = { showExportDialog = true },
                    testTag = "studio_export_button",
                )
            }

            // Primary Interactive Canvas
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
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 210.dp),
            )

            // Bottom-Reachable Expression & Parameter Dock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Expressions section header with Scan, Keypad & Add f(x)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Expressions",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainerLowest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onOpenScanner)
                                .testTag("studio_scan_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = stringResource(R.string.cd_scan_equation),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.action_scan),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.onSurface,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (showInlineKeyboard) colorScheme.primaryContainer.copy(alpha = 0.14f) else extras.surfaceContainerLowest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(
                                    1.dp,
                                    if (showInlineKeyboard) colorScheme.primary else colorScheme.outlineVariant,
                                    RoundedCornerShape(999.dp),
                                )
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button) { showInlineKeyboard = !showInlineKeyboard }
                                .testTag("studio_inline_keypad_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Keyboard,
                                    contentDescription = "Toggle equation keyboard",
                                    tint = if (showInlineKeyboard) colorScheme.primary else colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = stringResource(R.string.action_keypad),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (showInlineKeyboard) colorScheme.primary else colorScheme.onSurface,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainerLowest,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onAddCurve)
                                .testTag("studio_header_add_curve"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.cd_add_curve),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Add",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Curve Expressions List
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extras.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp)),
                ) {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        curves.forEachIndexed { idx, curve ->
                            val isSelected = curve.id == selectedCurveId
                            val parseError = if (curve.expression.isBlank()) {
                                null
                            } else {
                                (ExpressionEngine.parseRelation(curve.expression) as? RelationParseResult.Error)?.message
                            }
                            val curveColor = extras.plotPalette[curve.colorIndex.mod(extras.plotPalette.size)]

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelected) extras.surfaceContainerLow else extras.surfaceContainerLowest
                                    )
                                    .clickable(role = Role.Button) { onSelectCurve(curve.id) }
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(CircleShape)
                                            .clickable(role = Role.Button) { onCycleCurveColor(curve.id) }
                                            .semantics { contentDescription = "Change colour of ${curve.label}" },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (curve.isVisible) curveColor else curveColor.copy(alpha = 0.28f)
                                                )
                                                .border(1.dp, colorScheme.outlineVariant, CircleShape),
                                        )
                                    }

                                    Text(
                                        text = "${curve.label}=",
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurfaceVariant,
                                    )

                                    BasicTextField(
                                        value = curve.expression,
                                        onValueChange = {
                                            onSelectCurve(curve.id)
                                            onUpdateCurveExpression(curve.id, it)
                                        },
                                        singleLine = true,
                                        textStyle = MonoMediumStyle.copy(color = colorScheme.onSurface),
                                        cursorBrush = SolidColor(colorScheme.primary),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("curve_input_$idx")
                                            .padding(vertical = 8.dp),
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
                                        onClick = { onToggleCurveVisibility(curve.id) },
                                        modifier = Modifier.testTag("curve_visibility_$idx"),
                                    ) {
                                        Icon(
                                            imageVector = if (curve.isVisible) {
                                                Icons.Outlined.Visibility
                                            } else {
                                                Icons.Outlined.VisibilityOff
                                            },
                                            contentDescription = stringResource(R.string.cd_toggle_curve_visibility),
                                            tint = if (curve.isVisible) curveColor else colorScheme.outline,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }

                                    IconButton(
                                        onClick = { onRemoveCurve(curve.id) },
                                        modifier = Modifier.testTag("curve_delete_$idx"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_delete_curve),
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
                                        modifier = Modifier.padding(start = 52.dp, bottom = 4.dp),
                                    )
                                }
                            }
                        }

                        // Live Formatted Math Preview Strip
                        if (selectedCurve != null) {
                            val rawPreview = if (selectedCurve.expression.contains("=") ||
                                selectedCurve.expression.contains("<") ||
                                selectedCurve.expression.contains(">")
                            ) {
                                selectedCurve.expression
                            } else {
                                "${selectedCurve.label} = ${selectedCurve.expression.ifBlank { "…" }}"
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(extras.surfaceContainer.copy(alpha = 0.65f))
                                    .border(1.dp, colorScheme.outlineVariant.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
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
                                    text = formatMathAnnotatedString(rawPreview),
                                    style = MonoSmallStyle,
                                    color = colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Add Curve row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button, onClick = onAddCurve)
                                .testTag("add_curve_button")
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cd_add_curve),
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Add f(x)",
                                style = MaterialTheme.typography.labelLarge,
                                color = colorScheme.primary,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "${curves.size} active",
                                style = MonoSmallStyle,
                                color = colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Inline 29-Key Equation Keyboard (toggleable from Expressions header)
                if (showInlineKeyboard && selectedCurve != null) {
                    StudioInlineEquationKeyboard(
                        onInsert = onAppendToken,
                        onBackspace = {
                            if (selectedCurve.expression.isNotEmpty()) {
                                onUpdateCurveExpression(selectedCurve.id, selectedCurve.expression.dropLast(1))
                            }
                        },
                        onClear = {
                            onUpdateCurveExpression(selectedCurve.id, "")
                        },
                        onDone = { showInlineKeyboard = false },
                    )
                }

                // Parameter Sliders Card with Dec/Frac toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Parameters",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                            NumberFormatToggle(
                                mode = numberFormatMode,
                                onModeChange = onNumberFormatChange,
                                testTagPrefix = "studio_format",
                            )
                        }
                        StudioParameterSliderRow(
                            name = "a",
                            value = paramA,
                            valueText = ExpressionEngine.formatValue(paramA, numberFormatMode, decimals = 2),
                            range = -3f..3f,
                            isPlaying = paramAAnimating,
                            onValueChange = onParamAChange,
                            onTogglePlay = onToggleParamAAnimation,
                            playTag = "param_a_play_button",
                            sliderTag = "param_a_slider",
                        )
                        StudioParameterSliderRow(
                            name = "b",
                            value = paramB,
                            valueText = ExpressionEngine.formatValue(paramB, numberFormatMode, decimals = 2),
                            range = 0.2f..4f,
                            isPlaying = paramBAnimating,
                            onValueChange = onParamBChange,
                            onTogglePlay = onToggleParamBAnimation,
                            playTag = "param_b_play_button",
                            sliderTag = "param_b_slider",
                        )
                    }
                }

                // 7-Column Quick-Math Keycap Strip (matching Stitch)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    quickTokens.forEach { (display, insert) ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = extras.surfaceContainerLowest,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button) { onAppendToken(insert) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = display,
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        SaveProjectDialog(
            initialTitle = curves.firstOrNull { it.expression.isNotBlank() }?.let { "Plot of ${it.expression}" }
                ?: "Untitled Graph",
            onDismiss = { showSaveDialog = false },
            onSave = { title, note ->
                onSaveProject(title, note)
                showSaveDialog = false
            },
        )
    }

    if (showAnalysisSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAnalysisSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            CurveAnalysisSheetContent(
                result = analysisResult,
                isAnalyzing = isAnalyzing,
                onJumpToX = { targetX ->
                    onTraceXChange(targetX)
                    showAnalysisSheet = false
                },
            )
        }
    }

    if (showExportDialog) {
        BackgroundExportDialog(
            exportJobState = exportJobState,
            onExport = onStartExport,
            onShare = onShareExportedFile,
            onDismiss = {
                showExportDialog = false
                onDismissExport()
            },
        )
    }
}

@Composable
private fun StudioInlineEquationKeyboard(
    onInsert: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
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
                listOf("y" to "y", "xʸ" to "^(", "eˣ" to "exp(", "ln" to "ln(", "log" to "log(", "tan" to "tan(").forEach { (d, t) ->
                    StudioKbKey(d, Modifier.weight(1f), accent = d == "y") { onInsert(t) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("|x|" to "abs(", "(" to "(", ")" to ")", "=" to "=", "≤" to "<=", "≥" to ">=").forEach { (d, t) ->
                    StudioKbKey(d, Modifier.weight(1f), outlined = true) { onInsert(t) }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioKbKey("7", Modifier.weight(1f), numeric = true) { onInsert("7") }
                StudioKbKey("8", Modifier.weight(1f), numeric = true) { onInsert("8") }
                StudioKbKey("9", Modifier.weight(1f), numeric = true) { onInsert("9") }
                StudioKbKey("÷", Modifier.weight(1f)) { onInsert("/") }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = extras.surfaceContainer,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onBackspace)
                        .testTag("studio_inline_kb_backspace"),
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
                StudioKbKey("4", Modifier.weight(1f), numeric = true) { onInsert("4") }
                StudioKbKey("5", Modifier.weight(1f), numeric = true) { onInsert("5") }
                StudioKbKey("6", Modifier.weight(1f), numeric = true) { onInsert("6") }
                StudioKbKey("×", Modifier.weight(1f)) { onInsert("*") }
                StudioKbKey("AC", Modifier.weight(1f), errorAccent = true) { onClear() }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioKbKey("1", Modifier.weight(1f), numeric = true) { onInsert("1") }
                StudioKbKey("2", Modifier.weight(1f), numeric = true) { onInsert("2") }
                StudioKbKey("3", Modifier.weight(1f), numeric = true) { onInsert("3") }
                StudioKbKey("−", Modifier.weight(1f)) { onInsert("-") }
                StudioKbKey("+", Modifier.weight(1f)) { onInsert("+") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                StudioKbKey("0", Modifier.weight(2f), numeric = true) { onInsert("0") }
                StudioKbKey(".", Modifier.weight(1f), numeric = true) { onInsert(".") }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colorScheme.primary,
                    modifier = Modifier
                        .weight(2f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onDone)
                        .testTag("studio_inline_kb_done"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text("Done", style = MaterialTheme.typography.labelSmall, color = colorScheme.onPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioKbKey(
    label: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    outlined: Boolean = false,
    accent: Boolean = false,
    errorAccent: Boolean = false,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    val bg = when {
        numeric -> extras.surfaceContainerLowest
        outlined -> extras.surfaceContainerLow
        else -> extras.surfaceContainer
    }
    val fg = when {
        errorAccent -> colorScheme.error
        accent -> colorScheme.primary
        else -> colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .then(
                if (numeric || outlined) Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
                else Modifier
            )
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
            Text(text = label, style = MonoSmallStyle, color = fg, maxLines = 1)
        }
    }
}

@Composable
private fun StudioParameterSliderRow(
    name: String,
    value: Double,
    valueText: String,
    range: ClosedFloatingPointRange<Float>,
    isPlaying: Boolean,
    onValueChange: (Double) -> Unit,
    onTogglePlay: () -> Unit,
    playTag: String,
    sliderTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        IconButton(
            onClick = onTogglePlay,
            modifier = Modifier.testTag(playTag),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(extras.surfaceContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Animate parameter $name",
                    tint = colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = "$name =",
            style = MonoSmallStyle,
            color = colorScheme.onSurface,
        )
        Slider(
            value = value.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = { onValueChange(it.toDouble()) },
            valueRange = range,
            modifier = Modifier
                .weight(1f)
                .testTag(sliderTag),
        )
        Text(
            text = valueText,
            style = MonoSmallStyle,
            color = colorScheme.primary,
            modifier = Modifier.width(52.dp),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun StudioToolChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) colorScheme.primaryContainer.copy(alpha = 0.14f) else extras.surfaceContainerLowest,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .border(
                1.dp,
                if (active) colorScheme.primary else colorScheme.outlineVariant,
                RoundedCornerShape(999.dp),
            )
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) colorScheme.primary else colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun CurveAnalysisSheetContent(
    result: CurveAnalysisResult?,
    isAnalyzing: Boolean,
    onJumpToX: (Double) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Numerical Analysis",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onSurface,
                )
                if (result != null) {
                    Text(
                        text = "${result.curveLabel} = ${result.expression}",
                        style = MonoSmallStyle,
                        color = colorScheme.primary,
                    )
                }
            }
            if (isAnalyzing) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
            }
        }

        if (result == null && !isAnalyzing) {
            Text(
                text = "Enter a valid mathematical expression in the editor to analyze roots, extrema, and integrals.",
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant,
            )
        } else if (result != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalysisStatBox(
                    label = "Definite ∫ dx",
                    value = ExpressionEngine.formatNumber(result.integral, 4),
                    modifier = Modifier.weight(1f),
                )
                AnalysisStatBox(
                    label = "y-Intercept",
                    value = ExpressionEngine.formatNumber(result.yIntercept, 4),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnalysisStatBox(
                    label = "Min y",
                    value = ExpressionEngine.formatNumber(result.minY, 4),
                    modifier = Modifier.weight(1f),
                )
                AnalysisStatBox(
                    label = "Max y",
                    value = ExpressionEngine.formatNumber(result.maxY, 4),
                    modifier = Modifier.weight(1f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Roots (tap to trace)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                if (result.roots.isEmpty()) {
                    Text(
                        text = "No roots detected in current viewport.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        result.roots.forEachIndexed { idx, rootX ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) { onJumpToX(rootX) }
                                    .testTag("analysis_root_chip_$idx"),
                            ) {
                                Text(
                                    text = "x = ${ExpressionEngine.formatNumber(rootX, 4)}",
                                    style = MonoSmallStyle,
                                    color = colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (result.extrema.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Local Extrema (tap to trace)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        result.extrema.forEach { ext ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable(role = Role.Button) { onJumpToX(ext.x) },
                            ) {
                                Text(
                                    text = "${if (ext.isMaximum) "Max" else "Min"} (${ExpressionEngine.formatNumber(ext.x, 2)}, ${ExpressionEngine.formatNumber(ext.y, 2)})",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Sampled Table",
                    style = MaterialTheme.typography.labelMedium,
                    color = colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extras.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Text("x", style = MonoSmallStyle, color = colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text(result.curveLabel, style = MonoSmallStyle, color = colorScheme.primary, modifier = Modifier.weight(1f))
                            Text("f'(x)", style = MonoSmallStyle, color = colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        }
                        HorizontalDivider(color = colorScheme.outlineVariant)
                        result.tableRows.take(11).forEach { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onJumpToX(row.x) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Text(ExpressionEngine.formatNumber(row.x, 2), style = MonoSmallStyle, color = colorScheme.onSurface, modifier = Modifier.weight(1f))
                                Text(ExpressionEngine.formatNumber(row.y, 3), style = MonoSmallStyle, color = colorScheme.primary, modifier = Modifier.weight(1f))
                                Text(ExpressionEngine.formatNumber(row.slope, 2), style = MonoSmallStyle, color = colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalysisStatBox(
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
private fun BackgroundExportDialog(
    exportJobState: ExportJobState,
    onExport: (ExportFormat) -> Unit,
    onShare: (filePath: String, mimeType: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.export_dialog_title),
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extras.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, enabled = exportJobState !is ExportJobState.Running) {
                            onExport(ExportFormat.PNG)
                        }
                        .testTag("export_png_option"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, tint = colorScheme.primary)
                        Column {
                            Text(stringResource(R.string.export_png_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.export_png_subtitle), style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = extras.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Button, enabled = exportJobState !is ExportJobState.Running) {
                            onExport(ExportFormat.CSV)
                        }
                        .testTag("export_csv_option"),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(Icons.Outlined.TableChart, contentDescription = null, tint = colorScheme.secondary)
                        Column {
                            Text(stringResource(R.string.export_csv_title), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.export_csv_subtitle), style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
                        }
                    }
                }

                when (exportJobState) {
                    is ExportJobState.Running -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Text(
                                text = "WorkManager generating ${exportJobState.format.name} in background…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.primary,
                            )
                        }
                    }
                    is ExportJobState.Succeeded -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 4.dp),
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Ready: ${exportJobState.fileName}",
                                style = MonoSmallStyle,
                                color = colorScheme.primary,
                            )
                        }
                    }
                    is ExportJobState.Failed -> {
                        Text(
                            text = exportJobState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colorScheme.error,
                        )
                    }
                    ExportJobState.Idle -> Unit
                }
            }
        },
        confirmButton = {
            if (exportJobState is ExportJobState.Succeeded) {
                Button(
                    onClick = { onShare(exportJobState.filePath, exportJobState.mimeType) },
                    modifier = Modifier.testTag("export_share_button"),
                ) {
                    Text(stringResource(R.string.action_share))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SaveProjectDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.save_project_dialog_title),
                style = MaterialTheme.typography.headlineMedium,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(stringResource(R.string.save_project_name_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_project_title_input"),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(stringResource(R.string.save_project_note_label)) },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_project_note_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.ifBlank { "Untitled Graph" }, note) },
                modifier = Modifier.testTag("save_project_confirm_button"),
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}
