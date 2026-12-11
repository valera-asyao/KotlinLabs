package lab05

import lab03.CallEvent
import lab03.UsageEvent
import lab2.calculateChargedMinutes

class CallBillingRule : BillingRule {
    override fun supports(event: UsageEvent): Boolean = event is CallEvent

    override fun calculate(
        event: UsageEvent,
        tariff: RatingTariff,
        allowance: PackageBalance
    ): RatingResult {
        require(event is CallEvent) { "Правило тарификации ожидает звонок" }

        val totalUnits = calculateChargedMinutes(event.durationSeconds)
        val remainingBefore = allowance.remainingMinutes
        require(remainingBefore >= 0) { "Остаток пакета не может быть отрицательным" }

        val packageUnits = minOf(totalUnits, remainingBefore)
        val paidUnits = totalUnits - packageUnits
        val remainingAfter = remainingBefore - packageUnits
        val unitPrice = tariff.callPricePerMinute
        allowance.remainingMinutes = remainingAfter

        return RatingResult(
            subscriberId = event.subscriberId,
            serviceType = "CALL",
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
