
package ir.zangbazar.app

data class PriceAlert(
    val id: Long,
    val symbol: String,
    val name: String,
    val targetPrice: Double,
    val direction: AlertDirection,
    val isActive: Boolean = true
)

enum class AlertDirection {
    ABOVE,
    BELOW
}
