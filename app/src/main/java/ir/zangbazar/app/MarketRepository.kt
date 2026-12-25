
package ir.zangbazar.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class MarketPrice(
    val name: String,
    val symbol: String,
    val price: Double,
    val changePercent: Double = 0.0
)

object MarketRepository {

    @Volatile
    var silverError: String = "هنوز بررسی نشده"

    private fun request(urlString: String): String {
        var currentUrl = urlString
        val visited = mutableSetOf<String>()
        val history = mutableListOf<String>()

        for (step in 0..10) {
            val normalized = currentUrl.trim().lowercase(Locale.ROOT)

            if (!visited.add(normalized)) {
                throw Exception(
                    "حلقه انتقال: ${history.joinToString(" -> ")}"
                )
            }

            val connection = URL(currentUrl)
                .openConnection() as HttpURLConnection

            connection.requestMethod = "GET"
            connection.connectTimeout = 20000
            connection.readTimeout = 20000
            connection.instanceFollowRedirects = false

            connection.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36"
            )
            connection.setRequestProperty(
                "Accept",
                "text/html,application/xhtml+xml,application/json,*/*"
            )
            connection.setRequestProperty(
                "Accept-Language",
                "fa-IR,fa;q=0.9,en-US;q=0.8,en;q=0.7"
            )
            connection.setRequestProperty("Connection", "close")

            try {
                val code = connection.responseCode

                if (code in listOf(301, 302, 303, 307, 308)) {
                    val location = connection.getHeaderField("Location")

                    if (location.isNullOrBlank()) {
                        throw Exception(
                            "HTTP $code بدون Location | آدرس: $currentUrl"
                        )
                    }

                    val nextUrl = URL(URL(currentUrl), location).toString()

                    history.add("$code | $currentUrl -> $nextUrl")

                    if (code == 307) {
                        throw Exception("مقصد انتقال: $nextUrl")
                    }

                    currentUrl = nextUrl
                    continue
                }

                if (code != 200) {
                    throw Exception(
                        "HTTP $code\nآدرس: $currentUrl\nانتقال‌ها: ${history.joinToString(" -> ")}"
                    )
                }

                return connection.inputStream
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }

            } finally {
                connection.disconnect()
            }
        }

        throw Exception(
            "تعداد انتقال بیش از حد: ${history.joinToString(" -> ")}"
        )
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
                Regex(
                    "<script[^>]*>[\\s\\S]*?</script>",
                    RegexOption.IGNORE_CASE
                ),
                " "
            )
            .replace(
                Regex(
                    "<style[^>]*>[\\s\\S]*?</style>",
                    RegexOption.IGNORE_CASE
                ),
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

        val patterns = listOf(
            Regex(
                """قیمت\s*نقره[\s\S]{0,100}?([0-9][0-9,٬٫.]*)\s*تومان"""
            ),
            Regex(
                """قیمت\s*الان\s*[:：]?\s*([0-9][0-9,٬٫.]*)\s*تومان"""
            )
        )

        for (pattern in patterns) {
            val match = pattern.find(normalized) ?: continue

            val price = match.groupValues[1]
                .replace(",", "")
                .replace("٬", "")
                .replace("٫", ".")
                .toDoubleOrNull()

            if (price != null && price > 0) {
                return price
            }
        }

        throw Exception("قیمت در متن صفحه پیدا نشد")
    }

    private fun getSilverPrice(): Double {
        silverError = "در حال دریافت قیمت"

        try {
            val html = request(
                "https://noghresea.ir/silver-price"
            )

            if (html.isBlank()) {
                throw Exception("پاسخ سایت خالی است")
            }

            return extractSilverPrice(cleanHtml(html))

        } catch (e: Exception) {
            silverError =
                e.message ?: e.javaClass.simpleName
            throw e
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

        fun addMetal(symbol: String, name: String) {
            val metal = JSONObject(
                request("https://api.gold-api.com/price/$symbol")
            )

            result.add(
                MarketPrice(
                    name = name,
                    symbol = symbol,
                    price = metal.getDouble("price") * usdt,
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

            silverError = "قیمت با موفقیت دریافت شد"

        } catch (_: Exception) {
            // خطا برای نمایش روی کارت نگهداری می‌شود.
        }

        return result
    }
}
