package com.example.data

import android.content.Context
import com.example.background.ProjectAnalysisWorker
import com.example.math.AngleMode
import com.example.math.GraphViewport
import com.example.math.PlotCurve
import kotlinx.coroutines.flow.Flow

class ProjectRepository(
    private val dao: ProjectDao,
    private val appContext: Context? = null,
) {
    val allProjects: Flow<List<SavedProjectEntity>> = dao.getAllProjects()

    suspend fun seedDefaultsIfEmpty() {
        if (dao.getCount() > 0) return
        val now = System.currentTimeMillis()
        val seeds = listOf(
            SavedProjectEntity(
                title = "Harmonic Oscillator",
                note = "Parameterized sinusoid f(x) = a·sin(b·x) intersecting g(x) = 0.35x.",
                curvesJson = listOf(
                    PlotCurve("s1", "f(x)", "a*sin(b*x)", 0, true),
                    PlotCurve("s2", "g(x)", "0.35*x", 1, true),
                ).toCurvesJson(),
                centerX = 0.0,
                centerY = 0.0,
                xSpan = 12.56,
                ySpan = 5.0,
                angleMode = AngleMode.RAD.name,
                updatedAt = now,
            ),
            SavedProjectEntity(
                title = "Tangent & Roots Lab",
                note = "Quadratic curve f(x) = x² − 2x − 3 with tangent slope f′(3) = 4.00.",
                curvesJson = listOf(
                    PlotCurve("t1", "f(x)", "x^2 - 2*x - 3", 0, true),
                    PlotCurve("t2", "g(x)", "4*(x - 3)", 1, true),
                ).toCurvesJson(),
                centerX = 1.0,
                centerY = 0.0,
                xSpan = 9.0,
                ySpan = 10.0,
                angleMode = AngleMode.RAD.name,
                updatedAt = now - 60_000L,
            ),
            SavedProjectEntity(
                title = "Mars Projectile Arc",
                note = "g = 3.72 m/s² · θ = 45° parabolic range arc.",
                curvesJson = listOf(
                    PlotCurve("m1", "f(x)", "x - 0.0093*x^2", 1, true),
                ).toCurvesJson(),
                centerX = 54.0,
                centerY = 14.0,
                xSpan = 120.0,
                ySpan = 36.0,
                angleMode = AngleMode.RAD.name,
                updatedAt = now - 120_000L,
            ),
            SavedProjectEntity(
                title = "Damped Decay Curve",
                note = "Exponential decay envelope modulating cosine oscillation.",
                curvesJson = listOf(
                    PlotCurve("d1", "f(x)", "exp(-0.3*x)*cos(2*x)", 0, true),
                    PlotCurve("d2", "g(x)", "exp(-0.3*x)", 2, true),
                ).toCurvesJson(),
                centerX = 3.5,
                centerY = 0.0,
                xSpan = 10.0,
                ySpan = 3.5,
                angleMode = AngleMode.RAD.name,
                updatedAt = now - 180_000L,
            ),
        )
        seeds.forEach { dao.insertProject(it) }
        appContext?.let { ProjectAnalysisWorker.enqueueForProject(it) }
    }

    suspend fun saveProject(
        title: String,
        note: String,
        curves: List<PlotCurve>,
        viewport: GraphViewport,
        angleMode: AngleMode,
        paramA: Double = 1.0,
        paramB: Double = 1.0,
    ): Long {
        val insertedId = dao.insertProject(
            SavedProjectEntity(
                title = title.trim().ifEmpty { "Untitled Graph" },
                note = note.trim(),
                curvesJson = curves.toCurvesJson(),
                centerX = viewport.centerX,
                centerY = viewport.centerY,
                xSpan = viewport.xSpan,
                ySpan = viewport.ySpan,
                angleMode = angleMode.name,
                updatedAt = System.currentTimeMillis(),
                paramA = paramA,
                paramB = paramB,
            )
        )
        appContext?.let { ProjectAnalysisWorker.enqueueForProject(it, insertedId) }
        return insertedId
    }

    suspend fun duplicateProject(source: SavedProjectEntity) {
        val insertedId = dao.insertProject(
            source.copy(
                id = 0,
                title = "${source.title} (Copy)",
                analysisSummary = "",
                updatedAt = System.currentTimeMillis(),
            )
        )
        appContext?.let { ProjectAnalysisWorker.enqueueForProject(it, insertedId) }
    }

    suspend fun deleteProject(id: Long) {
        dao.deleteProjectById(id)
    }
}
