package lab05

import lab03.InternetEvent
import lab03.UsageEvent

class InternetBillingRule : BillingRule {
    override fun supports(event: UsageEvent): Boolean = event is InternetEvent

    override fun calculate(
        event: UsageEvent,
        tariff: RatingTariff,
        allowance: PackageBalance
    ): RatingResult {
        require(event is InternetEvent) { "Правило тарификации ожидает интернет-сессию" }

        val totalUnits = event.megabytes
        val remainingBefore = allowance.remainingInternetMb
        require(remainingBefore >= 0) { "Остаток пакета не может быть отрицательным" }

        val packageUnits = minOf(totalUnits, remainingBefore)
        val paidUnits = totalUnits - packageUnits
        val remainingAfter = remainingBefore - packageUnits
        val unitPrice = tariff.internetPricePerMb
        allowance.remainingInternetMb = remainingAfter

        return RatingResult(
            subscriberId = event.subscriberId,
            serviceType = "INTERNET",
            totalUnits = totalUnits,
            packageUnits = packageUnits,
            paidUnits = paidUnits,
            unitPrice = unitPrice,
            cost = paidUnits * unitPrice,
            remainingBefore = remainingBefore,
            remainingAfter = remainingAfter
        )
    }
}
