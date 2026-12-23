
package ir.zangbazar.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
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
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    private val priceRows = mutableMapOf<String, TextView>()
    private val changeRows = mutableMapOf<String, TextView>()

    private val assets = listOf(
        Triple("BTC", "بیت‌کوین", "₿"),
        Triple("ETH", "اتریوم", "◆"),
        Triple("GRAM", "گرام", "💎"),
        Triple("USDT", "تتر", "₮"),
        Triple("XAU", "انس جهانی طلا", "Au"),
        Triple("XAG", "انس جهانی نقره", "Ag")
    )

    private val refreshRunnable = object : Runnable {
        override fun run() {
            loadPrices(false)
            handler.postDelayed(this, 5 * 60 * 1000L)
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
        handler.postDelayed(refreshRunnable, 5 * 60 * 1000L)
    }

    override fun onPause() {
        handler.removeCallbacks(refreshRunnable)
        super.onPause()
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
        } else {
            startPriceService()
        }
    }

    private fun startPriceService() {
        val serviceIntent = Intent(
            this,
            PriceMonitorService::class.java
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "شروع پایش قیمت ناموفق بود",
                Toast.LENGTH_LONG
            ).show()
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
                grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                startPriceService()
            } else {
                Toast.makeText(
                    this,
                    "برای دریافت هشدار، اجازه اعلان را فعال کن",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(15, 16, 18))
        }

        val header = TextView(this).apply {
            text = "زنگ بازار"
            textSize = 27f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(15, 25, 15, 18)
        }

        root.addView(header)

        val subtitle = TextView(this).apply {
            text = "قیمت لحظه‌ای بازار"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            setPadding(10, 0, 10, 22)
        }

        root.addView(subtitle)

        val columns = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(15, 12, 15, 12)
        }

        columns.addView(columnText("دارایی", 1f))
        columns.addView(columnText("قیمت (تومان)", 1.4f))
        columns.addView(columnText("تغییر ۲۴ ساعته", 1f))

        root.addView(columns)
        addDivider(root)

        val scroll = ScrollView(this)
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        assets.forEach { asset ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(12, 18, 12, 18)
                setBackgroundColor(Color.rgb(15, 16, 18))
                isClickable = true
                isFocusable = true

                setOnClickListener {
                    startActivity(
                        Intent(
                            this@MainActivity,
                            AlertActivity::class.java
                        )
                    )
                }
            }

            val nameBox = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_VERTICAL
            }

            val name = TextView(this).apply {
                text = "${asset.third}  ${asset.second}"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.WHITE)
            }

            val symbol = TextView(this).apply {
                text = asset.first
                textSize = 12f
                setTextColor(Color.LTGRAY)
            }

            nameBox.addView(name)
            nameBox.addView(symbol)

            row.addView(
                nameBox,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            val price = TextView(this).apply {
                text = "در انتظار قیمت"
                textSize = 14f
                gravity = Gravity.CENTER
                setTextColor(Color.WHITE)
            }

            priceRows[asset.first] = price

            row.addView(
                price,
                LinearLayout.LayoutParams(0, -2, 1.4f)
            )

            val change = TextView(this).apply {
                text = "--"
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(Color.LTGRAY)
            }

            changeRows[asset.first] = change

            row.addView(
                change,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            list.addView(row)
            addDivider(list)
        }

        scroll.addView(list)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val refresh = Button(this).apply {
            text = "به‌روزرسانی قیمت‌ها"
            setOnClickListener { loadPrices(true) }
        }

        root.addView(refresh)

        val alerts = Button(this).apply {
            text = "مدیریت هشدارهای قیمت"
            setOnClickListener {
                startActivity(
                    Intent(
                        this@MainActivity,
                        AlertActivity::class.java
                    )
                )
            }
        }

        root.addView(alerts)

        setContentView(root)
    }

    private fun columnText(
        value: String,
        weight: Float
    ): TextView {
        return TextView(this).apply {
            text = value
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.LTGRAY)
            layoutParams = LinearLayout.LayoutParams(
                0, -2, weight
            )
        }
    }

    private fun addDivider(parent: LinearLayout) {
        val divider = View(this).apply {
            setBackgroundColor(Color.rgb(43, 45, 49))
        }

        parent.addView(
            divider,
            LinearLayout.LayoutParams(-1, 1)
        )
    }

    private fun loadPrices(showMessage: Boolean) {
        if (showMessage) {
            Toast.makeText(
                this,
                "در حال دریافت قیمت‌ها...",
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
                        priceRows[item.symbol]?.text =
                            formatter.format(item.price)

                        val change = changeRows[item.symbol]
                        change?.text = String.format(
                            Locale.US,
                            "%+.2f%%",
                            item.changePercent
                        )

                        change?.setTextColor(
                            if (item.changePercent >= 0)
                                Color.rgb(25, 170, 125)
                            else
                                Color.rgb(230, 65, 75)
                        )
                    }
                }

            } catch (e: Exception) {
                if (showMessage) {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "خطا در دریافت قیمت‌ها",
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
