package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LessonsCatalog
import com.example.math.AngleMode
import com.example.math.GraphViewport
import com.example.math.LessonItem
import com.example.ui.components.MiniGraphPreview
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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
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
                Column {
                    Text(
                        text = stringResource(R.string.module_learn_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colorScheme.onSurface,
                    )
                    Text(
                        text = "Interactive lessons & worked examples",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant,
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(LessonsCatalog.lessons, key = { it.id }) { lesson ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = extras.surfaceContainerLowest,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                            .testTag("lesson_card_${lesson.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = lesson.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = colorScheme.primary,
                            )
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = colorScheme.onSurface,
                            )
                            Text(
                                text = lesson.summary,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colorScheme.onSurfaceVariant,
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(extras.surfaceContainerLow)
                                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
                            ) {
                                MiniGraphPreview(
                                    curves = lesson.curves,
                                    viewport = GraphViewport(0.0, 0.0, lesson.xSpan, lesson.ySpan),
                                    angleMode = AngleMode.RAD,
                                    strokeWidth = 2.2.dp,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = extras.surfaceContainerLow,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Key Concept",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.secondary,
                                    )
                                    Text(
                                        text = lesson.keyConcept,
                                        style = MonoSmallStyle,
                                        color = colorScheme.onSurface,
                                    )
                                }
                            }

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
                                        .clickable { onOpenLessonInStudio(lesson) }
                                        .testTag("lesson_try_${lesson.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.action_try_in_studio),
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
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }
}
