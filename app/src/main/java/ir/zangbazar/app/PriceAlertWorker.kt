
package ir.zangbazar.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PriceAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val CHANNEL_ID = "zang_bazar_alerts"
    }

    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            try {
                val alerts = AlertStorage.load(applicationContext)
                if (alerts.isEmpty()) return@withContext Result.success()

                val prices = MarketRepository.getPrices()
                val updatedAlerts = alerts.toMutableList()

                for (alert in alerts) {
                    if (!alert.isActive) continue

                    val currentPrice = prices
                        .firstOrNull { it.symbol == alert.symbol }
                        ?.price ?: continue

                    val reached = when (alert.direction) {
                        AlertDirection.ABOVE ->
                            currentPrice >= alert.targetPrice

                        AlertDirection.BELOW ->
                            currentPrice <= alert.targetPrice
                    }

                    if (reached) {
                        showNotification(
                            alert.name,
                            alert.symbol,
                            currentPrice,
                            alert.targetPrice,
                            alert.direction
                        )

                        val index = updatedAlerts.indexOfFirst {
                            it.id == alert.id
                        }

                        if (index >= 0) {
                            updatedAlerts[index] =
                                alert.copy(isActive = false)
                        }
                    }
                }

                AlertStorage.save(applicationContext, updatedAlerts)
                Result.success()

            } catch (e: Exception) {
                Result.retry()
            }
        }

    private fun showNotification(
        name: String,
        symbol: String,
        currentPrice: Double,
        targetPrice: Double,
        direction: AlertDirection
    ) {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            applicationContext.checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = applicationContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "هشدارهای زنگ بازار",
                NotificationManager.IMPORTANCE_HIGH
            )
            manager.createNotificationChannel(channel)
        }

        val directionText = when (direction) {
            AlertDirection.ABOVE -> "بالاتر از"
            AlertDirection.BELOW -> "پایین‌تر از"
        }

        val notification = if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
        ) {
            Notification.Builder(applicationContext, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("هشدار قیمت $name")
                .setContentText(
                    "$symbol به $currentPrice دلار رسید؛ هدف $directionText $targetPrice بود."
                )
                .setStyle(
                    Notification.BigTextStyle().bigText(
                        "$name ($symbol)\nقیمت فعلی: $currentPrice دلار\nقیمت هدف: $targetPrice دلار"
                    )
                )
                .setAutoCancel(true)
                .build()
        } else {
            Notification.Builder(applicationContext)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("هشدار قیمت $name")
                .setContentText(
                    "$symbol به $currentPrice دلار رسید."
                )
                .setAutoCancel(true)
                .build()
        }

        manager.notify(
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
            notification
        )
    }
}
