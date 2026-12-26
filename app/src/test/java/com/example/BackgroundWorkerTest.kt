package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import com.example.background.GraphExportWorker
import com.example.background.ProjectAnalysisWorker
import com.example.data.GraphLabDatabase
import com.example.data.SavedProjectEntity
import com.example.data.toCurvesJson
import com.example.math.AngleMode
import com.example.math.ExportFormat
import com.example.math.PlotCurve
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackgroundWorkerTest {

    @Test
    fun projectAnalysisWorkerComputesAndPersistsSummary() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dao = GraphLabDatabase.getInstance(context).projectDao()
        val id = dao.insertProject(
            SavedProjectEntity(
                title = "Worker Test Parabola",
                curvesJson = listOf(PlotCurve("c1", "f(x)", "x^2 - 1", 0, true)).toCurvesJson(),
                centerX = 0.0,
                centerY = 0.0,
                xSpan = 4.0,
                ySpan = 6.0,
                angleMode = AngleMode.RAD.name,
            )
        )

        val worker = TestListenableWorkerBuilder<ProjectAnalysisWorker>(context)
            .setInputData(workDataOf(ProjectAnalysisWorker.KEY_PROJECT_ID to id))
            .build()

        val result = worker.doWork()
        assertTrue(result is ListenableWorker.Result.Success)

        val updated = dao.getProjectById(id)
        assertTrue(updated != null && updated.analysisSummary.contains("2 roots"))
    }

    @Test
    fun graphExportWorkerCreatesPngAndCsvFiles() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val curvesJson = listOf(PlotCurve("s1", "f(x)", "sin(x)", 0, true)).toCurvesJson()

        val pngWorker = TestListenableWorkerBuilder<GraphExportWorker>(context)
            .setInputData(
                workDataOf(
                    GraphExportWorker.KEY_CURVES_JSON to curvesJson,
                    GraphExportWorker.KEY_FORMAT to ExportFormat.PNG.name,
                    GraphExportWorker.KEY_X_SPAN to 12.56,
                    GraphExportWorker.KEY_Y_SPAN to 4.0,
                    GraphExportWorker.KEY_IS_DARK to false,
                    GraphExportWorker.KEY_TITLE to "Test Sine",
                )
            )
            .build()

        val pngResult = pngWorker.doWork()
        assertTrue(pngResult is ListenableWorker.Result.Success)
        val pngPath = (pngResult as ListenableWorker.Result.Success).outputData.getString(GraphExportWorker.KEY_FILE_PATH)!!
        val pngFile = File(pngPath)
        assertTrue(pngFile.exists() && pngFile.length() > 1024L)

        val csvWorker = TestListenableWorkerBuilder<GraphExportWorker>(context)
            .setInputData(
                workDataOf(
                    GraphExportWorker.KEY_CURVES_JSON to curvesJson,
                    GraphExportWorker.KEY_FORMAT to ExportFormat.CSV.name,
                    GraphExportWorker.KEY_X_SPAN to 12.56,
                    GraphExportWorker.KEY_Y_SPAN to 4.0,
                )
            )
            .build()

        val csvResult = csvWorker.doWork()
        assertTrue(csvResult is ListenableWorker.Result.Success)
        val csvPath = (csvResult as ListenableWorker.Result.Success).outputData.getString(GraphExportWorker.KEY_FILE_PATH)!!
        val csvFile = File(csvPath)
        assertTrue(csvFile.exists() && csvFile.readLines().size == 202)
    }
}
