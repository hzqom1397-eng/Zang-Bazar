
package ir.zangbazar.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import android.text.InputType

class AlertActivity : Activity() {

    private val assets = listOf(
        "بیت‌کوین (BTC)" to "BTC",
        "اتریوم (ETH)" to "ETH",
        "گرام (GRAM)" to "GRAM",
        "تتر (USDT)" to "USDT",
        "انس طلا (XAU)" to "XAU",
        "انس نقره (XAG)" to "XAG"
    )

    private lateinit var listLayout: LinearLayout
    private lateinit var assetSpinner: Spinner
    private lateinit var directionSpinner: Spinner
    private lateinit var priceInput: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        createScreen()
        refreshAlerts()
    }

    private fun createScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20, 25, 20, 20)
            setBackgroundColor(Color.rgb(15, 16, 18))
        }

        val title = TextView(this).apply {
            text = "مدیریت هشدارهای قیمت"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
        }

        root.addView(title)

        val assetNames = assets.map { it.first }

        assetSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@AlertActivity,
                android.R.layout.simple_spinner_dropdown_item,
                assetNames
            )
        }

        root.addView(label("انتخاب دارایی"))
        root.addView(assetSpinner)

        directionSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@AlertActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("وقتی قیمت بالاتر رفت", "وقتی قیمت پایین‌تر آمد")
            )
        }

        root.addView(label("نوع هشدار"))
        root.addView(directionSpinner)

        priceInput = EditText(this).apply {
            hint = "قیمت هدف به تومان"
            inputType = InputType.TYPE_CLASS_NUMBER or
                InputType.TYPE_NUMBER_FLAG_DECIMAL
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
        }

        root.addView(label("قیمت هدف"))
        root.addView(priceInput)

        val saveButton = Button(this).apply {
            text = "ثبت هشدار"
            setOnClickListener { saveAlert() }
        }

        root.addView(saveButton)

        val heading = TextView(this).apply {
            text = "هشدارهای ثبت‌شده"
            textSize = 20f
            setTextColor(Color.WHITE)
            setPadding(0, 25, 0, 12)
        }

        root.addView(heading)

        val scroll = ScrollView(this)
        listLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        scroll.addView(listLayout)

        root.addView(
            scroll,
            LinearLayout.LayoutParams( -1, 0, 1f)
        )

        setContentView(root)
    }

    private fun label(value: String): TextView {
        return TextView(this).apply {
            text = value
            textSize = 15f
            setTextColor(Color.LTGRAY)
            setPadding(0, 15, 0, 5)
        }
    }

    private fun saveAlert() {
        val target = priceInput.text.toString().toDoubleOrNull()

        if (target == null || target <= 0) {
            Toast.makeText(
                this,
                "قیمت هدف را درست وارد کن",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val selectedAsset = assets[assetSpinner.selectedItemPosition]

        val direction =
            if (directionSpinner.selectedItemPosition == 0)
                AlertDirection.ABOVE
            else
                AlertDirection.BELOW

        val alerts = AlertStorage.load(this).toMutableList()

        alerts.add(
            PriceAlert(
                id = System.currentTimeMillis(),
                symbol = selectedAsset.second,
                name = selectedAsset.first,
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

    private fun refreshAlerts() {
        listLayout.removeAllViews()

        val alerts = AlertStorage.load(this)

        if (alerts.isEmpty()) {
            val empty = TextView(this).apply {
                text = "هنوز هشداری ثبت نشده است"
                setTextColor(Color.LTGRAY)
                gravity = Gravity.CENTER
                setPadding(10, 25, 10, 25)
            }
            listLayout.addView(empty)
            return
        }

        alerts.forEach { alert ->

            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(12, 12, 12, 12)
                setBackgroundColor(Color.rgb(30, 32, 36))
            }

            val directionText =
                if (alert.direction == AlertDirection.ABOVE)
                    "بالاتر از"
                else
                    "پایین‌تر از"

            val info = TextView(this).apply {
                text = "${alert.name}\n" +
                    "قیمت هدف: ${alert.targetPrice} تومان\n" +
                    "شرط: $directionText\n" +
                    if (alert.isActive) "وضعیت: فعال" else "وضعیت: انجام‌شده"

                textSize = 15f
                setTextColor(Color.WHITE)
            }

            item.addView(info)

            val deleteButton = Button(this).apply {
                text = "حذف هشدار"
                setOnClickListener {
                    val updated = AlertStorage.load(this@AlertActivity)
                        .filterNot { it.id == alert.id }

                    AlertStorage.save(this@AlertActivity, updated)
                    refreshAlerts()
                }
            }

            item.addView(deleteButton)
            listLayout.addView(item)

            val divider = TextView(this).apply {
                setBackgroundColor(Color.DKGRAY)
                height = 1
            }

            listLayout.addView(divider)
        }
    }
}
