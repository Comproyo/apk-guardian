package com.apkguardian.core.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.apkguardian.workers.SecurityCheckWorker
import java.util.concurrent.TimeUnit

/** Programa la revisión con WorkManager: sin servicio permanente y solo con batería suficiente. */
object BackgroundScheduler {
    private const val PERIODIC = "security-check"
    private const val ONCE = "security-check-now"

    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<SecurityCheckWorker>(60, TimeUnit.MINUTES, 15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
            .build()
        WorkManager.getInstance(context.applicationContext)
            .enqueueUniquePeriodicWork(PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(PERIODIC)
    }

    /** Una revisión inmediata, para comprobar que todo funciona. */
    fun runNow(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .enqueue(OneTimeWorkRequestBuilder<SecurityCheckWorker>().build())
    }
}
