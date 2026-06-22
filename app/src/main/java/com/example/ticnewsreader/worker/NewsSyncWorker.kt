package com.example.ticnewsreader.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.ticnewsreader.data.DatabaseProvider
import com.example.ticnewsreader.network.BulletinApiClient
import com.example.ticnewsreader.parser.BulletinStreamParser
import com.example.ticnewsreader.thermal.ThermalGuard
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

// CoroutineWorker is the entry point that WorkManager calls when ALL constraints
// are met (charging, idle, unmetered network, storage ok).
// It extends CoroutineWorker instead of Worker so doWork() is a suspend function,
// allowing non-blocking IO via Kotlin coroutines.
class NewsSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    private val apiClient = BulletinApiClient()
    private val parser = BulletinStreamParser()
    private val thermalGuard = ThermalGuard(appContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        // Artificial delay for demo purposes only — simulates real download time
        kotlinx.coroutines.delay(3000)
        // Dispatchers.IO switches execution to a thread pool optimized for
        // network and disk operations, freeing the main thread entirely.
        try {
            val database = DatabaseProvider.getDatabase(applicationContext)

            apiClient.downloadBulletins().use { body ->
                parser.parseArray(body.source()) { entity ->

                    // isStopped is set to true by WorkManager when the user
                    // unplugs the charger or constraints are no longer met.
                    // We check it between each bulletin to exit gracefully.
                    if (isStopped) {
                        throw CancellationException("Worker stopped by system.")
                    }

                    // Check thermal state before each database write.
                    // If the SoC is overheating, abort and let WorkManager
                    // retry later with exponential backoff.
                    if (thermalGuard.shouldRetryForThermalPressure()) {
                        throw ThermalRetryException()
                    }

                    database.bulletinDao().upsert(entity)
                }
            }

            Result.success()

        } catch (thermal: ThermalRetryException) {
            // Signals WorkManager to reschedule using the exponential backoff
            // policy defined in NewsSyncScheduler (30 min base, doubles each retry).
            Result.retry()
        } catch (cancelled: CancellationException) {
            Result.failure()
        } catch (network: IOException) {
            Result.retry()
        } catch (unexpected: Exception) {
            Result.retry()
        }
    }

    // Sentinel exception used internally to distinguish a thermal abort
    // from a real crash, so WorkManager retries instead of marking failure.
    private class ThermalRetryException : RuntimeException()
}