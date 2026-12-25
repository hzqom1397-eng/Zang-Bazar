
package ir.zangbazar.app

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class PriceAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            checkMutex.withLock {

                val prices = MarketRepository.getPrices()

                // ارسال قیمت‌های دریافت‌شده به ویجت
                MarketWidgetProvider.updateWidgets(
                    applicationContext,
                    prices
                )

                val alerts = AlertStorage
                    .load(applicationContext)
                    .toMutableList()

                var changed = false

                alerts.forEachIndexed { index, alert ->

                    if (!alert.isActive) {
                        return@forEachIndexed
                    }

                    val current = prices.firstOrNull {
                        it.symbol.equals(
                            alert.symbol,
                            ignoreCase = true
                        )
                    } ?: return@forEachIndexed

                    val triggered = when (alert.direction) {
                        AlertDirection.ABOVE ->
                            current.price >= alert.targetPrice

                        AlertDirection.BELOW ->
                            current.price <= alert.targetPrice
                    }

                    if (triggered) {

                        val posted = PriceAlertNotifier.show(
                            applicationContext,
                            alert.name,
                            alert.targetPrice,
                            current.price
                        )

                        if (posted) {
                            alerts[index] = alert.copy(
                                isActive = false
                            )
                            changed = true
                        }
                    }
                }

                if (changed) {
                    AlertStorage.save(
                        applicationContext,
                        alerts
                    )
                }
            }

            Result.success()

        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private val checkMutex = Mutex()
    }
}
