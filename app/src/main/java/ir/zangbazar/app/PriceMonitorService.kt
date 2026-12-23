
package ir.zangbazar.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class PriceMonitorService : Service() {

    private val serviceScope =
        CoroutineScope(Dispatchers.IO + Job())

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(1001, createNotification())
        startMonitoring()
    }

    private fun startMonitoring() {
        serviceScope.launch {
            while (isActive) {
                try {
                    val prices = MarketRepository.getPrices()
                    val alerts = AlertStorage.load(this@PriceMonitorService)
                        .toMutableList()

                    var changed = false

                    alerts.forEachIndexed { index, alert ->
                        if (!alert.isActive) return@forEachIndexed

                        val price = prices.firstOrNull {
                            it.symbol.equals(alert.symbol, true)
                        } ?: return@forEachIndexed

                        val reached = when (alert.direction) {
                            AlertDirection.ABOVE ->
                                price.price >= alert.targetPrice

                            AlertDirection.BELOW ->
                                price.price <= alert.targetPrice
                        }

                        if (reached) {
                            PriceAlertNotifier.show(
                                this@PriceMonitorService,
                                alert.name,
                                alert.targetPrice,
                                price.price
                            )

                            alerts[index] = alert.copy(isActive = false)
                            changed = true
                        }
                    }

                    if (changed) {
                        AlertStorage.save(this@PriceMonitorService, alerts)
                    }

                } catch (_: Exception) {
                    // در نوبت بعد دوباره تلاش می‌کند.
                }

                delay(5 * 60 * 1000L)
            }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                "price_monitor_service",
                "سرویس پایش قیمت",
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        return NotificationCompat.Builder(
            this,
            "price_monitor_service"
        )
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("زنگ بازار فعال است")
            .setContentText("بررسی قیمت‌ها هر ۵ دقیقه انجام می‌شود")
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
