package lab05

data class RatingResult(
    val subscriberId: Long,
    val serviceType: String,
    val totalUnits: Int,
    val packageUnits: Int,
    val paidUnits: Int,
    val unitPrice: Double,
    val cost: Double,
    val remainingBefore: Int,
    val remainingAfter: Int
)
