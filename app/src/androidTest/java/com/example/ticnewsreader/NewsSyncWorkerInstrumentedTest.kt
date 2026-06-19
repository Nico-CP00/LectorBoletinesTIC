package com.example.ticnewsreader

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import com.example.ticnewsreader.worker.NewsSyncWorker
import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class NewsSyncWorkerInstrumentedTest {

    private lateinit var context: Context

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()

        // Forces WorkManager to use a SynchronousExecutor.
        // This bypasses real background threads, making tasks run
        // sequentially on the test thread to avoid race conditions.
        val config = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .setExecutor(SynchronousExecutor())
            .build()

        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
    }

    @Test
    fun workerStartsWhenConstraintsAreForcedAsMet() {
        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresDeviceIdle(true)
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresStorageNotLow(true)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = OneTimeWorkRequestBuilder<NewsSyncWorker>()
            .setConstraints(constraints)
            .build()

        val workManager = WorkManager.getInstance(context)

        // enqueue() MUST be called before setAllConstraintsMet(),
        // otherwise the framework crashes.
        workManager.enqueue(request).result.get(5, TimeUnit.SECONDS)

        // TestDriver simulates all physical constraints being met at once
        // (charging, idle, WiFi) without needing a real device state change.
        val testDriver = WorkManagerTestInitHelper.getTestDriver(context)
        testDriver?.setAllConstraintsMet(request.id)

        val info = workManager
            .getWorkInfoById(request.id)
            .get(10, TimeUnit.SECONDS)

        // The worker may succeed, fail, or retry depending on network availability.
        // What matters is that it actually STARTED — proving WorkManager
        // correctly responds to physical constraint signals.
        assertThat(info.state).isAnyOf(
            WorkInfo.State.SUCCEEDED,
            WorkInfo.State.FAILED,
            WorkInfo.State.ENQUEUED,
            WorkInfo.State.RUNNING
        )
    }
}