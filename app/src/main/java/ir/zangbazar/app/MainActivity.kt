
package ir.zangbazar.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*
import java.text.DecimalFormat
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 180, 65)
    private val backgroundColor = Color.rgb(14, 22, 38)
    private val executor = Executors.newSingleThreadExecutor()
    private val priceViews = mutableMapOf<String, TextView>()

    private lateinit var statusView: TextView
    private lateinit var refreshButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 35, 24, 24)
            setBackgroundColor(backgroundColor)
        }

        val title = TextView(this).apply {
            text = "زنگ بازار"
            textSize = 30f
            setTextColor(gold)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "هشدار هوشمند بازارهای جهانی"
            textSize = 15f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }

        root.addView(title)
        root.addView(subtitle)

        addSpace(root, 25)

        addPriceCard(root, "بیت‌کوین", "BTC / USD")
        addPriceCard(root, "اتریوم", "ETH / USD")
        addPriceCard(root, "انس جهانی طلا", "XAU / USD")

        addSpace(root, 15)

        statusView = TextView(this).apply {
            text = "آماده دریافت قیمت"
            textSize = 14f
            setTextColor(Color.LTGRAY)
            gravity = Gravity.CENTER
        }
        root.addView(statusView)

        refreshButton = Button(this).apply {
            text = "به‌روزرسانی قیمت‌ها"
            textSize = 17f
            setOnClickListener { loadPrices() }
        }

        root.addView(
            refreshButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                60
            )
        )

        addSpace(root, 12)

        val alertButton = Button(this).apply {
            text = "مدیریت هشدارهای قیمت"
            textSize = 17f
            setOnClickListener {
                startActivity(
                    Intent(this@MainActivity, AlertActivity::class.java)
                )
            }
        }

        root.addView(
            alertButton,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                60
            )
        )

        setContentView(root)
        loadPrices()
    }

    private fun addPriceCard(
        root: LinearLayout,
        name: String,
        symbol: String
    ) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 16, 18, 16)
            setBackgroundColor(Color.rgb(29, 42, 62))
        }

        val nameView = TextView(this).apply {
            text = name
            textSize = 19f
            setTextColor(gold)
        }

        val symbolView = TextView(this).apply {
            text = symbol
            textSize = 13f
            setTextColor(Color.LTGRAY)
        }

        val priceView = TextView(this).apply {
            text = "در انتظار دریافت قیمت..."
            textSize = 19f
            setTextColor(Color.WHITE)
        }

        priceViews[symbol.substringBefore(" ")] = priceView

        card.addView(nameView)
        card.addView(symbolView)
        card.addView(priceView)

        val params = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        params.bottomMargin = 14

        root.addView(card, params)
    }

    private fun loadPrices() {
        refreshButton.isEnabled = false
        statusView.text = "در حال دریافت قیمت‌ها..."

        executor.execute {
            try {
                val prices = MarketRepository.getPrices()

                runOnUiThread {
                    val formatter = DecimalFormat("#,##0.00")

                    for (item in prices) {
                        priceViews[item.symbol]?.text =
                            "$" + formatter.format(item.price)
                    }

                    statusView.text = "قیمت‌ها با موفقیت دریافت شدند"
                    refreshButton.isEnabled = true
                }

            } catch (e: Exception) {
                runOnUiThread {
                    statusView.text = "دریافت قیمت ناموفق بود؛ اینترنت را بررسی کنید."
                    refreshButton.isEnabled = true
                }
            }
        }
    }

    private fun addSpace(root: LinearLayout, height: Int) {
        root.addView(
            Space(this),
            LinearLayout.LayoutParams(1, height)
        )
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
