package lab05

data class PackageBalance(
    var remainingMinutes: Int,
    var remainingSms: Int,
    var remainingInternetMb: Int
)

fun createPackageBalance(tariff: RatingTariff): PackageBalance = PackageBalance(
    remainingMinutes = tariff.includedMinutes,
    remainingSms = tariff.includedSms,
    remainingInternetMb = tariff.includedInternetMb
)
