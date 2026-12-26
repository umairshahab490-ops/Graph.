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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.CalculatorHistoryEntry
import com.example.math.ExpressionEngine
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoMediumStyle
import com.example.ui.theme.MonoSmallStyle

@Composable
fun CalculatorScreen(
    expression: String,
    angleMode: AngleMode,
    lastAnswer: Double,
    history: List<CalculatorHistoryEntry>,
    onBack: () -> Unit,
    onToggleAngleMode: () -> Unit,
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

    val livePreview = remember(expression, angleMode, lastAnswer) {
        if (expression.isBlank()) ""
        else ExpressionEngine.evaluateScalar(expression, angleMode, lastAnswer)
            .map { ExpressionEngine.formatNumber(it, 8) }
            .getOrDefault("—")
    }

    val keypadRows = remember {
        listOf(
            listOf("sin(", "cos(", "tan(", "ln(", "sqrt("),
            listOf("(", ")", "^", "pi", "e"),
            listOf("7", "8", "9", "/", "AC"),
            listOf("4", "5", "6", "*", "x"),
            listOf("1", "2", "3", "-", "abs("),
            listOf("0", ".", "ans", "+", "="),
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
                .widthIn(max = 560.dp)
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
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
                        modifier = Modifier.testTag("calculator_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back),
                            tint = colorScheme.onSurface,
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.module_calculator_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface,
                        )
                        Text(
                            text = "Safe recursive-descent engine",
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
                        .clickable(onClick = onToggleAngleMode)
                        .testTag("calculator_angle_toggle"),
                ) {
                    Text(
                        text = angleMode.label,
                        style = MonoSmallStyle,
                        color = colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Display Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = extras.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (expression.isEmpty()) "0" else expression,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("calculator_display_expression"),
                        )
                        IconButton(
                            onClick = onBackspace,
                            modifier = Modifier.testTag("calculator_backspace_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                contentDescription = "Backspace",
                                tint = colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (livePreview.isEmpty()) "ans = ${ExpressionEngine.formatNumber(lastAnswer, 6)}" else "= $livePreview",
                            style = MonoMediumStyle,
                            color = colorScheme.primary,
                            modifier = Modifier.testTag("calculator_preview_result"),
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.primaryContainer.copy(alpha = 0.12f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onPlotExpression)
                                .testTag("calculator_plot_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShowChart,
                                    contentDescription = null,
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Plot",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            // Calculation History
            if (history.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = extras.surfaceContainerLowest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 72.dp)
                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(14.dp)),
                ) {
                    Column(
                        modifier = Modifier
                            .verticalScroll(rememberScrollState()),
                    ) {
                        history.forEachIndexed { idx, entry ->
                            if (idx > 0) {
                                HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectHistoryExpression(entry.expression) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = entry.expression,
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "= ${entry.resultText}",
                                    style = MonoMediumStyle,
                                    color = if (entry.isError) colorScheme.error else colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Scientific Keypad
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keypadRows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        row.forEach { key ->
                            val isPrimary = key == "="
                            val isDanger = key == "AC"
                            val isFunction = key.length > 1 && key != "AC" && key != "ans"
                            val bg = when {
                                isPrimary -> colorScheme.primary
                                isDanger -> colorScheme.errorContainer
                                isFunction -> extras.surfaceContainer
                                key in listOf("+", "-", "*", "/", "^") -> colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                else -> extras.surfaceContainerLowest
                            }
                            val fg = when {
                                isPrimary -> colorScheme.onPrimary
                                isDanger -> colorScheme.onErrorContainer
                                else -> colorScheme.onSurface
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .border(
                                        1.dp,
                                        if (isPrimary) colorScheme.primary else colorScheme.outlineVariant.copy(alpha = 0.8f),
                                        RoundedCornerShape(12.dp),
                                    )
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        when (key) {
                                            "AC" -> onClear()
                                            "=" -> onEvaluate()
                                            else -> onAppendToken(key)
                                        }
                                    }
                                    .testTag("calc_key_${key.replace("(", "").replace("/", "div")}"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = key.removeSuffix("("),
                                        style = if (isFunction) MonoSmallStyle else MonoMediumStyle,
                                        color = fg,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
