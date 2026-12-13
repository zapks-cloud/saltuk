package com.zapks.saltuk.update

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

/** فحص يومي لآخر إصدار على GitHub، وإشعار واحد عند توفر إصدار أحدث. */
class UpdateCheckWorker(private val ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        runCatching { UpdateNotify.checkAndNotify(ctx) }
        return Result.success()
    }
}

object UpdateCheckScheduler {
    private const val DAILY = "update_check_daily"
    private const val NOW = "update_check_now"

    /** فحص فوري عند فتح التطبيق، ثم فحص يومي يبقى بعد إغلاقه. */
    fun start(ctx: Context) {
        runCatching {
            val wm = WorkManager.getInstance(ctx)
            wm.enqueueUniqueWork(NOW, ExistingWorkPolicy.REPLACE, OneTimeWorkRequestBuilder<UpdateCheckWorker>().build())
            wm.enqueueUniquePeriodicWork(DAILY, ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<UpdateCheckWorker>(1, TimeUnit.DAYS).build())
        }
    }
}
