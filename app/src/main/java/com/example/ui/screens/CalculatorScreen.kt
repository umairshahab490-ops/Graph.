package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.CalculatorHistoryEntry
import com.example.math.ExpressionEngine
import com.example.math.NumberFormatMode
import com.example.ui.components.NumberFormatToggle
import com.example.ui.components.formatMathAnnotatedString
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle

@Composable
fun CalculatorScreen(
    expression: String,
    angleMode: AngleMode,
    numberFormatMode: NumberFormatMode,
    lastAnswer: Double,
    history: List<CalculatorHistoryEntry>,
    onBack: () -> Unit,
    onToggleAngleMode: () -> Unit,
    onNumberFormatChange: (NumberFormatMode) -> Unit,
    onAppendToken: (String) -> Unit,
    onBackspace: () -> Unit,
    onClear: () -> Unit,
    onEvaluate: () -> Unit,
    onSelectHistoryExpression: (String) -> Unit,
    onPlotExpression: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    val livePreview = remember(expression, angleMode, lastAnswer, numberFormatMode) {
        if (expression.isBlank()) "0"
        else ExpressionEngine.evaluateScalar(expression, angleMode, lastAnswer)
            .map {
                ExpressionEngine.formatValue(
                    value = it,
                    formatMode = numberFormatMode,
                    decimals = 8,
                    fixedDecimals = false,
                    maxDenominator = 64,
                    maxError = 1e-4,
                )
            }
            .getOrDefault("…")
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
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Compact Navigation Header with RAD | DEG segmented pill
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
                                modifier = Modifier.testTag("calculator_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = stringResource(R.string.module_calculator_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }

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
                                        .testTag("calculator_angle_${mode.name.lowercase()}")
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

            // Display & Recent Tape Section
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.Bottom,
            ) {
                // Recent History Tape (right-aligned clickable bubbles)
                if (history.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        history.reversed().forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extras.surfaceContainerLowest,
                                modifier = Modifier
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.Button) { onSelectHistoryExpression(entry.expression) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text(
                                        text = formatMathAnnotatedString(entry.expression),
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    val renderedResult = if (!entry.isError && entry.numericValue != null) {
                                        ExpressionEngine.formatValue(
                                            value = entry.numericValue,
                                            formatMode = numberFormatMode,
                                            decimals = 8,
                                            fixedDecimals = false,
                                            maxDenominator = 64,
                                            maxError = 1e-4,
                                        )
                                    } else {
                                        entry.resultText
                                    }
                                    Text(
                                        text = "= $renderedResult",
                                        style = MonoSmallStyle,
                                        color = if (entry.isError) colorScheme.error else colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                // Active Expression & Live Preview Card
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = extras.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Safe AST Engine",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val ansDisplay = ExpressionEngine.formatValue(
                                    value = lastAnswer,
                                    formatMode = numberFormatMode,
                                    decimals = 4,
                                    fixedDecimals = false,
                                    maxDenominator = 64,
                                    maxError = 1e-4,
                                )
                                Text(
                                    text = "ANS = $ansDisplay",
                                    style = MonoSmallStyle,
                                    color = colorScheme.primary,
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = extras.surfaceContainer,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button) { onAppendToken("x") }
                                        .testTag("calc_key_x"),
                                ) {
                                    Text(
                                        text = "x",
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colorScheme.primaryContainer.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button, onClick = onPlotExpression)
                                        .testTag("calculator_plot_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ShowChart,
                                            contentDescription = null,
                                            tint = colorScheme.primary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "Plot",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colorScheme.primary,
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (expression.isEmpty()) formatMathAnnotatedString("0") else formatMathAnnotatedString(expression),
                            style = MonoMediumStyle.copy(fontSize = MaterialTheme.typography.headlineMedium.fontSize),
                            color = colorScheme.onSurface,
                            textAlign = TextAlign.End,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("calculator_display_expression"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NumberFormatToggle(
                                mode = numberFormatMode,
                                onModeChange = onNumberFormatChange,
                                testTagPrefix = "calc_format",
                            )
                            Text(
                                text = "= $livePreview",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = MonoMediumStyle.fontFamily,
                                ),
                                color = colorScheme.primary,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 8.dp)
                                    .testTag("calculator_preview_result"),
                            )
                        }
                    }
                }
            }

            // Tactile Scientific Keypad Sheet
            Surface(
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                color = extras.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        color = colorScheme.outlineVariant,
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Row 1: 5-column trig & log functions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf("sin" to "sin(", "cos" to "cos(", "tan" to "tan(", "ln" to "ln(", "log" to "log(").forEach { (label, tok) ->
                            CalcSmallKey(
                                label = label,
                                modifier = Modifier.weight(1f),
                                testTag = "calc_key_$label",
                                onClick = { onAppendToken(tok) },
                            )
                        }
                    }

                    // Row 2: 6-column grouping, power, root & constants
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(
                            "(" to "(",
                            ")" to ")",
                            "xʸ" to "^",
                            "√" to "sqrt(",
                            "π" to "pi",
                            "e" to "e",
                        ).forEach { (label, tok) ->
                            CalcSmallKey(
                                label = label,
                                modifier = Modifier.weight(1f),
                                testTag = "calc_key_${label.lowercase()}",
                                onClick = { onAppendToken(tok) },
                            )
                        }
                    }

                    Spacer(Modifier.height(2.dp))

                    // Main 4-Column Numeric & Operator Pad
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalcPadKey(
                            label = "AC",
                            bg = extras.surfaceContainerHigh,
                            fg = colorScheme.tertiary,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_AC",
                            onClick = onClear,
                        )
                        CalcIconPadKey(
                            bg = extras.surfaceContainerHigh,
                            fg = colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            testTag = "calculator_backspace_button",
                            onClick = onBackspace,
                        )
                        CalcPadKey(
                            label = "ANS",
                            bg = extras.surfaceContainerHigh,
                            fg = colorScheme.primary,
                            isMonoSmall = true,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_ans",
                            onClick = { onAppendToken("ans") },
                        )
                        CalcPadKey(
                            label = "÷",
                            bg = colorScheme.secondaryContainer,
                            fg = colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_div",
                            onClick = { onAppendToken("/") },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("7", "8", "9").forEach { d ->
                            CalcPadKey(
                                label = d,
                                bg = extras.surfaceContainerLowest,
                                fg = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                testTag = "calc_key_$d",
                                onClick = { onAppendToken(d) },
                            )
                        }
                        CalcPadKey(
                            label = "×",
                            bg = colorScheme.secondaryContainer,
                            fg = colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_*",
                            onClick = { onAppendToken("*") },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("4", "5", "6").forEach { d ->
                            CalcPadKey(
                                label = d,
                                bg = extras.surfaceContainerLowest,
                                fg = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                testTag = "calc_key_$d",
                                onClick = { onAppendToken(d) },
                            )
                        }
                        CalcPadKey(
                            label = "−",
                            bg = colorScheme.secondaryContainer,
                            fg = colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_-",
                            onClick = { onAppendToken("-") },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("1", "2", "3").forEach { d ->
                            CalcPadKey(
                                label = d,
                                bg = extras.surfaceContainerLowest,
                                fg = colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                testTag = "calc_key_$d",
                                onClick = { onAppendToken(d) },
                            )
                        }
                        CalcPadKey(
                            label = "+",
                            bg = colorScheme.secondaryContainer,
                            fg = colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_+",
                            onClick = { onAppendToken("+") },
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CalcPadKey(
                            label = "0",
                            bg = extras.surfaceContainerLowest,
                            fg = colorScheme.onSurface,
                            modifier = Modifier.weight(2f),
                            testTag = "calc_key_0",
                            onClick = { onAppendToken("0") },
                        )
                        CalcPadKey(
                            label = ".",
                            bg = extras.surfaceContainerLowest,
                            fg = colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_.",
                            onClick = { onAppendToken(".") },
                        )
                        CalcPadKey(
                            label = "=",
                            bg = colorScheme.primary,
                            fg = colorScheme.onPrimary,
                            hasBorder = false,
                            modifier = Modifier.weight(1f),
                            testTag = "calc_key_=",
                            onClick = onEvaluate,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalcSmallKey(
    label: String,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = extras.surfaceContainer,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(48.dp)
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MonoSmallStyle,
                color = colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CalcPadKey(
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    isMonoSmall: Boolean = false,
    hasBorder: Boolean = true,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
            .height(48.dp)
            .then(
                if (hasBorder) Modifier.border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                else Modifier,
            )
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = if (isMonoSmall) MonoSmallStyle else MaterialTheme.typography.headlineMedium,
                color = fg,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CalcIconPadKey(
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bg,
        modifier = modifier
            .height(48.dp)
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                tint = fg,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
