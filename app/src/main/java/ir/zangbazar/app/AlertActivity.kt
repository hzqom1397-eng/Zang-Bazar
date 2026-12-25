
package ir.zangbazar.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.text.InputType
import java.text.NumberFormat
import java.util.Locale
import java.util.concurrent.Executors

class AlertActivity : Activity() {

    private val assets = listOf(
        "بیت‌کوین (BTC)" to "BTC",
        "اتریوم (ETH)" to "ETH",
        "گرام (GRAM)" to "GRAM",
        "تتر (USDT)" to "USDT",
        "انس طلا (XAU)" to "XAU",
        "انس نقره (XAG)" to "XAG",
        "نقره‌سی هر گرم" to "NOGHRESEA"
    )

    private val bg = Color.rgb(5, 38, 30)
    private val card = Color.rgb(11, 58, 45)
    private val gold = Color.rgb(224, 186, 91)
    private val paleGold = Color.rgb(255, 226, 155)
    private val white = Color.rgb(250, 247, 235)

    private val executor = Executors.newSingleThreadExecutor()
    private val currentPrices = mutableMapOf<String, Double>()

    private lateinit var listLayout: LinearLayout
    private lateinit var pricesLayout: LinearLayout
    private lateinit var assetSpinner: Spinner
    private lateinit var directionSpinner: Spinner
    private lateinit var priceInput: EditText
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()

        val selectedSymbol =
            intent.getStringExtra("selected_symbol")

        val selectedIndex =
            assets.indexOfFirst { it.second == selectedSymbol }

        if (selectedIndex >= 0) {
            assetSpinner.setSelection(selectedIndex)
        }

