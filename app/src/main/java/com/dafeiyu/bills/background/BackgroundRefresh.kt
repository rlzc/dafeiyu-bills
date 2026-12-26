package com.dafeiyu.bills.background

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dafeiyu.bills.integration.RealDataRepository
import com.dafeiyu.bills.session.SessionStore
import kotlinx.coroutines.CancellationException
import java.util.concurrent.TimeUnit

class BackgroundRefreshWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val settings = NotificationSettingsStore(applicationContext).load()
        if (!settings.backgroundEnabled) return Result.success()
        return runCatching { BackgroundCheckEngine.runCheck(applicationContext) }
            .fold(
                onSuccess = { Result.success() },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    Result.retry()
                },
            )
    }
}

object BackgroundRefreshScheduler {
    private const val UNIQUE_PERIODIC_WORK = "dafeiyu_background_refresh_v1"

    fun sync(context: Context, settings: NotificationSettings) {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        if (!settings.backgroundEnabled) {
            workManager.cancelUniqueWork(UNIQUE_PERIODIC_WORK)
            return
        }
        val interval = settings.normalized().intervalMinutes.coerceAtLeast(60).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<BackgroundRefreshWorker>(
            interval,
            TimeUnit.MINUTES,
        )
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.MINUTES)
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_PERIODIC_WORK,
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
}

object BackgroundCheckEngine {
    suspend fun runCheck(context: Context): CheckOutcome {
        val appContext = context.applicationContext
        val settings = NotificationSettingsStore(appContext).load()
        val sessionStore = SessionStore(appContext)
        val stateStore = BackgroundCheckStateStore(appContext)
        val now = System.currentTimeMillis()
        if (sessionStore.loadSessions().isEmpty()) {
            val outcome = CheckOutcome(
                completedAt = now,
                successCount = 0,
                errorCount = 0,
                alertsSent = 0,
                message = "还没有登录账号，无法检查",
            )
            stateStore.saveOutcome(outcome)
            return outcome
        }
        return try {
            val repository = RealDataRepository(appContext, sessionStore)
            val refresh = repository.refresh()
            val alerts = NotificationEvaluator.evaluate(appContext, refresh, settings)
            val message = buildString {
                append("检查完成，成功同步 ")
                append(refresh.successCount)
                append(" 个账号")
                if (refresh.errors.isNotEmpty()) {
                    append("，")
                    append(refresh.errors.size)
                    append(" 个账号同步失败")
                }
                if (alerts > 0) {
                    append("，发送 ")
                    append(alerts)
                    append(" 条提醒")
                }
            }
            val outcome = CheckOutcome(
                completedAt = System.currentTimeMillis(),
                successCount = refresh.successCount,
                errorCount = refresh.errors.size,
                alertsSent = alerts,
                message = message,
            )
            stateStore.saveOutcome(outcome)
            outcome
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            stateStore.saveOutcome(
                CheckOutcome(
                    completedAt = System.currentTimeMillis(),
                    successCount = 0,
                    errorCount = 1,
                    alertsSent = 0,
                    message = "检查失败：${error.message ?: "网络或登录状态异常"}",
                ),
            )
            throw error
        }
    }
}
