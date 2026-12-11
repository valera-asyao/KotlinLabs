package lab05

import lab03.UsageEvent

class RatingEngine(private val rules: List<BillingRule>) {
    fun rate(event: UsageEvent, tariff: RatingTariff, allowance: PackageBalance): RatingResult {
        val rule = rules.firstOrNull { it.supports(event) }
            ?: error("Не найдено правило тарификации для ${event.javaClass.simpleName}")
        return rule.calculate(event, tariff, allowance)
    }
}
