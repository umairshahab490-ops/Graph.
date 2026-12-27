package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.background.EquationOcrProcessor
import com.example.background.GraphExportWorker
import com.example.background.ProjectAnalysisWorker
import com.example.data.GraphLabDatabase
import com.example.data.ProjectRepository
import com.example.data.SavedProjectEntity
import com.example.data.ThemePreferences
import com.example.data.toAngleMode
import com.example.data.toCurvesJson
import com.example.data.toPlotCurves
import com.example.data.toViewport
import com.example.math.AngleMode
import com.example.math.AppTab
import com.example.math.CalculatorHistoryEntry
import com.example.math.CurveAnalysisResult
import com.example.math.EquationScannerEngine
import com.example.math.ExportFormat
import com.example.math.ExportJobState
import com.example.math.ExpressionEngine
import com.example.math.GraphAnalysisEngine
import com.example.math.GraphViewport
import com.example.math.LessonItem
import com.example.math.NumberFormatMode
import com.example.math.PlotCurve
import com.example.math.ProjectCategory
import com.example.math.RelationParseResult
import com.example.math.Render3DStyle
import com.example.math.ScannedEquationCandidate
import com.example.math.ScannerTarget
import com.example.math.SubRoute
import com.example.math.ThemeMode
import com.example.math.ViewDimensionMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class ScannerUiState(
    val isOpen: Boolean = false,
    val target: ScannerTarget = ScannerTarget.HOME_TO_STUDIO,
    val isProcessing: Boolean = false,
    val processingStep: String = "",
    val progress: Float = 0f,
    val flashEnabled: Boolean = false,
    val liveHintExpression: String? = null,
    val candidates: List<ScannedEquationCandidate> = emptyList(),
    val selectedCandidateIndex: Int = 0,
    val editedExpression: String = "",
    val rawRecognizedText: String = "",
    val errorMessage: String? = null,
    val hasResult: Boolean = false,
) {
    val selectedCandidate: ScannedEquationCandidate?
        get() = candidates.getOrNull(selectedCandidateIndex) ?: candidates.firstOrNull()
}

data class GraphLabUiState(
    val activeTab: AppTab = AppTab.LAB,
    val subRoute: SubRoute = SubRoute.NONE,
    val angleMode: AngleMode = AngleMode.RAD,
    val numberFormatMode: NumberFormatMode = NumberFormatMode.DEC,
    val curves: List<PlotCurve> = listOf(
        PlotCurve(id = "default_1", label = "f(x)", expression = "a*sin(b*x)", colorIndex = 0, isVisible = true),
        PlotCurve(id = "default_2", label = "g(x)", expression = "0.35*x", colorIndex = 1, isVisible = true),
    ),
    val paramA: Double = 1.0,
    val paramB: Double = 1.0,
    val paramAAnimating: Boolean = false,
    val paramBAnimating: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val viewport: GraphViewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 16.0, ySpan = 9.0),
    val showGrid: Boolean = true,
    val traceEnabled: Boolean = true,
    val traceX: Double = 1.5708,
    val selectedCurveId: String = "default_1",
    val selectedProjectCategory: ProjectCategory = ProjectCategory.ALL,
    val calculatorExpression: String = "",
    val lastAnswer: Double = 0.0,
    val calculatorHistory: List<CalculatorHistoryEntry> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val analysisResult: CurveAnalysisResult? = null,
    val isAnalyzing: Boolean = false,
    val exportJobState: ExportJobState = ExportJobState.Idle,
    // Unified 2D + 3D & 3D Graph Studio state
    val unifiedExpression: String = "a*sin(b*x)*cos(y)",
    val unifiedViewMode: ViewDimensionMode = ViewDimensionMode.SPLIT,
    val unifiedViewport2D: GraphViewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 10.0, ySpan = 5.0),
    val unifiedSliceY: Double = 0.0,
    val unifiedParamA: Double = 1.0,
    val unifiedParamB: Double = 1.0,
    val unifiedTraceX: Double = 1.5708,
    val unifiedAzimuth: Float = 38f,
    val unifiedElevation: Float = 24f,
    val unifiedZoom3D: Float = 1.0f,
    val unifiedWireframe: Boolean = false,
    // Editor Keypad 3D toggle state
    val editorDimMode: ViewDimensionMode = ViewDimensionMode.MODE_2D,
    val editor3DStyle: Render3DStyle = Render3DStyle.SHADED,
    val editorAzimuth: Float = 36f,
    val editorElevation: Float = 24f,
    val editorZoom3D: Float = 1.0f,
    // Camera Equation Scanner overlay state
    val scanner: ScannerUiState = ScannerUiState(),
    val statusBanner: String? = null,
)

class GraphLabViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = GraphLabDatabase.getInstance(application).projectDao()
    private val repository = ProjectRepository(dao, application)
    private val themePreferences = ThemePreferences(application)
    private var analysisJob: Job? = null
    private var exportObserverJob: Job? = null
    private var paramAJob: Job? = null
    private var paramBJob: Job? = null
    private var scanJob: Job? = null

    private val undoStack = mutableListOf<List<PlotCurve>>()
    private val redoStack = mutableListOf<List<PlotCurve>>()

    private val _uiState = MutableStateFlow(GraphLabUiState())
    val uiState: StateFlow<GraphLabUiState> = _uiState.asStateFlow()

    val savedProjects: StateFlow<List<SavedProjectEntity>> = repository.allProjects
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    init {
        viewModelScope.launch {
            repository.seedDefaultsIfEmpty()
            val pending = dao.getAllProjectsSnapshot().any { it.analysisSummary.isBlank() }
            if (pending) {
                ProjectAnalysisWorker.enqueueForProject(getApplication())
            }
        }
        viewModelScope.launch {
            themePreferences.themeMode.collect { mode ->
                _uiState.update { it.copy(themeMode = mode) }
            }
        }
    }

    private fun pushUndoSnapshot(currentCurves: List<PlotCurve>) {
        if (undoStack.lastOrNull() == currentCurves) return
        undoStack.add(currentCurves)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun cycleThemeMode(currentlyDark: Boolean) {
        val next = when (_uiState.value.themeMode) {
            ThemeMode.SYSTEM -> if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK
            ThemeMode.LIGHT -> ThemeMode.DARK
            ThemeMode.DARK -> ThemeMode.SYSTEM
        }
        setThemeMode(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab, subRoute = SubRoute.NONE) }
    }

    fun openSubRoute(route: SubRoute) {
        _uiState.update {
            when (route) {
                SubRoute.GRAPH_3D -> it.copy(subRoute = route, unifiedViewMode = ViewDimensionMode.MODE_3D)
                SubRoute.UNIFIED_GRAPH_3D -> it.copy(subRoute = route, unifiedViewMode = ViewDimensionMode.SPLIT)
                else -> it.copy(subRoute = route)
            }
        }
    }

    fun navigateBack() {
        _uiState.update {
            when (it.subRoute) {
                SubRoute.INSPECTION_DETAIL -> it.copy(subRoute = SubRoute.NONE)
                SubRoute.GRAPH_EDITOR_KEYPAD -> it.copy(subRoute = SubRoute.NONE)
                SubRoute.PHYSICS_LAB,
                SubRoute.CALCULATOR,
                SubRoute.LEARN,
                SubRoute.GRAPH_3D,
                SubRoute.UNIFIED_GRAPH_3D -> it.copy(subRoute = SubRoute.NONE)
                SubRoute.NONE -> if (it.activeTab != AppTab.LAB) it.copy(activeTab = AppTab.LAB) else it
            }
        }
    }

    fun setNumberFormatMode(mode: NumberFormatMode) {
        _uiState.update { it.copy(numberFormatMode = mode) }
    }

    fun toggleAngleMode() {
        _uiState.update {
            val next = if (it.angleMode == AngleMode.RAD) AngleMode.DEG else AngleMode.RAD
            val defaultSpanX = if (next == AngleMode.DEG) 360.0 else 16.0
            val nextViewport = if (it.curves.any { c -> c.expression.contains("sin") || c.expression.contains("cos") }) {
                it.viewport.copy(xSpan = defaultSpanX)
            } else {
                it.viewport
            }
            val nextTraceX = if (next == AngleMode.DEG && it.traceX in -7.0..7.0) 90.0
            else if (next == AngleMode.RAD && it.traceX > 15.0) 1.5708
            else it.traceX
            it.copy(angleMode = next, viewport = nextViewport, traceX = nextTraceX)
        }
    }

    fun openPresetInStudio(expression: String) {
        val id = "curve_${UUID.randomUUID().toString().take(6)}"
        val viewport = when (expression) {
            "x^2" -> GraphViewport(centerX = 0.0, centerY = 3.0, xSpan = 8.0, ySpan = 8.0)
            "1/x" -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 8.0, ySpan = 8.0)
            else -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 16.0, ySpan = 9.0)
        }
        pushUndoSnapshot(_uiState.value.curves)
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                curves = listOf(PlotCurve(id = id, label = "f(x)", expression = expression, colorIndex = 0, isVisible = true)),
                selectedCurveId = id,
                viewport = viewport,
                traceX = 1.0,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun updateCurveExpression(curveId: String, newExpression: String) {
        _uiState.update { state ->
            pushUndoSnapshot(state.curves)
            state.copy(
                curves = state.curves.map { curve ->
                    if (curve.id == curveId) curve.copy(expression = newExpression) else curve
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun undoCurveEdit() {
        if (undoStack.isEmpty()) return
        _uiState.update { state ->
            val previous = undoStack.removeAt(undoStack.lastIndex)
            redoStack.add(state.curves)
            val nextSel = if (previous.any { it.id == state.selectedCurveId }) state.selectedCurveId
            else previous.firstOrNull()?.id.orEmpty()
            state.copy(
                curves = previous,
                selectedCurveId = nextSel,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun redoCurveEdit() {
        if (redoStack.isEmpty()) return
        _uiState.update { state ->
            val next = redoStack.removeAt(redoStack.lastIndex)
            undoStack.add(state.curves)
            val nextSel = if (next.any { it.id == state.selectedCurveId }) state.selectedCurveId
            else next.firstOrNull()?.id.orEmpty()
            state.copy(
                curves = next,
                selectedCurveId = nextSel,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun selectCurve(curveId: String) {
        _uiState.update { it.copy(selectedCurveId = curveId) }
    }

    fun toggleCurveVisibility(curveId: String) {
        _uiState.update { state ->
            state.copy(
                curves = state.curves.map { curve ->
                    if (curve.id == curveId) curve.copy(isVisible = !curve.isVisible) else curve
                }
            )
        }
    }

    fun cycleCurveColor(curveId: String) {
        _uiState.update { state ->
            state.copy(
                curves = state.curves.map { curve ->
                    if (curve.id == curveId) curve.copy(colorIndex = (curve.colorIndex + 1) % 6) else curve
                }
            )
        }
    }

    fun addCurve(initialExpression: String = "") {
        _uiState.update { state ->
            pushUndoSnapshot(state.curves)
            val labels = listOf("f", "g", "h", "p", "q", "r")
            val index = state.curves.size
            val label = "${labels.getOrElse(index) { "f${index + 1}" }}(x)"
            val newId = "curve_${UUID.randomUUID().toString().take(6)}"
            val fallbackExpr = initialExpression.ifEmpty {
                when (index % 4) {
                    0 -> "a*sin(b*x)"
                    1 -> "cos(x)"
                    2 -> "0.2*x^2"
                    else -> "exp(-0.2*x)"
                }
            }
            val newCurve = PlotCurve(
                id = newId,
                label = label,
                expression = fallbackExpr,
                colorIndex = index % 6,
                isVisible = true,
            )
            state.copy(
                curves = state.curves + newCurve,
                selectedCurveId = newId,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun removeCurve(curveId: String) {
        _uiState.update { state ->
            pushUndoSnapshot(state.curves)
            if (state.curves.size <= 1) {
                return@update state.copy(
                    curves = listOf(state.curves.first().copy(expression = "")),
                    canUndo = undoStack.isNotEmpty(),
                    canRedo = redoStack.isNotEmpty(),
                )
            }
            val remaining = state.curves.filterNot { it.id == curveId }
            val nextSelected = if (state.selectedCurveId == curveId) remaining.first().id else state.selectedCurveId
            state.copy(
                curves = remaining,
                selectedCurveId = nextSelected,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun appendTokenToSelectedCurve(token: String) {
        _uiState.update { state ->
            val targetId = state.selectedCurveId.ifEmpty { state.curves.firstOrNull()?.id ?: return@update state }
            pushUndoSnapshot(state.curves)
            state.copy(
                curves = state.curves.map { curve ->
                    if (curve.id == targetId) curve.copy(expression = curve.expression + token) else curve
                },
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun setParamA(value: Double) {
        _uiState.update { it.copy(paramA = value.coerceIn(-3.0, 3.0)) }
    }

    fun setParamB(value: Double) {
        _uiState.update { it.copy(paramB = value.coerceIn(0.2, 4.0)) }
    }

    fun toggleParamAAnimation() {
        val willAnimate = !_uiState.value.paramAAnimating
        paramAJob?.cancel()
        _uiState.update { it.copy(paramAAnimating = willAnimate) }
        if (willAnimate) {
            paramAJob = viewModelScope.launch {
                var dir = 1.0
                while (isActive) {
                    delay(32L)
                    val cur = _uiState.value.paramA
                    var next = cur + dir * 0.04
                    if (next >= 3.0) {
                        next = 3.0
                        dir = -1.0
                    } else if (next <= -3.0) {
                        next = -3.0
                        dir = 1.0
                    }
                    _uiState.update { it.copy(paramA = next) }
                }
            }
        }
    }

    fun toggleParamBAnimation() {
        val willAnimate = !_uiState.value.paramBAnimating
        paramBJob?.cancel()
        _uiState.update { it.copy(paramBAnimating = willAnimate) }
        if (willAnimate) {
            paramBJob = viewModelScope.launch {
                var dir = 1.0
                while (isActive) {
                    delay(32L)
                    val cur = _uiState.value.paramB
                    var next = cur + dir * 0.025
                    if (next >= 4.0) {
                        next = 4.0
                        dir = -1.0
                    } else if (next <= 0.2) {
                        next = 0.2
                        dir = 1.0
                    }
                    _uiState.update { it.copy(paramB = next) }
                }
            }
        }
    }

    fun updateViewport(viewport: GraphViewport) {
        _uiState.update {
            it.copy(
                viewport = viewport.copy(
                    xSpan = viewport.xSpan.coerceIn(0.05, 2000.0),
                    ySpan = viewport.ySpan.coerceIn(0.05, 2000.0),
                )
            )
        }
    }

    fun zoomViewport(factor: Double) {
        _uiState.update { state ->
            val v = state.viewport
            state.copy(
                viewport = v.copy(
                    xSpan = (v.xSpan * factor).coerceIn(0.05, 2000.0),
                    ySpan = (v.ySpan * factor).coerceIn(0.05, 2000.0),
                )
            )
        }
    }

    fun resetViewport() {
        _uiState.update { state ->
            val xSpan = if (state.angleMode == AngleMode.DEG) 360.0 else 16.0
            state.copy(
                viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = xSpan, ySpan = 9.0),
                traceX = if (state.angleMode == AngleMode.DEG) 90.0 else 1.5708,
                traceEnabled = true,
            )
        }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleTrace() {
        _uiState.update { it.copy(traceEnabled = !it.traceEnabled) }
    }

    fun clearTrace() {
        _uiState.update { it.copy(traceEnabled = false) }
    }

    fun setTraceX(x: Double) {
        _uiState.update { it.copy(traceX = x, traceEnabled = true) }
    }

    fun selectProjectCategory(category: ProjectCategory) {
        _uiState.update { it.copy(selectedProjectCategory = category) }
    }

    fun analyzeSelectedCurve() {
        val state = _uiState.value
        val target = state.curves.firstOrNull { it.id == state.selectedCurveId }
            ?: state.curves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
            ?: return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true) }
            val result = GraphAnalysisEngine.analyzeCurve(
                curve = target,
                viewport = state.viewport,
                angleMode = state.angleMode,
                paramA = state.paramA,
                paramB = state.paramB,
            )
            _uiState.update { it.copy(analysisResult = result, isAnalyzing = false) }
        }
    }

    fun startBackgroundExport(format: ExportFormat, isDark: Boolean, title: String = "Graph Lab Plot") {
        val state = _uiState.value
        val activeCurves = state.curves.filter { it.isVisible && it.expression.isNotBlank() }
        if (activeCurves.isEmpty()) {
            _uiState.update { it.copy(statusBanner = "Add a valid curve before exporting") }
            return
        }

        val app = getApplication<Application>()
        val request = GraphExportWorker.enqueueExport(
            context = app,
            curvesJson = activeCurves.toCurvesJson(),
            viewport = state.viewport,
            angleMode = state.angleMode,
            format = format,
            isDark = isDark,
            title = title,
            paramA = state.paramA,
            paramB = state.paramB,
        )

        exportObserverJob?.cancel()
        _uiState.update { it.copy(exportJobState = ExportJobState.Running(format)) }

        exportObserverJob = viewModelScope.launch {
            WorkManager.getInstance(app)
                .getWorkInfoByIdFlow(request.id)
                .collect { workInfo ->
                    if (workInfo == null) return@collect
                    when (workInfo.state) {
                        WorkInfo.State.SUCCEEDED -> {
                            val path = workInfo.outputData.getString(GraphExportWorker.KEY_FILE_PATH).orEmpty()
                            val name = workInfo.outputData.getString(GraphExportWorker.KEY_FILE_NAME).orEmpty()
                            val mime = workInfo.outputData.getString(GraphExportWorker.KEY_MIME_TYPE) ?: format.mimeType
                            _uiState.update {
                                it.copy(
                                    exportJobState = ExportJobState.Succeeded(format, path, name, mime),
                                    statusBanner = "Exported $name",
                                )
                            }
                        }
                        WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> {
                            val err = workInfo.outputData.getString(GraphExportWorker.KEY_ERROR) ?: "Export failed"
                            _uiState.update {
                                it.copy(
                                    exportJobState = ExportJobState.Failed(err),
                                    statusBanner = err,
                                )
                            }
                        }
                        else -> Unit
                    }
                }
        }
    }

    fun dismissExportResult() {
        _uiState.update { it.copy(exportJobState = ExportJobState.Idle) }
    }

    fun clearBanner() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    // Saved Projects
    fun saveCurrentProject(title: String, note: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.saveProject(
                title = title,
                note = note,
                curves = state.curves,
                viewport = state.viewport,
                angleMode = state.angleMode,
                paramA = state.paramA,
                paramB = state.paramB,
            )
            _uiState.update { it.copy(statusBanner = "Saved \"$title\"") }
        }
    }

    fun openProject(project: SavedProjectEntity) {
        val curves = project.toPlotCurves().ifEmpty {
            listOf(PlotCurve("default_1", "f(x)", "sin(x)", 0, true))
        }
        pushUndoSnapshot(_uiState.value.curves)
        paramAJob?.cancel()
        paramBJob?.cancel()
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                paramA = project.paramA,
                paramB = project.paramB,
                paramAAnimating = false,
                paramBAnimating = false,
                curves = curves,
                selectedCurveId = curves.first().id,
                viewport = project.toViewport(),
                angleMode = project.toAngleMode(),
                traceX = project.centerX,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBanner = "Loaded \"${project.title}\"",
            )
        }
    }

    fun duplicateProject(project: SavedProjectEntity) {
        viewModelScope.launch {
            repository.duplicateProject(project)
        }
    }

    fun deleteProject(id: Long) {
        viewModelScope.launch {
            repository.deleteProject(id)
        }
    }

    fun startNewGraph() {
        val id = "curve_${UUID.randomUUID().toString().take(6)}"
        pushUndoSnapshot(_uiState.value.curves)
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.GRAPH_EDITOR_KEYPAD,
                curves = listOf(PlotCurve(id = id, label = "f(x)", expression = "", colorIndex = 0, isVisible = true)),
                selectedCurveId = id,
                viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 16.0, ySpan = 9.0),
                traceX = 0.0,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun openLessonInStudio(lesson: LessonItem) {
        if (lesson.openPhysicsLab) {
            _uiState.update {
                it.copy(
                    subRoute = SubRoute.PHYSICS_LAB,
                    statusBanner = "Lesson loaded: ${lesson.title}",
                )
            }
            return
        }
        val labels = listOf("f", "g", "h", "p")
        val curves = lesson.curves.mapIndexed { idx, (expr, colorIdx) ->
            PlotCurve(
                id = "lesson_${lesson.id}_$idx",
                label = "${labels.getOrElse(idx) { "f${idx + 1}" }}(x)",
                expression = expr,
                colorIndex = colorIdx,
                isVisible = true,
            )
        }
        pushUndoSnapshot(_uiState.value.curves)
        paramAJob?.cancel()
        paramBJob?.cancel()
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                paramA = 1.0,
                paramB = 1.0,
                paramAAnimating = false,
                paramBAnimating = false,
                curves = curves,
                selectedCurveId = curves.first().id,
                angleMode = AngleMode.RAD,
                viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = lesson.xSpan, ySpan = lesson.ySpan),
                traceX = if (lesson.id == "derivatives_extrema") 3.0 else 0.0,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                statusBanner = "Lesson loaded: ${lesson.title}",
            )
        }
    }

    // Calculator Actions
    fun updateCalculatorExpression(expr: String) {
        _uiState.update { it.copy(calculatorExpression = expr) }
    }

    fun appendCalculatorToken(token: String) {
        _uiState.update { it.copy(calculatorExpression = it.calculatorExpression + token) }
    }

    fun backspaceCalculator() {
        _uiState.update {
            if (it.calculatorExpression.isEmpty()) it
            else it.copy(calculatorExpression = it.calculatorExpression.dropLast(1))
        }
    }

    fun clearCalculator() {
        _uiState.update { it.copy(calculatorExpression = "") }
    }

    fun evaluateCalculator() {
        val state = _uiState.value
        val raw = state.calculatorExpression.trim()
        if (raw.isEmpty()) return
        val outcome = ExpressionEngine.evaluateScalar(raw, state.angleMode, state.lastAnswer)
        val entry = outcome.fold(
            onSuccess = { value ->
                CalculatorHistoryEntry(
                    id = System.currentTimeMillis(),
                    expression = raw,
                    resultText = ExpressionEngine.formatValue(
                        value = value,
                        formatMode = state.numberFormatMode,
                        decimals = 8,
                        fixedDecimals = false,
                        maxDenominator = 64,
                        maxError = 1e-4,
                    ),
                    isError = false,
                    numericValue = value,
                )
            },
            onFailure = { err ->
                CalculatorHistoryEntry(
                    id = System.currentTimeMillis(),
                    expression = raw,
                    resultText = err.message ?: "Error",
                    isError = true,
                )
            }
        )
        _uiState.update {
            val ans = outcome.getOrDefault(it.lastAnswer)
            val nextInput = if (outcome.isSuccess) {
                ExpressionEngine.toInputString(ans)
            } else {
                it.calculatorExpression
            }
            it.copy(
                lastAnswer = ans,
                calculatorExpression = nextInput,
                calculatorHistory = (listOf(entry) + it.calculatorHistory).take(25),
            )
        }
    }

    fun plotCalculatorExpression() {
        val expr = _uiState.value.calculatorExpression.trim()
        if (expr.isEmpty()) return
        openPresetInStudio(expr)
    }

    // Unified 2D + 3D & 3D Studio Actions
    fun setUnifiedViewMode(mode: ViewDimensionMode) {
        _uiState.update { it.copy(unifiedViewMode = mode) }
    }

    fun updateUnifiedExpression(expr: String) {
        _uiState.update { it.copy(unifiedExpression = expr) }
    }

    fun setUnifiedSliceY(value: Double) {
        _uiState.update { it.copy(unifiedSliceY = value.coerceIn(-3.0, 3.0)) }
    }

    fun setUnifiedParamA(value: Double) {
        _uiState.update { it.copy(unifiedParamA = value.coerceIn(-2.5, 2.5)) }
    }

    fun setUnifiedTraceX(x: Double) {
        _uiState.update { it.copy(unifiedTraceX = x) }
    }

    fun updateUnifiedViewport2D(viewport: GraphViewport) {
        _uiState.update {
            it.copy(
                unifiedViewport2D = viewport.copy(
                    xSpan = viewport.xSpan.coerceIn(0.05, 2000.0),
                    ySpan = viewport.ySpan.coerceIn(0.05, 2000.0),
                )
            )
        }
    }

    fun setUnifiedOrbit(azimuthDeg: Float, elevationDeg: Float) {
        _uiState.update { it.copy(unifiedAzimuth = azimuthDeg, unifiedElevation = elevationDeg) }
    }

    fun setUnifiedZoom3D(zoom: Float) {
        _uiState.update { it.copy(unifiedZoom3D = zoom.coerceIn(0.4f, 3.5f)) }
    }

    fun toggleUnifiedWireframe() {
        _uiState.update { it.copy(unifiedWireframe = !it.unifiedWireframe) }
    }

    fun resetUnifiedViews() {
        _uiState.update {
            it.copy(
                unifiedViewport2D = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 10.0, ySpan = 5.0),
                unifiedTraceX = 1.5708,
                unifiedAzimuth = 38f,
                unifiedElevation = 24f,
                unifiedZoom3D = 1.0f,
            )
        }
    }

    // Editor Keypad 3D Mode Actions
    fun setEditorDimMode(mode: ViewDimensionMode) {
        val resolved = if (mode == ViewDimensionMode.SPLIT) ViewDimensionMode.MODE_2D else mode
        _uiState.update { it.copy(editorDimMode = resolved) }
    }

    fun setEditor3DStyle(style: Render3DStyle) {
        _uiState.update { it.copy(editor3DStyle = style) }
    }

    fun setEditorOrbit(azimuthDeg: Float, elevationDeg: Float) {
        _uiState.update { it.copy(editorAzimuth = azimuthDeg, editorElevation = elevationDeg) }
    }

    fun setEditorZoom3D(zoom: Float) {
        _uiState.update { it.copy(editorZoom3D = zoom.coerceIn(0.4f, 3.5f)) }
    }

    fun loadEditor3DSample() {
        _uiState.update { state ->
            val targetId = state.selectedCurveId.ifEmpty { state.curves.firstOrNull()?.id.orEmpty() }
            pushUndoSnapshot(state.curves)
            state.copy(
                curves = state.curves.map { c ->
                    if (c.id == targetId) c.copy(expression = "z = sin(x)*cos(y)", isVisible = true) else c
                },
                editorDimMode = ViewDimensionMode.MODE_3D,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
            )
        }
    }

    fun resetEditorCamera3D() {
        _uiState.update {
            it.copy(
                editorAzimuth = 36f,
                editorElevation = 24f,
                editorZoom3D = 1.0f,
            )
        }
    }

    // Camera Equation Scanner Actions
    fun openScanner(target: ScannerTarget) {
        scanJob?.cancel()
        _uiState.update {
            it.copy(
                scanner = ScannerUiState(
                    isOpen = true,
                    target = target,
                )
            )
        }
    }

    fun closeScanner() {
        scanJob?.cancel()
        _uiState.update { it.copy(scanner = ScannerUiState()) }
    }

    fun retakeScan() {
        scanJob?.cancel()
        _uiState.update { state ->
            state.copy(
                scanner = ScannerUiState(
                    isOpen = true,
                    target = state.scanner.target,
                    flashEnabled = state.scanner.flashEnabled,
                    liveHintExpression = state.scanner.liveHintExpression,
                )
            )
        }
    }

    fun toggleScannerFlash() {
        _uiState.update { state ->
            state.copy(scanner = state.scanner.copy(flashEnabled = !state.scanner.flashEnabled))
        }
    }

    fun setScannerLiveHint(hint: String?) {
        _uiState.update { state ->
            if (!state.scanner.isOpen || state.scanner.isProcessing || state.scanner.hasResult) return@update state
            if (state.scanner.liveHintExpression == hint) return@update state
            state.copy(scanner = state.scanner.copy(liveHintExpression = hint))
        }
    }

    fun scanFromSample(sampleText: String) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        isProcessing = true,
                        processingStep = "Detecting symbols & parsing notation",
                        progress = 0.4f,
                        errorMessage = null,
                        hasResult = false,
                    )
                )
            }
            delay(220L)
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        processingStep = "Validating mathematical syntax...",
                        progress = 0.85f,
                    )
                )
            }
            val candidates = withContext(Dispatchers.Default) {
                EquationScannerEngine.extractCandidates(sampleText)
            }
            delay(180L)
            applyScanCandidates(candidates, rawText = sampleText, emptyError = "Could not parse sample equation.")
        }
    }

    fun scanFromBitmap(bitmap: Bitmap) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        isProcessing = true,
                        processingStep = "Capturing equation frame...",
                        progress = 0.3f,
                        errorMessage = null,
                        hasResult = false,
                    )
                )
            }
            delay(80L)
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        processingStep = "Detecting symbols & parsing notation",
                        progress = 0.65f,
                    )
                )
            }
            val outcome = EquationOcrProcessor.recognizeFromBitmap(bitmap, cropCenterRoi = true)
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        processingStep = "Validating mathematical syntax...",
                        progress = 0.95f,
                    )
                )
            }
            applyScanCandidates(
                candidates = outcome.candidates,
                rawText = outcome.rawRecognizedText,
                emptyError = outcome.errorMessage ?: "No equation found. Center the formula and try again.",
            )
        }
    }

    fun scanFromUri(uri: Uri) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        isProcessing = true,
                        processingStep = "Loading book page image...",
                        progress = 0.25f,
                        errorMessage = null,
                        hasResult = false,
                    )
                )
            }
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        processingStep = "Recognizing printed math expressions...",
                        progress = 0.65f,
                    )
                )
            }
            val outcome = EquationOcrProcessor.recognizeFromUri(getApplication(), uri)
            _uiState.update { state ->
                state.copy(
                    scanner = state.scanner.copy(
                        processingStep = "Validating mathematical syntax...",
                        progress = 0.95f,
                    )
                )
            }
            applyScanCandidates(
                candidates = outcome.candidates,
                rawText = outcome.rawRecognizedText,
                emptyError = outcome.errorMessage ?: "No equation detected in photo. Try cropping closer to the equation.",
            )
        }
    }

    private fun applyScanCandidates(
        candidates: List<ScannedEquationCandidate>,
        rawText: String,
        emptyError: String,
    ) {
        val first = candidates.firstOrNull()
        _uiState.update { state ->
            if (first == null) {
                state.copy(
                    scanner = state.scanner.copy(
                        isProcessing = false,
                        processingStep = "",
                        progress = 0f,
                        candidates = emptyList(),
                        selectedCandidateIndex = 0,
                        editedExpression = "",
                        rawRecognizedText = rawText,
                        errorMessage = emptyError,
                        hasResult = false,
                    )
                )
            } else {
                state.copy(
                    scanner = state.scanner.copy(
                        isProcessing = false,
                        processingStep = "",
                        progress = 1f,
                        candidates = candidates,
                        selectedCandidateIndex = 0,
                        editedExpression = first.expression,
                        rawRecognizedText = rawText,
                        errorMessage = null,
                        hasResult = true,
                    )
                )
            }
        }
    }

    fun selectScannedCandidate(index: Int) {
        _uiState.update { state ->
            val candidate = state.scanner.candidates.getOrNull(index) ?: return@update state
            state.copy(
                scanner = state.scanner.copy(
                    selectedCandidateIndex = index,
                    editedExpression = candidate.expression,
                    errorMessage = null,
                )
            )
        }
    }

    fun updateScannedExpression(expr: String) {
        _uiState.update { state ->
            state.copy(
                scanner = state.scanner.copy(
                    editedExpression = expr,
                    errorMessage = null,
                )
            )
        }
    }

    fun applyScannedEquation(addAsNewCurve: Boolean = false) {
        val state = _uiState.value
        val raw = state.scanner.editedExpression.trim()
            .ifEmpty { state.scanner.selectedCandidate?.expression.orEmpty() }
        if (raw.isEmpty()) {
            _uiState.update {
                it.copy(scanner = it.scanner.copy(errorMessage = "Enter or scan an equation first."))
            }
            return
        }

        val normalized = EquationScannerEngine.normalizeOcrMathLine(raw, stripExplicitYPrefix = true)
            .ifEmpty { raw }

        val parsed = ExpressionEngine.parseRelation(normalized)
        if (parsed is RelationParseResult.Error) {
            _uiState.update {
                it.copy(scanner = it.scanner.copy(errorMessage = parsed.message))
            }
            return
        }

        pushUndoSnapshot(state.curves)

        when {
            state.scanner.target == ScannerTarget.HOME_TO_STUDIO && !addAsNewCurve -> {
                val id = "curve_${UUID.randomUUID().toString().take(6)}"
                val viewport = when {
                    normalized == "x^2" -> GraphViewport(centerX = 0.0, centerY = 3.0, xSpan = 8.0, ySpan = 8.0)
                    normalized.contains("sqrt(9-x^2)") -> GraphViewport(centerX = 0.0, centerY = 1.5, xSpan = 10.0, ySpan = 6.0)
                    else -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 16.0, ySpan = 9.0)
                }
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.GRAPH,
                        subRoute = SubRoute.NONE,
                        curves = listOf(
                            PlotCurve(
                                id = id,
                                label = "f(x)",
                                expression = normalized,
                                colorIndex = 0,
                                isVisible = true,
                            )
                        ),
                        selectedCurveId = id,
                        viewport = viewport,
                        traceX = 0.0,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        scanner = ScannerUiState(),
                        statusBanner = "Plotted $normalized",
                    )
                }
            }

            addAsNewCurve -> {
                val labels = listOf("f", "g", "h", "p", "q", "r")
                val index = state.curves.size
                val label = "${labels.getOrElse(index) { "f${index + 1}" }}(x)"
                val newId = "curve_${UUID.randomUUID().toString().take(6)}"
                val newCurve = PlotCurve(
                    id = newId,
                    label = label,
                    expression = normalized,
                    colorIndex = index % 6,
                    isVisible = true,
                )
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.GRAPH,
                        subRoute = SubRoute.NONE,
                        curves = it.curves + newCurve,
                        selectedCurveId = newId,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        scanner = ScannerUiState(),
                        statusBanner = "Added $label = $normalized",
                    )
                }
            }

            else -> {
                val targetId = state.selectedCurveId.ifEmpty { state.curves.firstOrNull()?.id.orEmpty() }
                val updatedCurves = if (targetId.isEmpty()) {
                    listOf(PlotCurve("curve_scan_0", "f(x)", normalized, 0, true))
                } else {
                    state.curves.map { curve ->
                        if (curve.id == targetId) curve.copy(expression = normalized, isVisible = true) else curve
                    }
                }
                val selectedId = targetId.ifEmpty { updatedCurves.first().id }
                _uiState.update {
                    it.copy(
                        activeTab = AppTab.GRAPH,
                        subRoute = SubRoute.NONE,
                        curves = updatedCurves,
                        selectedCurveId = selectedId,
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        scanner = ScannerUiState(),
                        statusBanner = "Inserted $normalized",
                    )
                }
            }
        }
    }

    fun openScannedIn3DStudio() {
        val state = _uiState.value
        val raw = state.scanner.editedExpression.trim()
            .ifEmpty { state.scanner.selectedCandidate?.expression.orEmpty() }
        if (raw.isEmpty()) {
            _uiState.update {
                it.copy(scanner = it.scanner.copy(errorMessage = "Enter or scan an equation first."))
            }
            return
        }
        val normalized = EquationScannerEngine.normalizeOcrMathLine(raw, stripExplicitYPrefix = true)
            .ifEmpty { raw }
        val surfaceExpr = normalized.replace(Regex("^z\\s*=\\s*", RegexOption.IGNORE_CASE), "").trim()
        val parsed = ExpressionEngine.parseRelation(surfaceExpr)
        if (parsed is RelationParseResult.Error) {
            _uiState.update {
                it.copy(scanner = it.scanner.copy(errorMessage = parsed.message))
            }
            return
        }
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.UNIFIED_GRAPH_3D,
                unifiedViewMode = ViewDimensionMode.SPLIT,
                unifiedExpression = surfaceExpr,
                scanner = ScannerUiState(),
                statusBanner = "Opened 3D surface z = $surfaceExpr",
            )
        }
    }
}
