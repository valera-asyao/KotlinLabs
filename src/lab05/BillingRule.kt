package lab05

import lab03.UsageEvent

interface BillingRule {
    fun supports(event: UsageEvent): Boolean

    fun calculate(
        event: UsageEvent,
        tariff: RatingTariff,
        allowance: PackageBalance
    ): RatingResult
}
