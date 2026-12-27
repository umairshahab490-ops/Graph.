package com.example.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.math.AppTab
import com.example.math.ScannerTarget
import com.example.math.SubRoute
import com.example.ui.components.EquationScannerOverlay
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.GraphEditorKeypadScreen
import com.example.ui.screens.GraphStudioScreen
import com.example.ui.screens.HomeLabScreen
import com.example.ui.screens.InspectionDetailScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.PhysicsLabScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.UnifiedGraphStudioScreen
import com.example.ui.theme.GraphLabThemeExtras
import java.io.File

@Composable
fun GraphLabApp(
    viewModel: GraphLabViewModel,
    isDarkTheme: Boolean,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val projects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(state.statusBanner) {
        val message = state.statusBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearBanner()
    }

    if (state.subRoute == SubRoute.NONE && state.activeTab != AppTab.LAB) {
        BackHandler { viewModel.selectTab(AppTab.LAB) }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp
        val colorScheme = MaterialTheme.colorScheme
        val extras = GraphLabThemeExtras.colors

        val mainContent: @Composable (Modifier) -> Unit = { contentMod ->
            AnimatedContent(
                targetState = state.activeTab to state.subRoute,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = contentMod,
                label = "screen_transition",
            ) { (tab, subRoute) ->
                when (subRoute) {
                    SubRoute.PHYSICS_LAB -> PhysicsLabScreen(
                        numberFormatMode = state.numberFormatMode,
                        onNumberFormatChange = viewModel::setNumberFormatMode,
                        onBack = viewModel::navigateBack,
                    )
                    SubRoute.CALCULATOR -> CalculatorScreen(
                        expression = state.calculatorExpression,
                        angleMode = state.angleMode,
                        numberFormatMode = state.numberFormatMode,
                        lastAnswer = state.lastAnswer,
                        history = state.calculatorHistory,
                        onBack = viewModel::navigateBack,
                        onToggleAngleMode = viewModel::toggleAngleMode,
                        onNumberFormatChange = viewModel::setNumberFormatMode,
                        onAppendToken = viewModel::appendCalculatorToken,
                        onBackspace = viewModel::backspaceCalculator,
                        onClear = viewModel::clearCalculator,
                        onEvaluate = viewModel::evaluateCalculator,
                        onSelectHistoryExpression = viewModel::updateCalculatorExpression,
                        onPlotExpression = viewModel::plotCalculatorExpression,
                    )
                    SubRoute.LEARN -> LearnScreen(
                        onBack = viewModel::navigateBack,
                        onOpenLessonInStudio = viewModel::openLessonInStudio,
                    )
                    SubRoute.INSPECTION_DETAIL -> InspectionDetailScreen(
                        curves = state.curves,
                        selectedCurveId = state.selectedCurveId,
                        viewport = state.viewport,
                        angleMode = state.angleMode,
                        numberFormatMode = state.numberFormatMode,
                        traceX = state.traceX,
                        paramA = state.paramA,
                        paramB = state.paramB,
                        onBack = viewModel::navigateBack,
                        onToggleAngleMode = viewModel::toggleAngleMode,
                        onNumberFormatChange = viewModel::setNumberFormatMode,
                        onTraceXChange = viewModel::setTraceX,
                    )
                    SubRoute.GRAPH_EDITOR_KEYPAD -> GraphEditorKeypadScreen(
                        curves = state.curves,
                        viewport = state.viewport,
                        angleMode = state.angleMode,
                        numberFormatMode = state.numberFormatMode,
                        showGrid = state.showGrid,
                        traceEnabled = state.traceEnabled,
                        traceX = state.traceX,
                        selectedCurveId = state.selectedCurveId,
                        paramA = state.paramA,
                        paramB = state.paramB,
                        canUndo = state.canUndo,
                        canRedo = state.canRedo,
                        dimMode = state.editorDimMode,
                        style3D = state.editor3DStyle,
                        azimuth3D = state.editorAzimuth,
                        elevation3D = state.editorElevation,
                        zoom3D = state.editorZoom3D,
                        onBack = viewModel::navigateBack,
                        onOpenProjects = { viewModel.selectTab(AppTab.PROJECTS) },
                        onSaveProject = viewModel::saveCurrentProject,
                        onOpenInspection = { viewModel.openSubRoute(SubRoute.INSPECTION_DETAIL) },
                        onToggleAngleMode = viewModel::toggleAngleMode,
                        onViewportChange = viewModel::updateViewport,
                        onTraceXChange = viewModel::setTraceX,
                        onClearTrace = viewModel::clearTrace,
                        onZoomIn = { viewModel.zoomViewport(0.75) },
                        onZoomOut = { viewModel.zoomViewport(1.333) },
                        onResetView = viewModel::resetViewport,
                        onSelectCurve = viewModel::selectCurve,
                        onUpdateCurveExpression = viewModel::updateCurveExpression,
                        onToggleCurveVisibility = viewModel::toggleCurveVisibility,
                        onAddCurve = { viewModel.addCurve() },
                        onRemoveCurve = viewModel::removeCurve,
                        onUndo = viewModel::undoCurveEdit,
                        onRedo = viewModel::redoCurveEdit,
                        onDimModeChange = viewModel::setEditorDimMode,
                        onStyle3DChange = viewModel::setEditor3DStyle,
                        onOrbitChange3D = viewModel::setEditorOrbit,
                        onZoomChange3D = viewModel::setEditorZoom3D,
                        onLoad3DSample = viewModel::loadEditor3DSample,
                        onResetCamera3D = viewModel::resetEditorCamera3D,
                    )
                    SubRoute.GRAPH_3D,
                    SubRoute.UNIFIED_GRAPH_3D -> UnifiedGraphStudioScreen(
                        expression = state.unifiedExpression,
                        viewMode = state.unifiedViewMode,
                        viewport2D = state.unifiedViewport2D,
                        angleMode = state.angleMode,
                        numberFormatMode = state.numberFormatMode,
                        sliceY = state.unifiedSliceY,
                        paramA = state.unifiedParamA,
                        paramB = state.unifiedParamB,
                        traceX = state.unifiedTraceX,
                        azimuthDeg = state.unifiedAzimuth,
                        elevationDeg = state.unifiedElevation,
                        zoom3D = state.unifiedZoom3D,
                        isWireframe = state.unifiedWireframe,
                        onBack = viewModel::navigateBack,
                        onViewModeChange = viewModel::setUnifiedViewMode,
                        onExpressionChange = viewModel::updateUnifiedExpression,
                        onNumberFormatChange = viewModel::setNumberFormatMode,
                        onSliceYChange = viewModel::setUnifiedSliceY,
                        onParamAChange = viewModel::setUnifiedParamA,
                        onTraceXChange = viewModel::setUnifiedTraceX,
                        onViewport2DChange = viewModel::updateUnifiedViewport2D,
                        onOrbitChange = viewModel::setUnifiedOrbit,
                        onZoom3DChange = viewModel::setUnifiedZoom3D,
                        onToggleWireframe = viewModel::toggleUnifiedWireframe,
                        onResetAll = viewModel::resetUnifiedViews,
                    )
                    SubRoute.NONE -> when (tab) {
                        AppTab.LAB -> HomeLabScreen(
                            angleMode = state.angleMode,
                            themeMode = state.themeMode,
                            isDarkTheme = isDarkTheme,
                            activeCurves = state.curves,
                            savedProjectsCount = projects.size,
                            onToggleAngleMode = viewModel::toggleAngleMode,
                            onCycleThemeMode = { viewModel.cycleThemeMode(isDarkTheme) },
                            onOpenStudio = { viewModel.selectTab(AppTab.GRAPH) },
                            onOpenScanner = { viewModel.openScanner(ScannerTarget.HOME_TO_STUDIO) },
                            onOpenPreset = viewModel::openPresetInStudio,
                            onOpen3DStudio = { viewModel.openSubRoute(SubRoute.GRAPH_3D) },
                            onOpenUnifiedStudio = { viewModel.openSubRoute(SubRoute.UNIFIED_GRAPH_3D) },
                            onOpenPhysicsLab = { viewModel.openSubRoute(SubRoute.PHYSICS_LAB) },
                            onOpenCalculator = { viewModel.openSubRoute(SubRoute.CALCULATOR) },
                            onOpenLearn = { viewModel.openSubRoute(SubRoute.LEARN) },
                            onOpenProjects = { viewModel.selectTab(AppTab.PROJECTS) },
                        )
                        AppTab.GRAPH -> GraphStudioScreen(
                            curves = state.curves,
                            viewport = state.viewport,
                            angleMode = state.angleMode,
                            numberFormatMode = state.numberFormatMode,
                            themeMode = state.themeMode,
                            isDarkTheme = isDarkTheme,
                            showGrid = state.showGrid,
                            traceEnabled = state.traceEnabled,
                            traceX = state.traceX,
                            selectedCurveId = state.selectedCurveId,
                            paramA = state.paramA,
                            paramB = state.paramB,
                            paramAAnimating = state.paramAAnimating,
                            paramBAnimating = state.paramBAnimating,
                            analysisResult = state.analysisResult,
                            isAnalyzing = state.isAnalyzing,
                            exportJobState = state.exportJobState,
                            onToggleAngleMode = viewModel::toggleAngleMode,
                            onNumberFormatChange = viewModel::setNumberFormatMode,
                            onCycleThemeMode = { viewModel.cycleThemeMode(isDarkTheme) },
                            onToggleGrid = viewModel::toggleGrid,
                            onToggleTrace = viewModel::toggleTrace,
                            onClearTrace = viewModel::clearTrace,
                            onViewportChange = viewModel::updateViewport,
                            onZoomIn = { viewModel.zoomViewport(0.75) },
                            onZoomOut = { viewModel.zoomViewport(1.333) },
                            onResetView = viewModel::resetViewport,
                            onTraceXChange = viewModel::setTraceX,
                            onSelectCurve = viewModel::selectCurve,
                            onUpdateCurveExpression = viewModel::updateCurveExpression,
                            onToggleCurveVisibility = viewModel::toggleCurveVisibility,
                            onCycleCurveColor = viewModel::cycleCurveColor,
                            onAddCurve = { viewModel.addCurve() },
                            onRemoveCurve = viewModel::removeCurve,
                            onAppendToken = viewModel::appendTokenToSelectedCurve,
                            onParamAChange = viewModel::setParamA,
                            onParamBChange = viewModel::setParamB,
                            onToggleParamAAnimation = viewModel::toggleParamAAnimation,
                            onToggleParamBAnimation = viewModel::toggleParamBAnimation,
                            onOpenInspection = { viewModel.openSubRoute(SubRoute.INSPECTION_DETAIL) },
                            onOpenKeypad = { viewModel.openSubRoute(SubRoute.GRAPH_EDITOR_KEYPAD) },
                            onOpenScanner = { viewModel.openScanner(ScannerTarget.ACTIVE_STUDIO_CURVE) },
                            onSaveProject = viewModel::saveCurrentProject,
                            onAnalyzeCurve = viewModel::analyzeSelectedCurve,
                            onStartExport = { format ->
                                viewModel.startBackgroundExport(format, isDarkTheme)
                            },
                            onShareExportedFile = { filePath, mimeType ->
                                val file = File(filePath)
                                if (file.exists()) {
                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = mimeType
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share Graph Export")
                                    )
                                }
                            },
                            onDismissExport = viewModel::dismissExportResult,
                        )
                        AppTab.PROJECTS -> ProjectsScreen(
                            projects = projects,
                            selectedCategory = state.selectedProjectCategory,
                            onSelectCategory = viewModel::selectProjectCategory,
                            onOpenProject = viewModel::openProject,
                            onDuplicateProject = viewModel::duplicateProject,
                            onDeleteProject = viewModel::deleteProject,
                            onNewGraph = viewModel::startNewGraph,
                        )
                    }
                }
            }
        }

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colorScheme.background)
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = extras.surfaceContainerLowest,
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    AppTab.entries.forEach { tab ->
                        val selected = state.activeTab == tab && state.subRoute == SubRoute.NONE
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = tabIcon(tab, selected),
                                    contentDescription = tab.label,
                                )
                            },
                            label = { Text(tabLabel(tab)) },
                            modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}"),
                        )
                    }
                }
                VerticalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
                Scaffold(
                    containerColor = colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    modifier = Modifier.weight(1f),
                ) { innerPadding ->
                    mainContent(Modifier.fillMaxSize().padding(innerPadding))
                }
            }
        } else {
            Scaffold(
                containerColor = colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (state.subRoute == SubRoute.NONE) {
                        GraphLabBottomTabBar(
                            activeTab = state.activeTab,
                            isSubRouteOpen = false,
                            onSelectTab = viewModel::selectTab,
                        )
                    }
                },
            ) { innerPadding ->
                mainContent(Modifier.fillMaxSize().padding(innerPadding))
            }
        }

        AnimatedVisibility(
            visible = state.scanner.isOpen,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            EquationScannerOverlay(
                scannerState = state.scanner,
                onClose = viewModel::closeScanner,
                onToggleFlash = viewModel::toggleScannerFlash,
                onRetake = viewModel::retakeScan,
                onLiveHintChange = viewModel::setScannerLiveHint,
                onScanSample = viewModel::scanFromSample,
                onCaptureBitmap = viewModel::scanFromBitmap,
                onPickPhotoUri = viewModel::scanFromUri,
                onSelectCandidate = viewModel::selectScannedCandidate,
                onUpdateEditedExpression = viewModel::updateScannedExpression,
                onApplyEquation = viewModel::applyScannedEquation,
                onOpenIn3D = viewModel::openScannedIn3DStudio,
            )
        }
    }
}

