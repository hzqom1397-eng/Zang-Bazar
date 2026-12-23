
package ir.zangbazar.app

import android.app.Application
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class ZangBazarApp : Application() {

    override fun onCreate() {
        super.onCreate()
        schedulePriceAlerts()
    }

    private fun schedulePriceAlerts() {
        val request =
            PeriodicWorkRequestBuilder<PriceAlertWorker>(
                15,
                TimeUnit.MINUTES
            ).build()

        WorkManager.getInstance(this)
            .enqueueUniquePeriodicWork(
                "zang_bazar_price_alerts",
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
    }
}
