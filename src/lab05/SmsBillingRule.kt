package lab05

import lab03.SmsEvent
import lab03.UsageEvent

class SmsBillingRule : BillingRule {
    override fun supports(event: UsageEvent): Boolean = event is SmsEvent

    override fun calculate(
        event: UsageEvent,
        tariff: RatingTariff,
        allowance: PackageBalance
    ): RatingResult {
        require(event is SmsEvent) { "Правило тарификации ожидает SMS" }

        val totalUnits = event.messageCount
        val remainingBefore = allowance.remainingSms
        require(remainingBefore >= 0) { "Остаток пакета не может быть отрицательным" }

        val packageUnits = minOf(totalUnits, remainingBefore)
        val paidUnits = totalUnits - packageUnits
        val remainingAfter = remainingBefore - packageUnits
        val unitPrice = tariff.smsPrice
        allowance.remainingSms = remainingAfter

        return RatingResult(
            subscriberId = event.subscriberId,
            serviceType = "SMS",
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
