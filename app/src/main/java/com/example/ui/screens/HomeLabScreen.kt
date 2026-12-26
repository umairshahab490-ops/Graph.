package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.Splitscreen
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.math.AngleMode
import com.example.math.GraphViewport
import com.example.math.PlotCurve
import com.example.math.ThemeMode
import com.example.ui.components.MiniGraphPreview
import com.example.ui.theme.GraphLabThemeExtras
import com.example.ui.theme.MonoSmallStyle

@Composable
fun HomeLabScreen(
    angleMode: AngleMode,
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    activeCurves: List<PlotCurve>,
    savedProjectsCount: Int,
    onToggleAngleMode: () -> Unit,
    onCycleThemeMode: () -> Unit,
    onOpenStudio: () -> Unit,
    onOpenScanner: () -> Unit,
    onOpenPreset: (String) -> Unit,
    onOpen3DStudio: () -> Unit,
    onOpenUnifiedStudio: () -> Unit,
    onOpenPhysicsLab: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenLearn: () -> Unit,
    onOpenProjects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors
    val primaryPreviewCurve = activeCurves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
        ?: PlotCurve("preview", "f(x)", "sin(x)", 0, true)

    val previewViewport = remember(primaryPreviewCurve.expression) {
        when (primaryPreviewCurve.expression.trim()) {
            "x^2" -> GraphViewport(centerX = 0.0, centerY = 3.0, xSpan = 6.0, ySpan = 8.0)
            "1/x" -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 6.0, ySpan = 6.0)
            else -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 12.566, ySpan = 2.94)
        }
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
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            // Large Title Header (matching Stitch Academic_Graph_Lab___Home.html)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.brand_eyebrow),
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.primary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val themeIcon = when (themeMode) {
                            ThemeMode.LIGHT -> Icons.Outlined.LightMode
                            ThemeMode.DARK -> Icons.Outlined.DarkMode
                            ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                        }
                        val themeLabel = when (themeMode) {
                            ThemeMode.SYSTEM -> stringResource(R.string.theme_auto)
                            ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                            ThemeMode.DARK -> stringResource(R.string.theme_dark)
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = extras.surfaceContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onCycleThemeMode)
                                .testTag("home_theme_mode_toggle"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = stringResource(R.string.cd_toggle_theme),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = themeLabel,
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = colorScheme.surface.copy(alpha = 0f),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(role = Role.Button, onClick = onToggleAngleMode)
                                .testTag("home_angle_mode_toggle"),
                        ) {
                            Text(
                                text = if (angleMode == AngleMode.RAD) {
                                    stringResource(R.string.version_rad)
                                } else {
                                    stringResource(R.string.version_deg)
                                },
                                style = MonoSmallStyle,
                                color = colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.home_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }

            // Active Spotlight: 2D Graph Studio
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.section_active_workspace),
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
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("home_spotlight_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        // Card Header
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
                                    text = stringResource(R.string.studio_title),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = colorScheme.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.studio_subtitle),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(colorScheme.primaryContainer.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShowChart,
                                    contentDescription = stringResource(R.string.cd_studio_icon),
                                    tint = colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }

                        // Crisp Vector Preview
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(112.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(extras.surfaceContainerLow)
                                .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onOpenStudio),
                        ) {
                            MiniGraphPreview(
                                curves = listOf(primaryPreviewCurve.expression to primaryPreviewCurve.colorIndex),
                                viewport = previewViewport,
                                angleMode = AngleMode.RAD,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = extras.surfaceContainerLowest.copy(alpha = 0.92f),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 10.dp, bottom = 8.dp)
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                            ) {
                                Text(
                                    text = "${primaryPreviewCurve.label} = ${primaryPreviewCurve.expression}",
                                    style = MonoSmallStyle,
                                    color = colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }

                        // Footer: Preset chips + Scan & Open buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                PresetChip(
                                    label = "x²",
                                    onClick = { onOpenPreset("x^2") },
                                    testTag = "preset_chip_x2",
                                )
                                PresetChip(
                                    label = "1/x",
                                    onClick = { onOpenPreset("1/x") },
                                    testTag = "preset_chip_reciprocal",
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                HomeScanButton(
                                    onClick = onOpenScanner,
                                    modifier = Modifier.testTag("home_scan_button"),
                                )
                                OpenStudioButton(
                                    onClick = onOpenStudio,
                                    modifier = Modifier.testTag("open_studio_button"),
                                )
                            }
                        }
                    }
                }
            }

            // Grouped Inset List: Lab Modules (faithfully matching Stitch list styling, all interactive!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.section_lab_modules),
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
                        ModuleRow(
                            icon = Icons.Outlined.ViewInAr,
                            title = stringResource(R.string.module_3d_title),
                            subtitle = stringResource(R.string.module_3d_subtitle),
                            badge = "3D",
                            accented = true,
                            onClick = onOpen3DStudio,
                            testTag = "module_row_3d",
                        )
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                        ModuleRow(
                            icon = Icons.Outlined.Splitscreen,
                            title = stringResource(R.string.module_unified_title),
                            subtitle = stringResource(R.string.module_unified_subtitle),
                            badge = "Split",
                            accented = true,
                            onClick = onOpenUnifiedStudio,
                            testTag = "module_row_unified",
                        )
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                        ModuleRow(
                            icon = Icons.Outlined.Science,
                            title = stringResource(R.string.module_physics_title),
                            subtitle = stringResource(R.string.module_physics_subtitle),
                            badge = "Mechanics",
                            onClick = onOpenPhysicsLab,
                            testTag = "module_row_physics",
                        )
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                        ModuleRow(
                            icon = Icons.Outlined.Calculate,
                            title = stringResource(R.string.module_calculator_title),
                            subtitle = stringResource(R.string.module_calculator_subtitle),
                            badge = angleMode.label,
                            onClick = onOpenCalculator,
                            testTag = "module_row_calculator",
                        )
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                        ModuleRow(
                            icon = Icons.Outlined.MenuBook,
                            title = stringResource(R.string.module_learn_title),
                            subtitle = stringResource(R.string.module_learn_subtitle),
                            badge = "4 Modules",
                            onClick = onOpenLearn,
                            testTag = "module_row_learn",
                        )
                        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                        ModuleRow(
                            icon = Icons.Outlined.FolderOpen,
                            title = stringResource(R.string.module_projects_title),
                            subtitle = stringResource(R.string.module_projects_subtitle),
                            badge = if (savedProjectsCount == 1) "1 Saved" else "$savedProjectsCount Saved",
                            onClick = onOpenProjects,
                            testTag = "module_row_projects",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetChip(
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .background(extras.surfaceContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MonoSmallStyle,
            color = colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun HomeScanButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = extras.surfaceContainer,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(999.dp))
            .clip(RoundedCornerShape(999.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.PhotoCamera,
                contentDescription = stringResource(R.string.cd_scan_equation),
                tint = colorScheme.onSurface,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = stringResource(R.string.action_scan),
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun OpenStudioButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colorScheme = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "open_studio_scale",
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colorScheme.primary,
        modifier = modifier
            .scale(scale)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(999.dp))
            .clickable(
                role = Role.Button,
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = colorScheme.onPrimary),
                onClick = onClick,
            ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = stringResource(R.string.action_open_short),
                style = MaterialTheme.typography.labelLarge,
                color = colorScheme.onPrimary,
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.cd_open_studio),
                tint = colorScheme.onPrimary,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun ModuleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    accented: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val extras = GraphLabThemeExtras.colors
    val colorScheme = MaterialTheme.colorScheme

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 16.dp, vertical = 12.dp),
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
                    contentDescription = title,
                    tint = if (accented) colorScheme.primary else colorScheme.secondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (accented) colorScheme.primaryContainer.copy(alpha = 0.14f) else extras.surfaceContainer,
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = if (accented) colorScheme.primary else colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
    }
}
