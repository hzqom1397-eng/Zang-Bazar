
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PriceMonitorService : Service() {

    private val serviceScope =
        CoroutineScope(Dispatchers.IO + Job())

    private val notificationId = 1001
    private val channelId = "price_monitor_service"

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(
            notificationId,
            createNotification("در حال شروع پایش قیمت‌ها...")
        )
        startMonitoring()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {
        return START_STICKY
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
                        AlertStorage.save(
                            this@PriceMonitorService,
                            alerts
                        )
                    }

                    val time = SimpleDateFormat(
                        "HH:mm:ss",
                        Locale("fa", "IR")
                    ).format(Date())

                    updateNotification(
                        "آخرین بررسی موفق: $time\n" +
                        "تعداد دارایی‌های دریافت‌شده: ${prices.size}"
                    )

                } catch (e: Exception) {
                    updateNotification(
                        "خطا در بررسی قیمت‌ها: " +
                        (e.message ?: "خطای نامشخص")
                    )
                }

                // بررسی مجدد هر ۳۰ دقیقه
                delay(30 * 60 * 1000L)
            }
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "سرویس پایش قیمت",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "وضعیت بررسی خودکار قیمت‌ها"
            }

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun createNotification(status: String): Notification {
        return NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("زنگ بازار فعال است")
            .setContentText(status)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(status)
            )
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(status: String) {
        val manager = getSystemService(
            NotificationManager::class.java
        )

        manager.notify(
            notificationId,
            createNotification(status)
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
