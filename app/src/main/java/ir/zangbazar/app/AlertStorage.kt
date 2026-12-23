
package ir.zangbazar.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object AlertStorage {

    private const val PREFS = "zang_bazar_alerts"
    private const val KEY = "saved_alerts"

    fun save(context: Context, alerts: List<PriceAlert>) {
        val array = JSONArray()

        alerts.forEach { alert ->
            val item = JSONObject().apply {
                put("id", alert.id)
                put("symbol", alert.symbol)
                put("name", alert.name)
                put("targetPrice", alert.targetPrice)
                put("direction", alert.direction.name)
                put("isActive", alert.isActive)
            }
            array.put(item)
        }

        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, array.toString())
            .apply()
    }

    fun load(context: Context): List<PriceAlert> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "[]") ?: "[]"

        val array = JSONArray(json)
        val alerts = mutableListOf<PriceAlert>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)

            alerts.add(
                PriceAlert(
                    id = item.getLong("id"),
                    symbol = item.getString("symbol"),
                    name = item.getString("name"),
                    targetPrice = item.getDouble("targetPrice"),
                    direction = AlertDirection.valueOf(
                        item.getString("direction")
                    ),
                    isActive = item.getBoolean("isActive")
                )
            )
        }

        return alerts
    }
}
