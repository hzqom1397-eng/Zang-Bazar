
package ir.zangbazar.app

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()
    private val priceViews = mutableMapOf<String, TextView>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestNotificationPermission()
        createScreen()
        loadPrices()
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

    private fun createScreen() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 30, 24, 30)
            setBackgroundColor(0xFF101B35.toInt())
        }

        val title = TextView(this).apply {
            text = "زنگ بازار"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        }

        layout.addView(title)

        addPriceCard(layout, "بیت‌کوین", "BTC")
        addPriceCard(layout, "اتریوم", "ETH")
        addPriceCard(layout, "انس جهانی طلا", "XAU")

        val refreshButton = Button(this).apply {
            text = "به‌روزرسانی قیمت‌ها"
            setOnClickListener { loadPrices() }
        }

        layout.addView(refreshButton)

        val alertButton = Button(this).apply {
            text = "مدیریت هشدارهای قیمت"
            setOnClickListener {
                startActivity(
                    Intent(this@MainActivity, AlertActivity::class.java)
                )
            }
        }

        layout.addView(alertButton)

        setContentView(layout)
    }

    private fun addPriceCard(
        layout: LinearLayout,
        name: String,
        symbol: String
    ) {
        val text = TextView(this).apply {
            text = "$name\nدر حال دریافت قیمت..."
            textSize = 19f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(10, 22, 10, 22)
        }

        priceViews[symbol] = text
        layout.addView(text)
    }

    private fun loadPrices() {
        Toast.makeText(
            this,
            "در حال دریافت قیمت‌ها...",
            Toast.LENGTH_SHORT
        ).show()

        executor.execute {
            try {
                val prices = MarketRepository.getPrices()

                runOnUiThread {
                    prices.forEach { price ->
                        priceViews[price.symbol]?.text =
                            "${price.name}\n${price.price} دلار"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    Toast.makeText(
                        this,
                        "خطا در دریافت قیمت؛ اینترنت را بررسی کن",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        executor.shutdown()
    }
}
