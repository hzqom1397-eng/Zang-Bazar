
package ir.zangbazar.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

class MarketWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        manager: AppWidgetManager,
        widgetIds: IntArray
    ) {
        for (id in widgetIds) {
            showLoading(context, manager, id)
        }
        refreshPrices(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_REFRESH) {
            refreshPrices(context)
        }
    }

    private fun showLoading(
        context: Context,
        manager: AppWidgetManager,
        id: Int
    ) {
        val views = RemoteViews(
            context.packageName,
            R.layout.market_widget
        )

        views.setTextViewText(
            R.id.widget_updated,
            "در حال دریافت..."
        )

        manager.updateAppWidget(id, views)
    }

    companion object {
        const val ACTION_REFRESH =
            "ir.zangbazar.app.ACTION_WIDGET_REFRESH"

        private fun refreshPrices(context: Context) {
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val prices = MarketRepository.getPrices()

                    val names = mapOf(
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
                        val item = prices.find {
                            it.symbol == symbol
                        }

                        val price = if (item != null) {
                            formatter.format(item.price)
                        } else if (symbol == "NOGHRESEA") {
                            MarketRepository.silverError
                        } else {
                            "--"
                        }

                        "$name: $price تومان"
                    }

                    val manager = AppWidgetManager.getInstance(context)
                    val component = ComponentName(
                        context,
                        MarketWidgetProvider::class.java
                    )

                    val ids = manager.getAppWidgetIds(component)

                    for (id in ids) {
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
                            "آخرین بروزرسانی: اکنون"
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

                        val refreshPendingIntent =
                            PendingIntent.getBroadcast(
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

                } catch (_: Exception) {
                    // در صورت خطای شبکه، ویجت حفظ می‌شود.
                }
            }
        }
    }
}
