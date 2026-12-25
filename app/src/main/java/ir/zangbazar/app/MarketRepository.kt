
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
        connection.connectTimeout = 20000
        connection.readTimeout = 20000
        connection.instanceFollowRedirects = true

        connection.setRequestProperty(
            "User-Agent",
            "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36"
        )
        connection.setRequestProperty(
            "Accept",
            "text/html,application/json,*/*"
        )
        connection.setRequestProperty(
            "Accept-Language",
            "fa-IR,fa;q=0.9,en;q=0.8"
        )

        try {
            if (connection.responseCode != 200) {
                throw Exception("خطای دریافت اطلاعات")
            }

            return connection.inputStream
                .bufferedReader(Charsets.UTF_8)
                .use { it.readText() }

        } finally {
            connection.disconnect()
        }
    }

    private fun normalizeDigits(value: String): String {
        return value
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
    }

    private fun cleanHtml(html: String): String {
        return html
            .replace(
                Regex("<script[^>]*>[\\s\\S]*?</script>"),
                " "
            )
            .replace(
                Regex("<style[^>]*>[\\s\\S]*?</style>"),
                " "
            )
            .replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ")
            .replace("&#160;", " ")
            .replace("&zwnj;", " ")
            .replace("&#8204;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
    }

    private fun extractSilverPrice(text: String): Double {
        val normalized = normalizeDigits(text)

        val pattern = Regex(
            """قیمت\s*نقره[\u200c\s]*(?:\([^)]*گرم[^)]*\))?[\u200c\s:：]*([0-9][0-9,٬٫.]*)\s*تومان"""
        )

        val matches = pattern.findAll(normalized).toList()

        val priceText = matches.lastOrNull()
            ?.groupValues
            ?.get(1)
            ?: throw Exception("قیمت نقره پیدا نشد")

        val price = priceText
            .replace(",", "")
            .replace("٬", "")
            .replace("٫", ".")
            .toDoubleOrNull()
            ?: throw Exception("قیمت نامعتبر است")

        if (price <= 0) {
            throw Exception("قیمت نقره معتبر نیست")
        }

        return price
    }

    // منبع اول: سایت رسمی نقره‌سی
    private fun getSilverPriceFromWebsite(): Double {
        val html = request(
            "https://noghresea.ir/silver-price"
        )

        return extractSilverPrice(cleanHtml(html))
    }

    // منبع دوم: آخرین پیام کانال رسمی نقره‌سی
    private fun getSilverPriceFromTelegram(): Double {
        val html = request(
            "https://t.me/s/noghresea_ir"
        )

        return extractSilverPrice(cleanHtml(html))
    }

    // ابتدا سایت و در صورت خطا کانال رسمی
    private fun getSilverPrice(): Double {
        return try {
            getSilverPriceFromWebsite()
        } catch (_: Exception) {
            getSilverPriceFromTelegram()
        }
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

        try {
            val silverPrice = getSilverPrice()

            result.add(
                MarketPrice(
                    name = "نقره‌سی هر گرم",
                    symbol = "NOGHRESEA",
                    price = silverPrice,
                    changePercent = 0.0
                )
            )
        } catch (_: Exception) {
            // اگر هر دو منبع در دسترس نبودند،
            // قیمت سایر دارایی‌ها همچنان نمایش داده می‌شود.
        }

        return result
    }
}
