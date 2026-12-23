
package ir.zangbazar.app

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class MarketPrice(
    val name: String,
    val symbol: String,
    val price: Double
)

object MarketRepository {

    private fun request(urlString: String): String {
        val connection = URL(urlString).openConnection()
                as HttpURLConnection

        connection.requestMethod = "GET"
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty(
            "User-Agent",
            "ZangBazar/1.0"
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

    fun getPrices(): List<MarketPrice> {

        val result = mutableListOf<MarketPrice>()

        val cryptoUrl =
            "https://api.coingecko.com/api/v3/simple/price" +
            "?ids=bitcoin,ethereum&vs_currencies=usd"

        val cryptoJson = JSONObject(request(cryptoUrl))

        result.add(
            MarketPrice(
                "بیت‌کوین",
                "BTC",
                cryptoJson.getJSONObject("bitcoin")
                    .getDouble("usd")
            )
        )

        result.add(
            MarketPrice(
                "اتریوم",
                "ETH",
                cryptoJson.getJSONObject("ethereum")
                    .getDouble("usd")
            )
        )

        val goldJson = JSONObject(
            request("https://api.gold-api.com/price/XAU")
        )

        result.add(
            MarketPrice(
                "انس جهانی طلا",
                "XAU",
                goldJson.getDouble("price")
            )
        )

        return result
    }
}
