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
                title = "Harmonic Waveforms",
                note = "Phase comparison of sine and cosine waves over [-2π, 2π].",
                curvesJson = listOf(
                    PlotCurve("s1", "f(x)", "sin(x)", 0, true),
                    PlotCurve("s2", "g(x)", "cos(x)", 1, true),
                ).toCurvesJson(),
                centerX = 0.0,
                centerY = 0.0,
                xSpan = 12.56,
                ySpan = 4.5,
                angleMode = AngleMode.RAD.name,
                updatedAt = now,
            ),
            SavedProjectEntity(
                title = "Damped Oscillator",
                note = "Exponential decay envelope modulating oscillation.",
                curvesJson = listOf(
                    PlotCurve("d1", "f(x)", "exp(-0.25*x)*sin(3*x)", 0, true),
                    PlotCurve("d2", "g(x)", "exp(-0.25*x)", 2, true),
                    PlotCurve("d3", "h(x)", "-exp(-0.25*x)", 2, true),
                ).toCurvesJson(),
                centerX = 3.5,
                centerY = 0.0,
                xSpan = 10.0,
                ySpan = 3.5,
                angleMode = AngleMode.RAD.name,
                updatedAt = now - 60_000L,
            ),
            SavedProjectEntity(
                title = "Quadratic & Reciprocal",
                note = "Parabola intersection with hyperbolic asymptote at x = 0.",
                curvesJson = listOf(
                    PlotCurve("q1", "f(x)", "x^2", 0, true),
                    PlotCurve("q2", "g(x)", "1/x", 1, true),
                ).toCurvesJson(),
                centerX = 0.0,
                centerY = 1.0,
                xSpan = 8.0,
                ySpan = 8.0,
                angleMode = AngleMode.RAD.name,
                updatedAt = now - 120_000L,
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