@Composable
private fun GraphLabBottomTabBar(
    activeTab: AppTab,
    isSubRouteOpen: Boolean,
    onSelectTab: (AppTab) -> Unit,
) {
    val colorScheme = MaterialTheme.colorScheme
    val extras = GraphLabThemeExtras.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(extras.surfaceContainerLowest)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppTab.entries.forEach { tab ->
                val selected = activeTab == tab && !isSubRouteOpen
                val tint = if (selected) colorScheme.primary else colorScheme.onSurfaceVariant
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelectTab(tab) })
                        .testTag("bottom_tab_${tab.name.lowercase()}")
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = tabIcon(tab, selected),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tabLabel(tab),
                            style = MaterialTheme.typography.labelSmall,
                            color = tint,
                        )
                    }
                }
            }
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.LAB -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
    AppTab.GRAPH -> if (selected) Icons.Filled.ShowChart else Icons.Outlined.ShowChart
    AppTab.PROJECTS -> if (selected) Icons.Filled.Folder else Icons.Outlined.Folder
}

@Composable
private fun tabLabel(tab: AppTab): String = when (tab) {
    AppTab.LAB -> stringResource(R.string.tab_lab)
    AppTab.GRAPH -> stringResource(R.string.tab_graph)
    AppTab.PROJECTS -> stringResource(R.string.tab_projects)
}
