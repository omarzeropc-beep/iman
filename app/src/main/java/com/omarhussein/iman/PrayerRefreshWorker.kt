package com.omarhussein.iman

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class PrayerRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val prefs = applicationContext.getSharedPreferences("iman_settings", Context.MODE_PRIVATE)
        val city = prefs.getString("city", "القاهرة") ?: "القاهرة"
        return try {
            val times = loadPrayerTimes(city)
            val alertsEnabled = prefs.getBoolean("prayer_alerts", false)
            schedulePrayerAlerts(applicationContext, times, alertsEnabled)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

object PrayerRefreshScheduler {
    private const val UNIQUE_WORK_NAME = "iman_daily_prayer_refresh"

    fun enqueue(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = PeriodicWorkRequestBuilder<PrayerRefreshWorker>(24, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}
