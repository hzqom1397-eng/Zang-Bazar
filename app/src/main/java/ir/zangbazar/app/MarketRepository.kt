
package ir.zangbazar.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class MarketPrice(
    val name: String,
    val symbol: String,
    val price: Double,
    val changePercent: Double = 0.0
)

object MarketRepository {

    private fun request(urlString: String): String {
        val connection = URL(urlString)
            .openConnection() as HttpURLConnection

        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"
        )

        try {
            if (connection.responseCode != 200) {
                throw Exception("خطا در دریافت قیمت")
            }

            return connection.inputStream
                .bufferedReader()
                .use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun normalizeDigits(value: String): String {
        return value
            .replace('۰', '0')
            .replace('۱', '1')
            .replace('۲', '2')
            .replace('۳', '3')
            .replace('۴', '4')
            .replace('۵', '5')
            .replace('۶', '6')
            .replace('۷', '7')
            .replace('۸', '8')
            .replace('۹', '9')
            .replace('٠', '0')
            .replace('١', '1')
            .replace('٢', '2')
            .replace('٣', '3')
            .replace('٤', '4')
            .replace('٥', '5')
            .replace('٦', '6')
            .replace('٧', '7')
            .replace('٨', '8')
            .replace('٩', '9')
    }

    private fun getNoghreseaPrice(): Double {
        val html = request(
            "https://noghresea.ir/silver-price"
        )

        val text = normalizeDigits(
            html.replace(Regex("<[^>]*>"), " ")
                .replace("&nbsp;", " ")
                .replace("&#160;", " ")
        )

        val patterns = listOf(
            Regex(
                """قیمت\s*نقره\s*\(گرم\)\s*([0-9,٬]+)\s*تومان"""
            ),
            Regex(
                """نرخ\s*فعلی\s*[:：]?\s*([0-9,٬]+)\s*تومان"""
            ),
            Regex(
                """قیمت\s*نقره\s*[:：]?\s*([0-9,٬]+)\s*تومان"""
            )
        )

        for (pattern in patterns) {
            val match = pattern.find(text)
            val rawPrice = match?.groupValues?.getOrNull(1)

            val price = rawPrice
                ?.replace(",", "")
                ?.replace("٬", "")
                ?.toDoubleOrNull()

            if (price != null && price > 0) {
                return price
            }
        }

        throw Exception("قیمت نقره‌سی پیدا نشد")
    }

    fun getPrices(): List<MarketPrice> {
        val result = mutableListOf<MarketPrice>()

        val nobitexUrl =
            "https://apiv2.nobitex.ir/market/stats" +
            "?srcCurrency=btc,eth,gram,usdt&dstCurrency=rls"

        val json = JSONObject(request(nobitexUrl))
        val stats = json.getJSONObject("stats")

        fun addCrypto(
            key: String,
            name: String,
            symbol: String
        ) {
            if (!stats.has(key)) return

            val item = stats.getJSONObject(key)

            result.add(
                MarketPrice(
                    name = name,
                    symbol = symbol,
                    price = item.getString("latest").toDouble() / 10.0,
                    changePercent = item.optString(
                        "dayChange",
                        "0"
                    ).toDoubleOrNull() ?: 0.0
                )
            )
        }

        addCrypto("btc-rls", "بیت‌کوین", "BTC")
        addCrypto("eth-rls", "اتریوم", "ETH")
        addCrypto("gram-rls", "گرام", "GRAM")
        addCrypto("usdt-rls", "تتر", "USDT")

        val usdt = stats.optJSONObject("usdt-rls")
            ?.optString("latest")
            ?.toDoubleOrNull()
            ?.div(10.0)
            ?: throw Exception("قیمت تتر دریافت نشد")

        fun addMetal(
            symbol: String,
            name: String
        ) {
            val metal = JSONObject(
                request("https://api.gold-api.com/price/$symbol")
            )

            val usdPrice = metal.getDouble("price")

            result.add(
                MarketPrice(
                    name = name,
                    symbol = symbol,
                    price = usdPrice * usdt,
                    changePercent = metal.optDouble("chp", 0.0)
                )
            )
        }

        addMetal("XAU", "انس جهانی طلا")
        addMetal("XAG", "انس جهانی نقره")

        // قیمت پایه هر گرم نقره از سایت نقره‌سی
        // بدون افزودن کارمزد
        try {
            val silverPrice = getNoghreseaPrice()

            result.add(
                MarketPrice(
                    name = "نقره‌سی هر گرم",
                    symbol = "NOGHRESEA",
                    price = silverPrice,
                    changePercent = 0.0
                )
            )
        } catch (_: Exception) {
            // اختلال نقره‌سی نباید دریافت سایر قیمت‌ها را متوقف کند.
        }

        return result
    }
}
