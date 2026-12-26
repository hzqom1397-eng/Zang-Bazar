
package ir.zangbazar.app

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    private val priceRows = mutableMapOf<String, TextView>()
    private val changeRows = mutableMapOf<String, TextView>()

    private lateinit var lastUpdateText: TextView

    private val assets = listOf(
        Triple("BTC", "بیت‌کوین", "₿"),
        Triple("ETH", "اتریوم", "◆"),
        Triple("GRAM", "گرام", "💎"),
        Triple("USDT", "تتر", "₮"),
        Triple("XAU", "انس جهانی طلا", "Au"),
        Triple("XAG", "انس جهانی نقره", "Ag"),
        Triple("NOGHRESEA", "نقره‌سی هر گرم", "Ag")
    )

    private val backgroundColor = Color.rgb(5, 38, 30)
    private val cardColor = Color.rgb(11, 58, 45)
    private val goldColor = Color.rgb(224, 186, 91)
    private val lightGold = Color.rgb(255, 226, 155)
    private val whiteColor = Color.rgb(250, 247, 235)

    private val refreshRunnable = object : Runnable {
        override fun run() {
            loadPrices(false)
            handler.postDelayed(this, 30 * 60 * 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()
        requestNotificationPermission()
    }

    override fun onResume() {
        super.onResume()
        loadPrices(false)
        handler.removeCallbacks(refreshRunnable)
        handler.postDelayed(refreshRunnable, 30 * 60 * 1000L)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshRunnable)
        super.onPause()
    }

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun requestNotificationPermission() {
        if (
            Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                100
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(
            requestCode,
            permissions,
            grantResults
        )

        if (requestCode == 100) {
            if (
                grantResults.isEmpty() ||
                grantResults[0] != PackageManager.PERMISSION_GRANTED
            ) {
                Toast.makeText(
                    this,
                    "برای دریافت هشدار، اجازه اعلان را فعال کن",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun roundedBackground(
        color: Int,
        strokeColor: Int = Color.TRANSPARENT
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(18).toFloat()

            if (strokeColor != Color.TRANSPARENT) {
                setStroke(dp(1), strokeColor)
            }
        }
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(backgroundColor)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }

        val header = TextView(this).apply {
            text = "زنگ بازار"
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(goldColor)
            setPadding(0, dp(12), 0, dp(5))
        }
        root.addView(header)

        val subtitle = TextView(this).apply {
            text = "پایش هوشمند قیمت‌های بازار"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(lightGold)
            setPadding(0, dp(2), 0, dp(12))
        }
        root.addView(subtitle)

        val separator = View(this).apply {
            setBackgroundColor(goldColor)
        }
        root.addView(
            separator,
            LinearLayout.LayoutParams(-1, dp(1))
        )

        val sectionTitle = TextView(this).apply {
            text = "قیمت لحظه‌ای دارایی‌ها"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(whiteColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(15), 0, dp(10))
        }
        root.addView(sectionTitle)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        assets.chunked(2).forEach { pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }

            pair.forEach { asset ->
                row.addView(
                    createAssetCard(asset),
                    LinearLayout.LayoutParams(
                        0,
                        dp(150),
                        1f
                    ).apply {
                        setMargins(dp(4), dp(5), dp(4), dp(5))
                    }
                )
            }

            if (pair.size == 1) {
                row.addView(
                    View(this),
                    LinearLayout.LayoutParams(0, dp(150), 1f)
                )
            }

            grid.addView(row)
        }

        scroll.addView(grid)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        lastUpdateText = TextView(this).apply {
            text = "آخرین بررسی: در انتظار دریافت قیمت"
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(lightGold)
            setPadding(0, dp(8), 0, dp(8))
        }
        root.addView(lastUpdateText)

        val refresh = createGoldButton("⟳   به‌روزرسانی قیمت‌ها") {
            loadPrices(true)
        }

        root.addView(
            refresh,
            LinearLayout.LayoutParams(-1, dp(50)).apply {
                setMargins(0, dp(4), 0, dp(7))
            }
        )

        val widgetButton = createGoldButton(
            "➕   افزودن ویجت زنگ بازار"
        ) {
            addWidgetToHome()
        }

        root.addView(
            widgetButton,
            LinearLayout.LayoutParams(-1, dp(50)).apply {
                setMargins(0, dp(4), 0, dp(7))
            }
        )

        val alerts = createGoldButton("🔔   مدیریت هشدارهای قیمت") {
            startActivity(
                Intent(this, AlertActivity::class.java)
            )
        }

        root.addView(
            alerts,
            LinearLayout.LayoutParams(-1, dp(50)).apply {
                setMargins(0, 0, 0, dp(4))
            }
        )

        setContentView(root)
    }

    // درخواست افزودن ویجت همراه با دریافت تأیید واقعی لانچر
    private fun addWidgetToHome() {

        if (Build.VERSION.SDK_INT < 26) {
            Toast.makeText(
                this,
                "این قابلیت به اندروید ۸ یا بالاتر نیاز دارد",
                Toast.LENGTH_LONG
            ).show()
            return
        }

        try {
            val manager = AppWidgetManager.getInstance(this)

            val provider = ComponentName(
                this,
                MarketWidgetProvider::class.java
            )

            val registered = manager.installedProviders.any {
                it.provider == provider
            }

            if (!registered) {
                Toast.makeText(
                    this,
                    "ویجت در سیستم اندروید ثبت نشده است",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            if (!manager.isRequestPinAppWidgetSupported) {
                Toast.makeText(
                    this,
                    "لانچر گوشی افزودن مستقیم ویجت را پشتیبانی نمی‌کند",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            val callbackIntent = Intent(
                this,
                WidgetPinReceiver::class.java
            )

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= 31) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }

            val callback = PendingIntent.getBroadcast(
                this,
                777,
                callbackIntent,
                flags
            )

            val accepted = manager.requestPinAppWidget(
                provider,
                null,
                callback
            )

            Toast.makeText(
                this,
                if (accepted) {
                    "درخواست ارسال شد؛ منتظر تأیید لانچر هستیم"
                } else {
                    "لانچر درخواست را نپذیرفت"
                },
                Toast.LENGTH_LONG
            ).show()

        } catch (e: Exception) {
            Toast.makeText(
                this,
                "خطای ویجت: ${e.message ?: "نامشخص"}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun createAssetCard(
        asset: Triple<String, String, String>
    ): LinearLayout {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(7), dp(8), dp(7), dp(8))
            background = roundedBackground(cardColor, goldColor)
            isClickable = true
            isFocusable = true

            setOnClickListener {
                startActivity(
                    Intent(
                        this@MainActivity,
                        AlertActivity::class.java
                    ).putExtra("selected_symbol", asset.first)
                )
            }
        }

        val icon = TextView(this).apply {
            text = asset.third
            textSize = 23f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(goldColor)
        }
        card.addView(icon)

        val name = TextView(this).apply {
            text = asset.second
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(whiteColor)
            setPadding(0, dp(3), 0, dp(2))
        }
        card.addView(name)

        val symbol = TextView(this).apply {
            text = asset.first
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(lightGold)
        }
        card.addView(symbol)

        val price = TextView(this).apply {
            text = "در انتظار قیمت"
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(goldColor)
            setPadding(0, dp(7), 0, dp(2))
            maxLines = 2
        }

        priceRows[asset.first] = price
        card.addView(price)

        val change = TextView(this).apply {
            text = "--"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(lightGold)
        }

        changeRows[asset.first] = change
        card.addView(change)

        return card
    }

    private fun createGoldButton(
        title: String,
        action: () -> Unit
    ): Button {
        return Button(this).apply {
            text = title
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.rgb(38, 40, 20))
            background = roundedBackground(goldColor)
            setOnClickListener { action() }
        }
    }

    private fun loadPrices(showMessage: Boolean) {
        priceRows["NOGHRESEA"]?.apply {
            text = "در حال بررسی سایت..."
            setTextColor(goldColor)
        }

        if (showMessage) {
            Toast.makeText(
                this,
                "در حال دریافت قیمت‌های واقعی بازار...",
                Toast.LENGTH_SHORT
            ).show()
        }

        executor.execute {
            try {
                val prices = MarketRepository.getPrices()

                runOnUiThread {
                    val formatter = NumberFormat.getNumberInstance(
                        Locale("fa", "IR")
                    )

                    prices.forEach { item ->
                        priceRows[item.symbol]?.apply {
                            text = formatter.format(item.price) + " تومان"
                            setTextColor(goldColor)
                        }

                        val change = changeRows[item.symbol]

                        change?.text = String.format(
                            Locale.US,
                            "%+.2f%%",
                            item.changePercent
                        )

                        change?.setTextColor(
                            if (item.changePercent >= 0) {
                                Color.rgb(90, 220, 155)
                            } else {
                                Color.rgb(255, 105, 105)
                            }
                        )
                    }

                    val silverReceived = prices.any {
                        it.symbol == "NOGHRESEA"
                    }

                    if (!silverReceived) {
                        priceRows["NOGHRESEA"]?.apply {
                            text = "خطا: ${MarketRepository.silverError}"
                            setTextColor(Color.rgb(255, 120, 120))
                        }

                        changeRows["NOGHRESEA"]?.apply {
                            text = "قیمت دریافت نشد"
                            setTextColor(Color.rgb(255, 120, 120))
                        }
                    }

                    val time = SimpleDateFormat(
                        "HH:mm:ss",
                        Locale("fa", "IR")
                    ).format(Date())

                    lastUpdateText.text =
                        "آخرین بررسی قیمت‌ها: $time"
                }

            } catch (e: Exception) {
                runOnUiThread {
                    priceRows["NOGHRESEA"]?.apply {
                        text = "خطا: ${e.message ?: "نامشخص"}"
                        setTextColor(Color.rgb(255, 120, 120))
                    }

                    if (showMessage) {
                        Toast.makeText(
                            this,
                            "خطا در دریافت قیمت‌ها؛ اتصال اینترنت را بررسی کن",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(refreshRunnable)
        executor.shutdown()
        super.onDestroy()
    }
}
