package com.example.background

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.GraphLabDatabase
import com.example.data.toAngleMode
import com.example.data.toPlotCurves
import com.example.data.toViewport
import com.example.math.GraphAnalysisEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

class ProjectAnalysisWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.Default) {
        try {
            val dao = GraphLabDatabase.getInstance(applicationContext).projectDao()
            val targetProjectId = inputData.getLong(KEY_PROJECT_ID, -1L)
            val projects = if (targetProjectId > 0L) {
                listOfNotNull(dao.getProjectById(targetProjectId))
            } else {
                dao.getAllProjectsSnapshot()
            }

            for (project in projects) {
                val summary = GraphAnalysisEngine.buildSummaryBadge(
                    curves = project.toPlotCurves(),
                    viewport = project.toViewport(),
                    angleMode = project.toAngleMode(),
                    paramA = project.paramA,
                    paramB = project.paramB,
                )
                dao.updateAnalysisSummary(project.id, summary)
            }

            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 2) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_PROJECT_ID = "project_id"
        private const val UNIQUE_PERIODIC_NAME = "graph_lab_periodic_analysis"
        private const val UNIQUE_ONETIME_NAME = "graph_lab_immediate_analysis"

        fun enqueueForProject(context: Context, projectId: Long = -1L) {
            val data = Data.Builder()
                .putLong(KEY_PROJECT_ID, projectId)
                .build()
            val request = OneTimeWorkRequestBuilder<ProjectAnalysisWorker>()
                .setInputData(data)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                if (projectId > 0L) "${UNIQUE_ONETIME_NAME}_$projectId" else UNIQUE_ONETIME_NAME,
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }

        fun cancelPeriodicSync(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_PERIODIC_NAME)
        }

        fun schedulePeriodicSync(context: Context) {
            val request = PeriodicWorkRequestBuilder<ProjectAnalysisWorker>(12, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_PERIODIC_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}
