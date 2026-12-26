package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.math.NumberFormatMode
import com.example.ui.theme.GraphLabThemeExtras

/**
 * Formats mathematical notation cleanly for Jetpack Compose with real superscripts/subscripts,
 * Unicode operators (`·`, `−`, `√(`, `π`, `≤`, `≥`), and optional physics notation (`θ`, `v₀`).
 */
fun formatMathAnnotatedString(
    raw: String,
    physicsNotation: Boolean = false,
): AnnotatedString {
    val prepared = raw
        .replace("sqrt(", "√(")
        .replace("<=", "≤")
        .replace(">=", "≥")
        .replace("*", "·")
        .replace("-", "−")
        .let {
            if (physicsNotation) {
                it.replace(Regex("\\btheta\\b", RegexOption.IGNORE_CASE), "θ")
                    .replace(Regex("\\bpi\\b", RegexOption.IGNORE_CASE), "π")
            } else {
                it.replace(Regex("\\bpi\\b", RegexOption.IGNORE_CASE), "π")
            }
        }

    return buildAnnotatedString {
        var i = 0
        while (i < prepared.length) {
            if (physicsNotation &&
                (prepared[i] == 'v' || prepared[i] == 'V') &&
                i + 1 < prepared.length &&
                prepared[i + 1] == '0' &&
                (i == 0 || !prepared[i - 1].isLetterOrDigit()) &&
                (i + 2 >= prepared.length || !prepared[i + 2].isLetterOrDigit())
            ) {
                append(prepared[i])
                withStyle(
                    SpanStyle(
                        baselineShift = BaselineShift.Subscript,
                        fontSize = 0.72.em,
                        fontWeight = FontWeight.Medium,
                    )
                ) {
                    append('0')
                }
                i += 2
                continue
            }

            if (prepared[i] == '^' && i + 1 < prepared.length) {
                if (prepared[i + 1] == '(') {
                    val close = prepared.indexOf(')', i + 2)
                    if (close > i + 2) {
                        val expText = prepared.substring(i + 2, close)
                        withStyle(
                            SpanStyle(
                                baselineShift = BaselineShift.Superscript,
                                fontSize = 0.72.em,
                                fontWeight = FontWeight.SemiBold,
                            )
                        ) {
                            append(expText)
                        }
                        i = close + 1
                        continue
                    }
                } else {
                    var end = i + 1
                    while (end < prepared.length && (prepared[end].isLetterOrDigit() || prepared[end] == '.')) {
                        end++
                    }
                    if (end > i + 1) {
                        val expText = prepared.substring(i + 1, end)
                        withStyle(
                            SpanStyle(
                                baselineShift = BaselineShift.Superscript,
                                fontSize = 0.72.em,
                                fontWeight = FontWeight.SemiBold,
                            )
                        ) {
                            append(expText)
                        }
                        i = end
                        continue
                    }
                }
            }

            append(prepared[i])
            i++
        }
    }
}

@Composable
fun NumberFormatToggle(
    mode: NumberFormatMode,
    onModeChange: (NumberFormatMode) -> Unit,
    testTagPrefix: String = "num_format",
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(extras.surfaceContainer)
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
            .padding(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NumberFormatMode.entries.forEach { item ->
            val selected = mode == item
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) extras.surfaceContainerLowest else colorScheme.surface.copy(alpha = 0f))
                    .clickable(role = Role.Button) { onModeChange(item) }
                    .testTag("${testTagPrefix}_${item.name.lowercase()}")
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) colorScheme.onSurface else colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun MathSubSupText(
    base: String,
    script: String,
    isSubscript: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val annotated = buildAnnotatedString {
        append(base)
        withStyle(
            SpanStyle(
                baselineShift = if (isSubscript) BaselineShift.Subscript else BaselineShift.Superscript,
                fontSize = 0.72.em,
                fontWeight = FontWeight.SemiBold,
            )
        ) {
            append(script)
        }
    }
    Text(text = annotated, modifier = modifier)
}
