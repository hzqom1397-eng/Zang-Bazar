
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

object PriceAlertNotifier {

    private const val CHANNEL_ID = "zang_bazar_alerts"

    fun show(
        context: Context,
        name: String,
        targetPrice: Double,
        currentPrice: Double
    ) {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = context.getSystemService(
            Context.NOTIFICATION_SERVICE
        ) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(
                RingtoneManager.TYPE_ALARM
            )

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                CHANNEL_ID,
                "هشدار قیمت زنگ بازار",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "صدای هشدار رسیدن قیمت به محدوده تعیین‌شده"
                setSound(soundUri, audioAttributes)
                enableVibration(true)
            }

            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(
            context,
            CHANNEL_ID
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
