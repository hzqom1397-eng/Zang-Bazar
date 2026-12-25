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

        // یک بررسی زودهنگام هنگام باز شدن برنامه؛ با اجرای دوره‌ای هم‌زمان نمی‌شود.
        val immediateRequest = OneTimeWorkRequestBuilder<PriceAlertWorker>()
            .setConstraints(networkConstraint)
            .build()

        workManager.enqueueUniqueWork(
            "zang_bazar_price_alerts_now",
            ExistingWorkPolicy.KEEP,
            immediateRequest
        )

        // حداقل فاصله مجاز WorkManager برای کار دوره‌ای ۱۵ دقیقه است.
        val periodicRequest =
            PeriodicWorkRequestBuilder<PriceAlertWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraint)
                .build()

        workManager.enqueueUniquePeriodicWork(
            "zang_bazar_price_alerts",
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }
}
