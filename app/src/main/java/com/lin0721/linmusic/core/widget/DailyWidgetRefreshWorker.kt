package com.lin0721.linmusic.core.widget

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.lin0721.linmusic.core.log.AppLogger
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

private const val TAG = "DailyWidgetRefresh"
private const val PERIODIC_WORK = "daily_widget_refresh"
private const val IMMEDIATE_WORK = "daily_widget_refresh_now"
private const val MAX_ATTEMPTS = 3
// 错开日推换新时刻
private const val REFRESH_DELAY_MINUTES = 5

class DailyWidgetRefreshWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), KoinComponent {

    private val updater: DailyWidgetUpdater by inject()

    override suspend fun doWork(): Result = when {
        updater.refresh() -> Result.success()
        runAttemptCount < MAX_ATTEMPTS -> Result.retry()
        else -> Result.failure()
    }

    companion object {
        fun schedulePeriodic(context: Context) = enqueue("定时") {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(LocalTime.of(DAILY_RESET_HOUR, REFRESH_DELAY_MINUTES))
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<DailyWidgetRefreshWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                .setConstraints(connected())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(PERIODIC_WORK, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun refreshNow(context: Context) = enqueue("即时") {
            val request = OneTimeWorkRequestBuilder<DailyWidgetRefreshWorker>()
                .setConstraints(connected())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(IMMEDIATE_WORK, ExistingWorkPolicy.REPLACE, request)
        }

        fun cancel(context: Context) = enqueue("取消") {
            val manager = WorkManager.getInstance(context)
            manager.cancelUniqueWork(PERIODIC_WORK)
            manager.cancelUniqueWork(IMMEDIATE_WORK)
        }

        private fun connected(): Constraints =
            Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        private fun enqueue(label: String, block: () -> Unit) {
            runCatching(block).onFailure { AppLogger.w(TAG, "日推${label}刷新任务操作失败", it) }
        }
    }
}
