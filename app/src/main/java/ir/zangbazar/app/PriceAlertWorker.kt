
package ir.zangbazar.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PriceAlertWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val prices = MarketRepository.getPrices()
            val alerts = AlertStorage.load(applicationContext).toMutableList()
            var changed = false

            alerts.forEachIndexed { index, alert ->
                if (!alert.isActive) return@forEachIndexed

                val current = prices.firstOrNull {
                    it.symbol.equals(alert.symbol, ignoreCase = true)
                } ?: return@forEachIndexed

                val triggered = when (alert.direction) {
                    AlertDirection.ABOVE ->
                        current.price >= alert.targetPrice

                    AlertDirection.BELOW ->
                        current.price <= alert.targetPrice
                }

                if (triggered) {
                    showAlert(
                        alert.name,
                        alert.targetPrice,
                        current.price
                    )

                    alerts[index] = alert.copy(isActive = false)
                    changed = true
                }
            }

            if (changed) {
                AlertStorage.save(applicationContext, alerts)
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun showAlert(
        name: String,
        targetPrice: Double,
        currentPrice: Double
    ) {
        val manager = applicationContext.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        val channelId = "zang_bazar_alerts"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_ALARM
            )

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                channelId,
                "هشدار قیمت زنگ بازار",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "اعلان و صدای هشدار رسیدن قیمت"
                setSound(soundUri, audioAttributes)
                enableVibration(true)
            }

            manager.createNotificationChannel(channel)
        }

        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val notification = NotificationCompat.Builder(
            applicationContext,
            channelId
        )
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("🔔 هشدار قیمت: $name")
            .setContentText(
                "قیمت فعلی: ${currentPrice.toLong()} تومان"
            )
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "قیمت هدف: ${targetPrice.toLong()} تومان\n" +
                    "قیمت فعلی: ${currentPrice.toLong()} تومان"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setAutoCancel(true)
            .build()

        manager.notify(
            System.currentTimeMillis().toInt(),
            notification
        )
    }
}
