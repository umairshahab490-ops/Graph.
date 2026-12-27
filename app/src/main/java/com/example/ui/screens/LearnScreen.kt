package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LessonsCatalog
import com.example.math.AngleMode
import com.example.math.GraphViewport
import com.example.math.LessonItem
import com.example.ui.components.MiniGraphPreview
import com.example.ui.components.pinchZoomPan
import com.example.ui.components.transformedAround
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoSmallStyle

@Composable
fun LearnScreen(
    onBack: () -> Unit,
    onOpenLessonInStudio: (LessonItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    var expandedLessonId by remember { mutableStateOf<String?>(null) }

    val workedExampleLesson = remember {
        LessonItem(
            id = "derivatives_extrema",
            category = "CALCULUS",
            title = "Tangent Slope at a Root",
            summary = "Finding f'(x) where f(x) = x² − 2x − 3 crosses zero.",
            keyConcept = "f'(x) = 2x − 2; at x = 3, f(3) = 0 and f'(3) = 4.00.",
            workedExample = "Tangent line y = 4(x − 3) touches f(x) = x² − 2x − 3 cleanly at root x = 3.",
            curves = listOf(
                "x^2 - 2*x - 3" to 0,
                "4*(x - 3)" to 2,
            ),
            xSpan = 8.0,
            ySpan = 12.0,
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
                                modifier = Modifier.testTag("learn_back_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = stringResource(R.string.cd_back),
                                    tint = colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = stringResource(R.string.module_learn_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = colorScheme.onSurface,
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainer,
                        ) {
                            Text(
                                text = "${LessonsCatalog.lessons.size} Modules",
                                style = MaterialTheme.typography.labelSmall,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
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
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                // Worked Example Spotlight
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Worked Example",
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
                            .testTag("learn_worked_example_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Tangent Slope at a Root",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Finding f'(x) where f(x) = x² − 2x − 3 crosses zero.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colorScheme.onSurfaceVariant,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(colorScheme.primaryContainer.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.MenuBook,
                                        contentDescription = null,
                                        tint = colorScheme.primary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            // Mini Illustration Canvas matching Stitch learn_985e8ae9.html
                            val defaultLearnViewport = remember {
                                GraphViewport(centerX = 1.25, centerY = 2.0, xSpan = 7.5, ySpan = 14.0)
                            }
                            var learnViewport by remember { mutableStateOf(defaultLearnViewport) }
                            val isLearnZoomed = learnViewport != defaultLearnViewport
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(128.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extras.surfaceContainerLow)
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pinchZoomPan(
                                            viewport = learnViewport,
                                            onViewportChange = { learnViewport = it },
                                            allowSingleFingerPan = { isLearnZoomed },
                                            onDoubleTap = { tapOffset, w, h ->
                                                learnViewport = if (isLearnZoomed) {
                                                    defaultLearnViewport
                                                } else {
                                                    learnViewport.transformedAround(tapOffset, tapOffset, 2.0f, w, h)
                                                }
                                            },
                                        ),
                                ) {
                                    val w = size.width
                                    val h = size.height
                                    if (w <= 0f || h <= 0f) return@Canvas

                                    // Subtle grid
                                    val gridStroke = 1.dp.toPx()
                                    for (i in 1 until 6) {
                                        val gx = (w / 6f) * i
                                        drawLine(extras.gridLine, Offset(gx, 0f), Offset(gx, h), gridStroke)
                                    }
                                    for (j in 1 until 4) {
                                        val gy = (h / 4f) * j
                                        drawLine(extras.gridLine, Offset(0f, gy), Offset(w, gy), gridStroke)
                                    }

                                    fun toPx(wx: Double, wy: Double): Offset = Offset(
                                        x = (((wx - learnViewport.xMin) / learnViewport.xSpan) * w).toFloat(),
                                        y = (h - ((wy - learnViewport.yMin) / learnViewport.ySpan) * h).toFloat(),
                                    )

                                    // Axes
                                    val origin = toPx(0.0, 0.0)
                                    drawLine(extras.axisLine, Offset(0f, origin.y), Offset(w, origin.y), 1.25.dp.toPx())
                                    drawLine(extras.axisLine, Offset(origin.x, 0f), Offset(origin.x, h), 1.25.dp.toPx())

                                    // Parabola f(x) = x^2 - 2x - 3
                                    val path = Path()
                                    for (i in 0..120) {
                                        val wx = learnViewport.xMin + (i / 120.0) * learnViewport.xSpan
                                        val wy = wx * wx - 2.0 * wx - 3.0
                                        val p = toPx(wx, wy)
                                        if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = colorScheme.primary,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                                    )

                                    // Tangent at x = 3: y = 4(x - 3)
                                    drawLine(
                                        color = colorScheme.tertiary,
                                        start = toPx(1.5, 4.0 * (1.5 - 3.0)),
                                        end = toPx(4.5, 4.0 * (4.5 - 3.0)),
                                        strokeWidth = 2.dp.toPx(),
                                    )

                                    // Root dot at (3, 0)
                                    val rootP = toPx(3.0, 0.0)
                                    drawCircle(extras.surfaceContainerLowest, 6.dp.toPx(), rootP)
                                    drawCircle(colorScheme.tertiary, 4.2.dp.toPx(), rootP)
                                }

                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = extras.surfaceContainerLowest.copy(alpha = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 10.dp, bottom = 8.dp)
                                        .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                                ) {
                                    Text(
                                        text = "x = 3.00 · f'(3) = 4.00",
                                        style = MonoSmallStyle,
                                        color = colorScheme.tertiary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    )
                                }
                            }

                            // Step-by-Step Derivation
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = extras.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                Column {
                                    DerivationRow("1. Factor root", "(x − 3)(x + 1) = 0", colorScheme.onSurface)
                                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                    DerivationRow("2. Differentiate", "f'(x) = 2x − 2", colorScheme.onSurface)
                                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                    DerivationRow("3. Evaluate at x = 3", "f'(3) = 4.00", colorScheme.primary)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = colorScheme.primary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable(role = Role.Button) { onOpenLessonInStudio(workedExampleLesson) }
                                        .testTag("learn_worked_plot_button"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Plot in Studio",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = colorScheme.onPrimary,
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null,
                                            tint = colorScheme.onPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Curriculum Lessons Grouped Inset List
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Curriculum Lessons",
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
                            LessonsCatalog.lessons.forEachIndexed { index, lesson ->
                                if (index > 0) {
                                    HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                                }
                                val isExpanded = expandedLessonId == lesson.id
                                val (icon, tint) = lessonIconAndTint(lesson.id)

                                Column(modifier = Modifier.testTag("lesson_card_${lesson.id}")) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.Button) {
                                                expandedLessonId = if (isExpanded) null else lesson.id
                                            }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(extras.surfaceContainer),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = lesson.title,
                                                    tint = tint,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = lesson.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = lesson.summary,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colorScheme.onSurfaceVariant,
                                                    maxLines = if (isExpanded) 3 else 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        Icon(
                                            imageVector = if (isExpanded) {
                                                Icons.Rounded.KeyboardArrowDown
                                            } else {
                                                Icons.AutoMirrored.Rounded.KeyboardArrowRight
                                            },
                                            contentDescription = if (isExpanded) "Collapse lesson" else "Expand lesson",
                                            tint = colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(extras.surfaceContainerLow.copy(alpha = 0.65f))
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(96.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(extras.surfaceContainerLowest)
                                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(10.dp)),
                                            ) {
                                                MiniGraphPreview(
                                                    curves = lesson.curves,
                                                    viewport = GraphViewport(0.0, 0.0, lesson.xSpan, lesson.ySpan),
                                                    angleMode = AngleMode.RAD,
                                                    strokeWidth = 2.2.dp,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            }
                                            Text(
                                                text = lesson.keyConcept,
                                                style = MonoSmallStyle,
                                                color = colorScheme.onSurface,
                                            )
                                            Text(
                                                text = lesson.workedExample,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = colorScheme.onSurfaceVariant,
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End,
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = colorScheme.primary,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable(role = Role.Button) { onOpenLessonInStudio(lesson) }
                                                        .testTag("lesson_try_${lesson.id}"),
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    ) {
                                                        Text(
                                                            text = if (lesson.openPhysicsLab) {
                                                                "Open Physics Lab"
                                                            } else {
                                                                stringResource(R.string.action_try_in_studio)
                                                            },
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = colorScheme.onPrimary,
                                                        )
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                                            contentDescription = null,
                                                            tint = colorScheme.onPrimary,
                                                            modifier = Modifier.size(16.dp),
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
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DerivationRow(
    step: String,
    formula: String,
    formulaColor: androidx.compose.ui.graphics.Color,
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = step,
            style = MaterialTheme.typography.bodyMedium,
            color = colorScheme.onSurfaceVariant,
        )
        Text(
            text = formula,
            style = MonoSmallStyle,
            color = formulaColor,
        )
    }
}

@Composable
private fun lessonIconAndTint(lessonId: String): Pair<ImageVector, androidx.compose.ui.graphics.Color> {
    val colorScheme = MaterialTheme.colorScheme
    return when (lessonId) {
        "trig_waves" -> Icons.Outlined.Waves to colorScheme.primary
        "derivatives_extrema" -> Icons.AutoMirrored.Rounded.TrendingUp to colorScheme.primary
        "projectile_kinematics" -> Icons.Outlined.RocketLaunch to colorScheme.secondary
        else -> Icons.Outlined.Functions to colorScheme.secondary
    }
}
