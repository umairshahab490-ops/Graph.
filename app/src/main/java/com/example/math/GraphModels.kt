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
    val numericValue: Double? = null,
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
    GRAPH_3D,
    UNIFIED_GRAPH_3D,
}

enum class NumberFormatMode(val label: String) {
    DEC("Dec"),
    FRAC("Frac"),
}

enum class ViewDimensionMode(val label: String) {
    SPLIT("Split"),
    MODE_2D("2D"),
    MODE_3D("3D"),
}

enum class Render3DStyle(val label: String) {
    SHADED("Shaded"),
    WIRE("Wire"),
    POINTS("Points"),
}

enum class PhysicsFormulaCategory(val label: String) {
    MECHANICS("Mechanics"),
    THERMO("Thermo"),
    EM("E&M"),
    MODERN("Modern"),
}

@Immutable
data class PhysicsPresetItem(
    val id: String,
    val category: PhysicsFormulaCategory,
    val name: String,
    val formulaDisplay: String,
    val expression: String,
)

object PhysicsCurriculumCatalog {
    val allPresets: List<PhysicsPresetItem> = listOf(
        // Mechanics (6)
        PhysicsPresetItem("mech_proj", PhysicsFormulaCategory.MECHANICS, "Projectile Motion", "y = v₀sinθ·t − ½gt²", "v0*sin(theta)*x - 0.5*g*x^2"),
        PhysicsPresetItem("mech_shm", PhysicsFormulaCategory.MECHANICS, "Simple Harmonic", "x(t) = A·cos(ωt + φ)", "0.5*v0*cos(2*x + 0.3*y)"),
        PhysicsPresetItem("mech_damped", PhysicsFormulaCategory.MECHANICS, "Damped Oscillator", "x(t) = A·e^(−γt)·cos(ωt)", "0.5*v0*exp(-0.25*x)*cos(2*x + 0.5*y)"),
        PhysicsPresetItem("mech_kepler", PhysicsFormulaCategory.MECHANICS, "Kepler Potential", "Φ(r) = −GM / r", "-4/sqrt(x^2 + y^2 + 0.4)"),
        PhysicsPresetItem("mech_harm_pot", PhysicsFormulaCategory.MECHANICS, "Harmonic Potential", "U = ½k(x² + y²)", "0.5*(x^2 + y^2)"),
        PhysicsPresetItem("mech_wave", PhysicsFormulaCategory.MECHANICS, "Standing Wave", "y = A·sin(kx)·cos(ωt)", "2*sin(1.8*x)*cos(1.2*y)"),

        // Thermo (6)
        PhysicsPresetItem("thermo_ideal", PhysicsFormulaCategory.THERMO, "Ideal Gas Law", "P(V,T) = nRT / V", "(8.31*(y + 4.5))/sqrt(x^2 + 0.6)"),
        PhysicsPresetItem("thermo_mb", PhysicsFormulaCategory.THERMO, "Maxwell-Boltzmann", "f(v) ∝ v²·e^(−mv²/2kT)", "(x^2)*exp(-0.35*x^2)*(1 + 0.15*y)"),
        PhysicsPresetItem("thermo_sb", PhysicsFormulaCategory.THERMO, "Stefan-Boltzmann", "P = εσAT⁴", "0.05*(x + 4)^4"),
        PhysicsPresetItem("thermo_bf", PhysicsFormulaCategory.THERMO, "Boltzmann Factor", "P(E,T) = e^(−E/kT)", "exp(-0.6*abs(x)/(abs(y) + 0.8))"),
        PhysicsPresetItem("thermo_carnot", PhysicsFormulaCategory.THERMO, "Carnot Efficiency", "η = 1 − Tc / Th", "1 - (abs(x) + 0.5)/(abs(x) + abs(y) + 2.5)"),
        PhysicsPresetItem("thermo_diff", PhysicsFormulaCategory.THERMO, "Heat Diffusion", "T(x,t) = e^(−x²/4Dt)", "exp(-(x^2)/(abs(y) + 0.8))"),

        // E&M (6)
        PhysicsPresetItem("em_coulomb", PhysicsFormulaCategory.EM, "Coulomb Potential", "V(r) = kq / r", "1/sqrt(x^2 + y^2 + 0.35)"),
        PhysicsPresetItem("em_dipole", PhysicsFormulaCategory.EM, "Electric Dipole", "V(x,y) = p·x / r³", "x/((x^2 + y^2 + 0.45)^1.5)"),
        PhysicsPresetItem("em_rc", PhysicsFormulaCategory.EM, "RC Charging", "V(t) = V₀(1 − e^(−t/RC))", "1 - exp(-0.8*abs(x))"),
        PhysicsPresetItem("em_plane", PhysicsFormulaCategory.EM, "EM Plane Wave", "E(x,t) = E₀·sin(kx − ωt)", "sin(2*x - 0.8*y)*cos(0.4*y)"),
        PhysicsPresetItem("em_rlc", PhysicsFormulaCategory.EM, "RLC Resonance", "I(ω) = V₀ / |Z(ω)|", "1/sqrt((1 - x^2)^2 + (0.35*x)^2)"),
        PhysicsPresetItem("em_biotsavart", PhysicsFormulaCategory.EM, "Biot-Savart Wire", "B(r) = μ₀I / 2πr", "1/sqrt(x^2 + 0.25)"),

        // Modern (6)
        PhysicsPresetItem("mod_packet", PhysicsFormulaCategory.MODERN, "Quantum Wave Packet", "ψ = sin(kx)cos(y)·e^(−αr²)", "sin(2*x)*cos(y)*exp(-0.12*(x^2+y^2))"),
        PhysicsPresetItem("mod_box", PhysicsFormulaCategory.MODERN, "Particle in a Box", "|ψₙ|² = sin²(nπx/L)", "(sin(1.5*x)*sin(1.5*y))^2"),
        PhysicsPresetItem("mod_planck", PhysicsFormulaCategory.MODERN, "Planck Blackbody", "B(ν) ∝ ν³/(e^(hν/kT) − 1)", "(abs(x)^3 + 0.1)/(exp(0.9*abs(x)) - 0.95)"),
        PhysicsPresetItem("mod_lorentz", PhysicsFormulaCategory.MODERN, "Lorentz Factor", "γ(v) = 1 / √(1 − v²/c²)", "1/sqrt(max(1 - (0.24*x)^2, 0.08))"),
        PhysicsPresetItem("mod_decay", PhysicsFormulaCategory.MODERN, "Radioactive Decay", "N(t) = N₀·e^(−λt)", "exp(-0.45*abs(x))*(1 + 0.1*y)"),
        PhysicsPresetItem("mod_tunnel", PhysicsFormulaCategory.MODERN, "Tunneling Barrier", "T(E) = e^(−2κL)", "exp(-0.8*sqrt(max(4 - abs(x), 0.05)))"),
    )

    fun byCategory(category: PhysicsFormulaCategory): List<PhysicsPresetItem> =
        allPresets.filter { it.category == category }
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
