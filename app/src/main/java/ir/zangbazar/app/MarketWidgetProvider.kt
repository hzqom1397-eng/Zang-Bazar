
package ir.zangbazar.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MarketWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray
    ) {
        widgetIds.forEach { id ->
            val views = RemoteViews(
                context.packageName,
                R.layout.market_widget
            )

            views.setTextViewText(
                R.id.widget_updated,
                "در حال دریافت قیمت..."
            )

            manager.updateAppWidget(id, views)
        }

        requestRefresh(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_REFRESH) {
            requestRefresh(context)
        }
    }

    companion object {

        const val ACTION_REFRESH =
            "ir.zangbazar.app.ACTION_WIDGET_REFRESH"

        private fun requestRefresh(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request =
                OneTimeWorkRequestBuilder<PriceAlertWorker>()
                    .setConstraints(constraints)
                    .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "zang_bazar_widget_refresh",
                ExistingWorkPolicy.KEEP,
                request
            )
        }

        fun updateWidgets(
            context: Context,
            prices: List<MarketPrice>
        ) {
            val manager = AppWidgetManager.getInstance(context)

            val component = ComponentName(
                context,
                MarketWidgetProvider::class.java
            )

            val ids = manager.getAppWidgetIds(component)

            if (ids.isEmpty()) return

            val names = listOf(
                "BTC" to "بیت‌کوین",
                "ETH" to "اتریوم",
                "GRAM" to "گرام",
                "USDT" to "تتر",
                "XAU" to "انس جهانی طلا",
                "XAG" to "انس جهانی نقره",
                "NOGHRESEA" to "نقره‌سی هر گرم"
            )

            val formatter = NumberFormat.getNumberInstance(
                Locale("en", "US")
            )

            val lines = names.map { (symbol, name) ->

                val item = prices.firstOrNull {
                    it.symbol.equals(symbol, ignoreCase = true)
                }

                val priceText = if (item != null) {
                    formatter.format(item.price) + " تومان"
                } else if (symbol == "NOGHRESEA") {
                    MarketRepository.silverError
                } else {
                    "دریافت نشد"
                }

                "$name: $priceText"
            }

            val time = SimpleDateFormat(
                "HH:mm",
                Locale.getDefault()
            ).format(Date())

            ids.forEach { id ->

                val views = RemoteViews(
                    context.packageName,
                    R.layout.market_widget
                )

                views.setTextViewText(
                    R.id.widget_prices,
                    lines.joinToString("\n")
                )

                views.setTextViewText(
                    R.id.widget_updated,
                    "آخرین بروزرسانی: $time"
                )

                val openIntent = Intent(
                    context,
                    MainActivity::class.java
                )

                val openPendingIntent = PendingIntent.getActivity(
                    context,
                    100,
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
                )

                views.setOnClickPendingIntent(
                    R.id.widget_root,
                    openPendingIntent
                )

                val refreshIntent = Intent(
                    context,
                    MarketWidgetProvider::class.java
                ).apply {
                    action = ACTION_REFRESH
                }

                val refreshPendingIntent = PendingIntent.getBroadcast(
                    context,
                    101,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or
                        PendingIntent.FLAG_IMMUTABLE
                )

                views.setOnClickPendingIntent(
                    R.id.widget_refresh,
                    refreshPendingIntent
                )

                manager.updateAppWidget(id, views)
            }
        }
    }
}
