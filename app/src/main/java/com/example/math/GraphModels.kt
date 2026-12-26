package com.example.math

import androidx.compose.runtime.Immutable

@Immutable
data class PlotCurve(
    val id: String,
    val label: String,
    val expression: String,
    val colorIndex: Int,
    val isVisible: Boolean = true,
)

@Immutable
data class GraphViewport(
    val centerX: Double = 0.0,
    val centerY: Double = 0.0,
    val xSpan: Double = 12.0,
    val ySpan: Double = 10.0,
) {
    val xMin: Double get() = centerX - xSpan / 2.0
    val xMax: Double get() = centerX + xSpan / 2.0
    val yMin: Double get() = centerY - ySpan / 2.0
    val yMax: Double get() = centerY + ySpan / 2.0
}

@Immutable
data class CalculatorHistoryEntry(
    val id: Long,
    val expression: String,
    val resultText: String,
    val isError: Boolean = false,
)

@Immutable
data class LessonItem(
    val id: String,
    val category: String,
    val title: String,
    val summary: String,
    val keyConcept: String,
    val workedExample: String,
    val curves: List<Pair<String, Int>>, // expression to colorIndex
    val xSpan: Double = 12.0,
    val ySpan: Double = 8.0,
    val openPhysicsLab: Boolean = false,
)

enum class AppTab(val label: String) {
    LAB("Lab"),
    GRAPH("Graph"),
    PROJECTS("Projects"),
}

enum class SubRoute {
    NONE,
    PHYSICS_LAB,
    CALCULATOR,
    LEARN,
    INSPECTION_DETAIL,
    GRAPH_EDITOR_KEYPAD,
}

enum class PhysicsMode(val label: String) {
    PROJECTILE("Projectile"),
    HARMONIC("Oscillator"),
}

enum class UnitSystem(val label: String) {
    SI("SI (m, s)"),
    IMPERIAL("Imperial (ft, s)"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark"),
}

enum class ProjectCategory(val label: String) {
    ALL("All"),
    CALCULUS("Calculus"),
    PHYSICS("Physics"),
}

@Immutable
data class ExtremumPoint(
    val x: Double,
    val y: Double,
    val isMaximum: Boolean,
)

@Immutable
data class FunctionTableRow(
    val x: Double,
    val y: Double,
    val slope: Double,
)

@Immutable
data class CurveAnalysisResult(
    val curveId: String,
    val curveLabel: String,
    val expression: String,
    val roots: List<Double>,
    val extrema: List<ExtremumPoint>,
    val integral: Double,
    val yIntercept: Double,
    val minY: Double,
    val maxY: Double,
    val tableRows: List<FunctionTableRow>,
)

@Immutable
data class InspectionSampleRow(
    val x: Double,
    val fx: Double,
    val gx: Double?,
    val isCenter: Boolean,
)

@Immutable
data class PointInspectionResult(
    val curveLabel: String,
    val expression: String,
    val x: Double,
    val fx: Double,
    val derivative: Double,
    val secondDerivative: Double,
    val nearestRoot: Double?,
    val intersectionX: Double?,
    val secondCurveLabel: String?,
    val secondCurveExpression: String?,
    val samples: List<InspectionSampleRow>,
    val branchCount: Int,
    val sampleCount: Int,
    val computeTimeMs: Double,
)

enum class ExportFormat(val extension: String, val mimeType: String) {
    PNG("png", "image/png"),
    CSV("csv", "text/csv"),
}

sealed interface ExportJobState {
    data object Idle : ExportJobState
    data class Running(val format: ExportFormat) : ExportJobState
    data class Succeeded(
        val format: ExportFormat,
        val filePath: String,
        val fileName: String,
        val mimeType: String,
    ) : ExportJobState
    data class Failed(val message: String) : ExportJobState
}
