
package ir.zangbazar.app

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    private val gold = Color.rgb(230, 180, 65)
    private val backgroundColor = Color.rgb(14, 22, 38)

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

        addSpace(root, 30)

        addPriceCard(root, "بیت‌کوین", "BTC / USD", "در انتظار دریافت قیمت")
        addPriceCard(root, "اتریوم", "ETH / USD", "در انتظار دریافت قیمت")
        addPriceCard(root, "انس جهانی طلا", "XAU / USD", "در انتظار دریافت قیمت")

        addSpace(root, 25)

        val alertButton = Button(this).apply {
            text = "تنظیم هشدار قیمت"
            textSize = 18f
            setOnClickListener {
                Toast.makeText(
                    this@MainActivity,
                    "بخش تنظیم هشدار در مرحله بعد تکمیل می‌شود",
                    Toast.LENGTH_LONG
                ).show()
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
    }

    private fun addPriceCard(
        root: LinearLayout,
        name: String,
        symbol: String,
        price: String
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
            text = price
            textSize = 17f
            setTextColor(Color.WHITE)
        }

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

    private fun addSpace(root: LinearLayout, height: Int) {
        root.addView(
            Space(this),
            LinearLayout.LayoutParams(1, height)
        )
    }
}
