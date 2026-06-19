package com.example.ticnewsreader.scheduler

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.ticnewsreader.worker.NewsSyncWorker
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

object NewsSyncScheduler {

    const val TAG = "nightly_tic_news_sync"
    private const val UNIQUE_WORK_NAME = "nightly_tic_news_sync_unique"

    fun enqueueNightlySync(context: Context) {
        // Hardware-level constraints that must ALL be true before the worker runs.
        // RequiresCharging: prevents draining the Li-Ion battery during heavy downloads.
        // RequiresDeviceIdle: ensures no CPU contention with foreground apps.
        // UNMETERED: blocks execution on mobile data, Wi-Fi only.
        // StorageNotLow: prevents IOException when writing large AI files to flash storage.
        val constraints = Constraints.Builder()
            .setRequiresCharging(true)
            .setRequiresDeviceIdle(true)
            .setRequiredNetworkType(NetworkType.UNMETERED)
            .setRequiresStorageNotLow(true)
            .setRequiresBatteryNotLow(true)
            .build()

        val request = PeriodicWorkRequestBuilder<NewsSyncWorker>(
            repeatInterval = 1,
            repeatIntervalTimeUnit = TimeUnit.DAYS,
            flexTimeInterval = 2,
            flexTimeIntervalUnit = TimeUnit.HOURS
        )
            .setInitialDelay(delayUntilNextNightWindowMillis(), TimeUnit.MILLISECONDS)
            .setConstraints(constraints)
            .addTag(TAG)
            .build()

        // KEEP_UPDATE replaces any existing scheduled work with the new configuration,
        // preventing duplicate workers from stacking if the user reopens the app.
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun delayUntilNextNightWindowMillis(): Long {
        // Calculates milliseconds until 3:00 AM so the first run
        // targets the optimal low-activity window of the device.
        val now = LocalDateTime.now()
        var nextRun = now.withHour(3).withMinute(0).withSecond(0).withNano(0)
        if (!nextRun.isAfter(now)) {
            nextRun = nextRun.plusDays(1)
        }
        return Duration.between(now, nextRun).toMillis()
    }
}