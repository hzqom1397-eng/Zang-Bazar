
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
        connection.setRequestProperty("User-Agent", "ZangBazar/1.0")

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
                        "dayChange", "0"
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

        return result
    }
}
