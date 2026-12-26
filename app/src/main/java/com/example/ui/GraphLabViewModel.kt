package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkInfo
import androidx.work.WorkManager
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
import com.example.math.ExportFormat
import com.example.math.ExportJobState
import com.example.math.ExpressionEngine
import com.example.math.GraphAnalysisEngine
import com.example.math.GraphViewport
import com.example.math.LessonItem
import com.example.math.PlotCurve
import com.example.math.SubRoute
import com.example.math.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class GraphLabUiState(
    val activeTab: AppTab = AppTab.LAB,
    val subRoute: SubRoute = SubRoute.NONE,
    val angleMode: AngleMode = AngleMode.RAD,
    val curves: List<PlotCurve> = listOf(
        PlotCurve(id = "default_1", label = "f(x)", expression = "sin(x)", colorIndex = 0, isVisible = true),
    ),
    val viewport: GraphViewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 12.56, ySpan = 5.0),
    val showGrid: Boolean = true,
    val traceEnabled: Boolean = true,
    val traceX: Double = 1.5708,
    val selectedCurveId: String = "default_1",
    val calculatorExpression: String = "",
    val lastAnswer: Double = 0.0,
    val calculatorHistory: List<CalculatorHistoryEntry> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val analysisResult: CurveAnalysisResult? = null,
    val isAnalyzing: Boolean = false,
    val exportJobState: ExportJobState = ExportJobState.Idle,
    val statusBanner: String? = null,
)

class GraphLabViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = GraphLabDatabase.getInstance(application).projectDao()
    private val repository = ProjectRepository(dao, application)
    private val themePreferences = ThemePreferences(application)
    private var analysisJob: Job? = null
    private var exportObserverJob: Job? = null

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
        _uiState.update { it.copy(subRoute = route) }
    }

    fun navigateBack() {
        _uiState.update {
            if (it.subRoute != SubRoute.NONE) {
                it.copy(subRoute = SubRoute.NONE)
            } else if (it.activeTab != AppTab.LAB) {
                it.copy(activeTab = AppTab.LAB)
            } else {
                it
            }
        }
    }

    fun toggleAngleMode() {
        _uiState.update {
            val next = if (it.angleMode == AngleMode.RAD) AngleMode.DEG else AngleMode.RAD
            val defaultSpanX = if (next == AngleMode.DEG) 360.0 else 12.56
            val nextViewport = if (it.curves.any { c -> c.expression.contains("sin") || c.expression.contains("cos") }) {
                it.viewport.copy(xSpan = defaultSpanX)
            } else {
                it.viewport
            }
            it.copy(angleMode = next, viewport = nextViewport)
        }
    }

    fun openPresetInStudio(expression: String) {
        val id = "curve_${UUID.randomUUID().toString().take(6)}"
        val viewport = when (expression) {
            "x^2" -> GraphViewport(centerX = 0.0, centerY = 3.0, xSpan = 8.0, ySpan = 8.0)
            "1/x" -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 8.0, ySpan = 8.0)
            else -> GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 12.56, ySpan = 5.0)
        }
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                curves = listOf(PlotCurve(id = id, label = "f(x)", expression = expression, colorIndex = 0, isVisible = true)),
                selectedCurveId = id,
                viewport = viewport,
                traceX = 1.0,
            )
        }
    }

    fun updateCurveExpression(curveId: String, newExpression: String) {
        _uiState.update { state ->
            state.copy(
                curves = state.curves.map { curve ->
                    if (curve.id == curveId) curve.copy(expression = newExpression) else curve
                }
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
            val labels = listOf("f", "g", "h", "p", "q", "r")
            val index = state.curves.size
            val label = "${labels.getOrElse(index) { "f${index + 1}" }}(x)"
            val newId = "curve_${UUID.randomUUID().toString().take(6)}"
            val fallbackExpr = initialExpression.ifEmpty {
                when (index % 4) {
                    0 -> "sin(x)"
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
            )
        }
    }

    fun removeCurve(curveId: String) {
        _uiState.update { state ->
            if (state.curves.size <= 1) {
                return@update state.copy(
                    curves = listOf(state.curves.first().copy(expression = "")),
                )
            }
            val remaining = state.curves.filterNot { it.id == curveId }
            val nextSelected = if (state.selectedCurveId == curveId) remaining.first().id else state.selectedCurveId
            state.copy(curves = remaining, selectedCurveId = nextSelected)
        }
    }

    fun appendTokenToSelectedCurve(token: String) {
        _uiState.update { state ->
            val targetId = state.selectedCurveId.ifEmpty { state.curves.firstOrNull()?.id ?: return@update state }
            state.copy(
                curves = state.curves.map { curve ->
                    if (curve.id == targetId) curve.copy(expression = curve.expression + token) else curve
                }
            )
        }
    }

    fun updateViewport(viewport: GraphViewport) {
        _uiState.update {
            it.copy(
                viewport = viewport.copy(
                    xSpan = viewport.xSpan.coerceIn(0.4, 1000.0),
                    ySpan = viewport.ySpan.coerceIn(0.4, 1000.0),
                )
            )
        }
    }

    fun zoomViewport(factor: Double) {
        _uiState.update { state ->
            val v = state.viewport
            state.copy(
                viewport = v.copy(
                    xSpan = (v.xSpan * factor).coerceIn(0.4, 1000.0),
                    ySpan = (v.ySpan * factor).coerceIn(0.4, 1000.0),
                )
            )
        }
    }

    fun resetViewport() {
        _uiState.update { state ->
            val xSpan = if (state.angleMode == AngleMode.DEG) 360.0 else 12.56
            state.copy(
                viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = xSpan, ySpan = 5.0),
                traceX = 0.0,
            )
        }
    }

    fun toggleGrid() {
        _uiState.update { it.copy(showGrid = !it.showGrid) }
    }

    fun toggleTrace() {
        _uiState.update { it.copy(traceEnabled = !it.traceEnabled) }
    }

    fun setTraceX(x: Double) {
        _uiState.update { it.copy(traceX = x, traceEnabled = true) }
    }

    fun analyzeSelectedCurve() {
        val state = _uiState.value
        val target = state.curves.firstOrNull { it.id == state.selectedCurveId }
            ?: state.curves.firstOrNull { it.isVisible && it.expression.isNotBlank() }
            ?: return
        analysisJob?.cancel()
        analysisJob = viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true) }
            val result = GraphAnalysisEngine.analyzeCurve(target, state.viewport, state.angleMode)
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
            )
            _uiState.update { it.copy(statusBanner = "Saved \"$title\"") }
        }
    }

    fun openProject(project: SavedProjectEntity) {
        val curves = project.toPlotCurves().ifEmpty {
            listOf(PlotCurve("default_1", "f(x)", "sin(x)", 0, true))
        }
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                curves = curves,
                selectedCurveId = curves.first().id,
                viewport = project.toViewport(),
                angleMode = project.toAngleMode(),
                traceX = project.centerX,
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
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                curves = listOf(PlotCurve(id = id, label = "f(x)", expression = "", colorIndex = 0, isVisible = true)),
                selectedCurveId = id,
                viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = 12.0, ySpan = 8.0),
                traceX = 0.0,
            )
        }
    }

    fun openLessonInStudio(lesson: LessonItem) {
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
        _uiState.update {
            it.copy(
                activeTab = AppTab.GRAPH,
                subRoute = SubRoute.NONE,
                curves = curves,
                selectedCurveId = curves.first().id,
                angleMode = AngleMode.RAD,
                viewport = GraphViewport(centerX = 0.0, centerY = 0.0, xSpan = lesson.xSpan, ySpan = lesson.ySpan),
                traceX = 0.0,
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
                    resultText = ExpressionEngine.formatNumber(value, 8),
                    isError = false,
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
            it.copy(
                lastAnswer = outcome.getOrDefault(it.lastAnswer),
                calculatorHistory = (listOf(entry) + it.calculatorHistory).take(25),
            )
        }
    }

    fun plotCalculatorExpression() {
        val expr = _uiState.value.calculatorExpression.trim()
        if (expr.isEmpty()) return
        openPresetInStudio(expr)
    }
}
