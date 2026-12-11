package lab05

data class RatingTariff(
    val name: String,
    val callPricePerMinute: Double,
    val smsPrice: Double,
    val internetPricePerMb: Double,
    val includedMinutes: Int,
    val includedSms: Int,
    val includedInternetMb: Int
)
