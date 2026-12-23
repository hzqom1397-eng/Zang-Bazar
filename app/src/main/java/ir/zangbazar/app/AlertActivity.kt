
package ir.zangbazar.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.view.ViewGroup

class AlertActivity : Activity() {

    private val alerts = mutableListOf<PriceAlert>()
    private lateinit var listLayout: LinearLayout
    private lateinit var symbolSpinner: Spinner
    private lateinit var directionSpinner: Spinner
    private lateinit var priceInput: EditText

    private val names = listOf(
        "بیت‌کوین",
        "اتریوم",
        "انس جهانی طلا"
    )

    private val symbols = listOf("BTC", "ETH", "XAU")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        alerts.addAll(AlertStorage.load(this))

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(22, 28, 22, 22)
            setBackgroundColor(Color.rgb(14, 22, 38))
        }

        val title = TextView(this).apply {
            text = "مدیریت هشدارهای قیمت"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(230, 180, 65))
        }

        root.addView(title)

        symbolSpinner = Spinner(this)
        symbolSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            names
        )

        root.addView(symbolSpinner)

        priceInput = EditText(this).apply {
            hint = "قیمت هدف به دلار"
            inputType = 8194
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }

        root.addView(priceInput)

        directionSpinner = Spinner(this)
        directionSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("وقتی قیمت بالاتر رفت", "وقتی قیمت پایین‌تر آمد")
        )

        root.addView(directionSpinner)

        val saveButton = Button(this).apply {
            text = "ذخیره هشدار"
            setOnClickListener {
                saveAlert()
            }
        }

        root.addView(saveButton)

        val listTitle = TextView(this).apply {
            text = "هشدارهای ثبت‌شده"
            textSize = 19f
            setTextColor(Color.WHITE)
        }

        root.addView(listTitle)

        listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(
            listLayout,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)
        refreshList()
    }

    private fun saveAlert() {
        val price = priceInput.text.toString().trim().toDoubleOrNull()

        if (price == null || price <= 0) {
            Toast.makeText(this, "قیمت معتبر وارد کنید", Toast.LENGTH_SHORT).show()
            return
        }

        val index = symbolSpinner.selectedItemPosition
        val direction = if (directionSpinner.selectedItemPosition == 0) {
            AlertDirection.ABOVE
        } else {
            AlertDirection.BELOW
        }

        val alert = PriceAlert(
            id = System.currentTimeMillis(),
            symbol = symbols[index],
            name = names[index],
            targetPrice = price,
            direction = direction
        )

        alerts.add(alert)
        AlertStorage.save(this, alerts)

        priceInput.text.clear()
        refreshList()

        Toast.makeText(this, "هشدار ذخیره شد", Toast.LENGTH_SHORT).show()
    }

    private fun refreshList() {
        listLayout.removeAllViews()

        alerts.forEach { alert ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(5, 10, 5, 10)
            }

            val text = TextView(this).apply {
                val direction = if (alert.direction == AlertDirection.ABOVE) "بالاتر از" else "پایین‌تر از"
                this.text = "${alert.name} | $direction ${alert.targetPrice} دلار"
                textSize = 14f
                setTextColor(Color.WHITE)
            }

            val delete = Button(this).apply {
                this.text = "حذف"
                setOnClickListener {
                    alerts.removeAll { it.id == alert.id }
                    AlertStorage.save(this@AlertActivity, alerts)
                    refreshList()
                }
            }

            row.addView(
                text,
                LinearLayout.LayoutParams(0, -2, 1f)
            )
            row.addView(delete)

            listLayout.addView(row)
        }
    }
}