        refreshAlerts()
        refreshCurrentPrices()
    }

    private fun dp(value: Int) =
        (value * resources.displayMetrics.density).toInt()

    private fun rounded(
        color: Int,
        stroke: Int = Color.TRANSPARENT
    ): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(16).toFloat()

            if (stroke != Color.TRANSPARENT) {
                setStroke(dp(1), stroke)
            }
        }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(14))
            setBackgroundColor(bg)
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = true
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val title = TextView(this).apply {
            text = "مدیریت هشدارهای قیمت"
            textSize = 24f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(gold)
            setPadding(0, dp(5), 0, dp(12))
        }
        content.addView(title)

        content.addView(sectionLabel("قیمت فعلی دارایی‌ها"))

        pricesLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded(card, gold)
            setPadding(dp(12), dp(8), dp(12), dp(8))
        }
        content.addView(pricesLayout)

        statusText = TextView(this).apply {
            text = "در حال دریافت قیمت‌ها..."
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(paleGold)
            setPadding(0, dp(5), 0, dp(8))
        }
        content.addView(statusText)

        content.addView(sectionLabel("ثبت هشدار جدید"))

        assetSpinner = Spinner(this).apply {
            adapter = themedAdapter(assets.map { it.first })
        }

        content.addView(label("انتخاب دارایی"))
        content.addView(assetSpinner)

        directionSpinner = Spinner(this).apply {
            adapter = themedAdapter(
                listOf(
                    "وقتی قیمت بالاتر رفت",
                    "وقتی قیمت پایین‌تر آمد"
                )
            )
        }

        content.addView(label("نوع هشدار"))
        content.addView(directionSpinner)

        priceInput = EditText(this).apply {
            hint = "قیمت هدف به تومان"
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL
            textSize = 16f
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(paleGold)
            background = rounded(card, gold)
            setPadding(dp(12), dp(10), dp(12), dp(10))
        }

        content.addView(label("قیمت هدف"))
        content.addView(
            priceInput,
            LinearLayout.LayoutParams(-1, dp(52))
        )

        val saveButton = goldButton("ثبت هشدار") {
            saveAlert()
        }

        content.addView(
            saveButton,
            LinearLayout.LayoutParams(-1, dp(50)).apply {
                topMargin = dp(12)
            }
        )

        content.addView(sectionLabel("هشدارهای ثبت‌شده"))

        listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        content.addView(listLayout)

        scroll.addView(content)

        root.addView(
            scroll,
            LinearLayout.LayoutParams(-1, 0, 1f)
        )

        val refreshButton = goldButton("⟳  به‌روزرسانی قیمت‌ها") {
            refreshCurrentPrices()
        }

        root.addView(
            refreshButton,
            LinearLayout.LayoutParams(-1, dp(46)).apply {
                topMargin = dp(8)
            }
        )

        setContentView(root)
    }

    private fun themedAdapter(
        items: List<String>
    ): ArrayAdapter<String> {

        return object : ArrayAdapter<String>(
            this,
            android.R.layout.simple_spinner_item,
            items
        ) {

            override fun getView(
                position: Int,
                convertView: View?,
                parent: android.view.ViewGroup
            ): View {
                return (super.getView(
                    position,
                    convertView,
                    parent
                ) as TextView).apply {
                    setTextColor(white)
                    textSize = 15f
                }
            }

            override fun getDropDownView(
                position: Int,
                convertView: View?,
                parent: android.view.ViewGroup
            ): View {
                return (super.getDropDownView(
                    position,
                    convertView,
                    parent
                ) as TextView).apply {
                    setTextColor(white)
                    setBackgroundColor(card)
                    setPadding(
                        dp(12),
                        dp(10),
                        dp(12),
                        dp(10)
                    )
                }
            }
        }.also {
            it.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )
        }
    }

    private fun sectionLabel(value: String) =
        TextView(this).apply {
            text = value
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(white)
            setPadding(0, dp(14), 0, dp(8))
        }

    private fun label(value: String) =
        TextView(this).apply {
            text = value
            textSize = 14f
            setTextColor(paleGold)
            setPadding(0, dp(10), 0, dp(5))
        }

    private fun goldButton(
        value: String,
        action: () -> Unit
    ) =
        Button(this).apply {
            text = value
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            setTextColor(Color.rgb(38, 40, 20))
            background = rounded(gold)
            setOnClickListener { action() }
        }

    private fun parsePrice(raw: String): Double? {
        val normalized = raw
            .replace('۰', '0').replace('۱', '1')
            .replace('۲', '2').replace('۳', '3')
            .replace('۴', '4').replace('۵', '5')
            .replace('۶', '6').replace('۷', '7')
            .replace('۸', '8').replace('۹', '9')
            .replace('٠', '0').replace('١', '1')
            .replace('٢', '2').replace('٣', '3')
            .replace('٤', '4').replace('٥', '5')
            .replace('٦', '6').replace('٧', '7')
            .replace('٨', '8').replace('٩', '9')
            .replace(",", "")
            .replace("٬", "")
            .replace("٫", ".")
            .trim()

        return normalized.toDoubleOrNull()
    }

    private fun saveAlert() {
        val target = parsePrice(
            priceInput.text.toString()
        )

        if (target == null || target <= 0) {
            Toast.makeText(
                this,
                "قیمت هدف را درست وارد کن",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val selected =
            assets[assetSpinner.selectedItemPosition]

        val direction =
            if (directionSpinner.selectedItemPosition == 0) {
                AlertDirection.ABOVE
            } else {
                AlertDirection.BELOW
            }

        val alerts =
            AlertStorage.load(this).toMutableList()

        alerts.add(
            PriceAlert(
                id = System.currentTimeMillis(),
                symbol = selected.second,
                name = selected.first,
                targetPrice = target,
                direction = direction,
                isActive = true
            )
        )

        AlertStorage.save(this, alerts)
        priceInput.text.clear()
        refreshAlerts()

        Toast.makeText(
            this,
            "هشدار با موفقیت ثبت شد",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun refreshCurrentPrices() {
        statusText.text =
            "در حال دریافت قیمت‌های واقعی بازار..."

        executor.execute {
            try {
                val prices = MarketRepository.getPrices()

                runOnUiThread {
                    currentPrices.clear()

                    prices.forEach {
                        currentPrices[it.symbol] = it.price
                    }

                    renderCurrentPrices()

                    statusText.text =
                        "قیمت‌ها با موفقیت به‌روزرسانی شدند"

                    refreshAlerts()
                }

            } catch (_: Exception) {
                runOnUiThread {
                    statusText.text =
                        "دریافت قیمت ناموفق بود؛ اتصال اینترنت را بررسی کن"

                    renderCurrentPrices()
                }
            }
        }
    }

    private fun formatMoney(value: Double): String {
        return NumberFormat.getNumberInstance(
            Locale("fa", "IR")
        ).format(value.toLong()) + " تومان"
    }

    private fun renderCurrentPrices() {
        pricesLayout.removeAllViews()

        assets.forEachIndexed { index, asset ->

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(5), 0, dp(5))
            }

            val name = TextView(this).apply {
                text = asset.first
                textSize = 13f
                setTextColor(white)
            }

            val price = TextView(this).apply {
                text = currentPrices[asset.second]
                    ?.let { formatMoney(it) }
                    ?: "ناموجود"

                textSize = 13f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(gold)
                gravity = Gravity.END
            }

            row.addView(
                name,
                LinearLayout.LayoutParams(0, -2, 1f)
            )

            row.addView(
                price,
                LinearLayout.LayoutParams(0, -2, 1.5f)
            )

            pricesLayout.addView(row)

            if (index != assets.lastIndex) {
                pricesLayout.addView(
                    View(this).apply {
                        setBackgroundColor(
                            Color.rgb(40, 92, 72)
                        )
                    },
                    LinearLayout.LayoutParams(-1, dp(1))
                )
            }
        }
    }

    private fun refreshAlerts() {
        if (!::listLayout.isInitialized) return

        listLayout.removeAllViews()

        val alerts = AlertStorage.load(this)

        if (alerts.isEmpty()) {
            listLayout.addView(
                TextView(this).apply {
                    text = "هنوز هشداری ثبت نشده است"
                    textSize = 14f
                    setTextColor(paleGold)
                    gravity = Gravity.CENTER
                    setPadding(
                        dp(10),
                        dp(20),
                        dp(10),
                        dp(20)
                    )
                }
            )
            return
        }

        alerts.sortedByDescending { it.id }.forEach { alert ->

            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(
                    dp(14),
                    dp(12),
                    dp(14),
                    dp(12)
                )
                background = rounded(card, gold)
            }

            val directionText =
                if (alert.direction == AlertDirection.ABOVE) {
                    "بالاتر از"
                } else {
                    "پایین‌تر از"
                }

            val current = currentPrices[alert.symbol]

            val status =
                if (alert.isActive) "فعال" else "انجام‌شده"

            val info = TextView(this).apply {
                text = buildString {
                    append(alert.name)
                    append("\nقیمت فعلی: ")
                    append(
                        current?.let { formatMoney(it) }
                            ?: "در حال دریافت..."
                    )
                    append("\nقیمت هدف: ")
                    append(formatMoney(alert.targetPrice))
                    append("\nشرط: ")
                    append(directionText)
                    append("\nوضعیت: ")
                    append(status)
                }

                textSize = 14f
                setLineSpacing(dp(3).toFloat(), 1f)
                setTextColor(white)
            }

            item.addView(info)

            val deleteButton = goldButton("حذف هشدار") {
                val updated =
                    AlertStorage.load(this@AlertActivity)
                        .filterNot { it.id == alert.id }

                AlertStorage.save(
                    this@AlertActivity,
                    updated
                )

                refreshAlerts()
            }

            item.addView(
                deleteButton,
                LinearLayout.LayoutParams(-1, dp(44)).apply {
                    topMargin = dp(10)
                }
            )

            listLayout.addView(
                item,
                LinearLayout.LayoutParams(-1, -2).apply {
                    bottomMargin = dp(10)
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()

        if (::listLayout.isInitialized) {
            refreshAlerts()
            refreshCurrentPrices()
        }
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}
