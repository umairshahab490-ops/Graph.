package com.example

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.example.background.ProjectAnalysisWorker

class GraphLabApplication : Application(), Configuration.Provider {
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        // Saving a project already queues analysis; remove the old 12-hour job from earlier installs.
        ProjectAnalysisWorker.cancelPeriodicSync(this)
    }
}
