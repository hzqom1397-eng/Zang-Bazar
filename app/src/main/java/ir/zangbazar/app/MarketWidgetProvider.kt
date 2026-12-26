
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
        // نمایش فوری ویجت، حتی قبل از دریافت قیمت‌ها
        widgetIds.forEach { id ->
            manager.updateAppWidget(
                id,
                createWidgetViews(context, null)
            )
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

        private const val UNIQUE_WORK_NAME =
            "zang_bazar_widget_refresh"

        private fun createWidgetViews(
            context: Context,
            prices: List<MarketPrice>?
        ): RemoteViews {

            val views = RemoteViews(
                context.packageName,
                R.layout.market_widget
            )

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

                val item = prices?.firstOrNull {
                    it.symbol.equals(symbol, ignoreCase = true)
                }

                val priceText = when {
                    item != null ->
                        formatter.format(item.price) + " تومان"

                    prices == null ->
                        "در انتظار قیمت"

                    symbol == "NOGHRESEA" ->
                        MarketRepository.silverError

                    else ->
                        "دریافت نشد"
                }

                "$name: $priceText"
            }

            views.setTextViewText(
                R.id.widget_prices,
                lines.joinToString("\n")
            )

            val time = SimpleDateFormat(
                "HH:mm",
                Locale.getDefault()
            ).format(Date())

            views.setTextViewText(
                R.id.widget_updated,
                if (prices == null) {
                    "در انتظار دریافت قیمت"
                } else {
                    "آخرین بروزرسانی: $time"
                }
            )

            // باز کردن برنامه با لمس ویجت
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

            // به‌روزرسانی با لمس دکمه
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

            return views
        }

        private fun requestRefresh(context: Context) {
            try {
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()

                val request =
                    OneTimeWorkRequestBuilder<PriceAlertWorker>()
                        .setConstraints(constraints)
                        .build()

                WorkManager.getInstance(context).enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.KEEP,
                    request
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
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

            ids.forEach { id ->
                manager.updateAppWidget(
                    id,
                    createWidgetViews(context, prices)
                )
            }
        }
    }
}
