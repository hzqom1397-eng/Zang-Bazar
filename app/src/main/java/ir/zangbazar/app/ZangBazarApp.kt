package ir.zangbazar.app

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class ZangBazarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        schedulePriceAlerts()
    }

    private fun schedulePriceAlerts() {
        val workManager = WorkManager.getInstance(this)

        val networkConstraint = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        // اجرای فوری هنگام باز شدن برنامه
        val immediateRequest =
            OneTimeWorkRequestBuilder<PriceAlertWorker>()
                .setConstraints(networkConstraint)
                .build()

        workManager.enqueueUniqueWork(
            "zang_bazar_price_alerts_now",
            ExistingWorkPolicy.KEEP,
            immediateRequest
        )

        // بررسی دوره‌ای هشدارها هر ۳۰ دقیقه
        val periodicRequest =
            PeriodicWorkRequestBuilder<PriceAlertWorker>(
                30,
                TimeUnit.MINUTES
            )
                .setConstraints(networkConstraint)
                .build()

        workManager.enqueueUniquePeriodicWork(
            "zang_bazar_price_alerts",
            ExistingPeriodicWorkPolicy.UPDATE,
            periodicRequest
        )
    }
}
