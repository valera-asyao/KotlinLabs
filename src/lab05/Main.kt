package lab05

import lab03.CallEvent
import lab03.InternetEvent
import lab03.SmsEvent
import lab03.UsageEvent
import lab03.describeEvent
import java.util.Locale
import kotlin.math.abs

private val startTariff = RatingTariff("START", 3.0, 2.0, 0.10, 0, 0, 0)
private val smartTariff = RatingTariff("SMART", 2.0, 1.0, 0.10, 300, 100, 5120)

private data class RatingStatistics(
    val totalEvents: Int,
    val totalCost: Double,
    val costsBySubscriber: Map<Long, Double>,
    val costsByService: Map<String, Double>,
    val freeEvents: Int,
    val paidEvents: Int
)

private fun calculateRatingStatistics(results: List<RatingResult>): RatingStatistics = RatingStatistics(
    totalEvents = results.size,
    totalCost = results.sumOf { it.cost },
    costsBySubscriber = results.groupBy { it.subscriberId }.mapValues { (_, events) -> events.sumOf { it.cost } },
    costsByService = results.groupBy { it.serviceType }.mapValues { (_, events) -> events.sumOf { it.cost } },
    freeEvents = results.count { it.cost == 0.0 },
    paidEvents = results.count { it.cost > 0.0 }
)

private fun rateSubscriberEvent(
    event: UsageEvent,
    engine: RatingEngine,
    tariffsBySubscriber: Map<Long, RatingTariff>,
    balancesBySubscriber: Map<Long, PackageBalance>
): RatingResult {
    val id = event.subscriberId
    val tariff = requireNotNull(tariffsBySubscriber[id]) { "Абонент с ID $id не найден" }
    val balance = requireNotNull(balancesBySubscriber[id]) { "Для абонента $id не найдены остатки пакетов" }
    return engine.rate(event, tariff, balance)
}

private fun checkCost(actual: Double, expected: Double) {
    check(abs(actual - expected) < 0.000001) { "Ожидалась стоимость $expected, получено $actual" }
}

private fun checkRating(
    result: RatingResult,
    totalUnits: Int,
    packageUnits: Int,
    paidUnits: Int,
    cost: Double,
    remainingAfter: Int
) {
    check(result.totalUnits == totalUnits)
    check(result.packageUnits == packageUnits)
    check(result.paidUnits == paidUnits)
    check(result.remainingAfter == remainingAfter)
    checkCost(result.cost, cost)
}

private fun RatingResult.checkAmounts(): RatingResult {
    check(totalUnits >= 0 && packageUnits >= 0 && paidUnits >= 0)
    check(cost >= 0.0 && remainingAfter >= 0)
    check(totalUnits == packageUnits + paidUnits)
    check(remainingAfter == remainingBefore - packageUnits)
    checkCost(cost, paidUnits * unitPrice)
    return this
}

private fun verifyControlScenarios(engine: RatingEngine): RatingResult {
    val call = CallEvent(1001L, 125)
    val sms = SmsEvent(1001L, 5)
    val internet = InternetEvent(1001L, 500)

    val startCall = engine.rate(call, startTariff, createPackageBalance(startTariff)).checkAmounts()
    checkRating(startCall, 3, 0, 3, 9.0, 0)
    checkRating(engine.rate(sms, startTariff, createPackageBalance(startTariff)).checkAmounts(), 5, 0, 5, 10.0, 0)
    checkRating(engine.rate(internet, startTariff, createPackageBalance(startTariff)).checkAmounts(), 500, 0, 500, 50.0, 0)
    checkRating(engine.rate(call, smartTariff, createPackageBalance(smartTariff)).checkAmounts(), 3, 3, 0, 0.0, 297)
    checkRating(engine.rate(call, smartTariff, PackageBalance(2, 100, 5120)).checkAmounts(), 3, 2, 1, 2.0, 0)
    checkRating(engine.rate(call, smartTariff, PackageBalance(0, 100, 5120)).checkAmounts(), 3, 0, 3, 6.0, 0)
    checkRating(engine.rate(sms, smartTariff, createPackageBalance(smartTariff)).checkAmounts(), 5, 5, 0, 0.0, 95)
    checkRating(engine.rate(sms, smartTariff, PackageBalance(300, 2, 5120)).checkAmounts(), 5, 2, 3, 3.0, 0)
    checkRating(engine.rate(internet, smartTariff, createPackageBalance(smartTariff)).checkAmounts(), 500, 500, 0, 0.0, 4620)
    checkRating(engine.rate(internet, smartTariff, PackageBalance(300, 100, 200)).checkAmounts(), 500, 200, 300, 30.0, 0)

    return startCall
}

private fun createControlEvents(): List<UsageEvent> = listOf(
    CallEvent(1001L, 125),
    CallEvent(1002L, 180),
    SmsEvent(1001L, 2),
    SmsEvent(1002L, 2),
    InternetEvent(1001L, 100),
    InternetEvent(1002L, 400),
    CallEvent(1002L, 125),
    SmsEvent(1002L, 3),
    InternetEvent(1002L, 500),
    CallEvent(1001L, 60),
    CallEvent(1002L, 60),
    InternetEvent(1002L, 100)
)

private fun verifySequentialResults(results: List<RatingResult>, stats: RatingStatistics) {
    val expected = listOf(
        Triple(0, 3, 9.0),
        Triple(3, 0, 0.0),
        Triple(0, 2, 4.0),
        Triple(2, 0, 0.0),
        Triple(0, 100, 10.0),
        Triple(400, 0, 0.0),
        Triple(2, 1, 2.0),
        Triple(1, 2, 2.0),
        Triple(200, 300, 30.0),
        Triple(0, 1, 3.0),
        Triple(0, 1, 2.0),
        Triple(0, 100, 10.0)
    )

    check(stats.totalEvents == expected.size)
    results.zip(expected).forEach { (result, unitsAndCost) ->
        val (packageUnits, paidUnits, cost) = unitsAndCost
        check(result.packageUnits == packageUnits && result.paidUnits == paidUnits)
        checkCost(result.cost, cost)
    }

    checkCost(stats.totalCost, 72.0)
    checkCost(stats.costsByService.getValue("CALL"), 16.0)
    checkCost(stats.costsByService.getValue("SMS"), 6.0)
    checkCost(stats.costsByService.getValue("INTERNET"), 50.0)
    checkCost(stats.costsBySubscriber.getValue(1001L), 26.0)
    checkCost(stats.costsBySubscriber.getValue(1002L), 46.0)
    check(stats.freeEvents == 3 && stats.paidEvents == 9)
}

private fun verifyEdgeCases(engine: RatingEngine) {
    val id = 1001L
    val balance = PackageBalance(3, 2, 200)
    val initialBalance = balance.copy()
    val empty = createPackageBalance(startTariff)

    checkRating(engine.rate(CallEvent(id, 0), smartTariff, balance).checkAmounts(), 0, 0, 0, 0.0, 3)
    checkRating(engine.rate(CallEvent(id, 1), startTariff, empty).checkAmounts(), 1, 0, 1, 3.0, 0)
    checkRating(engine.rate(CallEvent(id, 60), startTariff, empty).checkAmounts(), 1, 0, 1, 3.0, 0)
    checkRating(engine.rate(CallEvent(id, 61), startTariff, empty).checkAmounts(), 2, 0, 2, 6.0, 0)
    checkRating(engine.rate(SmsEvent(id, 0), smartTariff, balance).checkAmounts(), 0, 0, 0, 0.0, 2)
    checkRating(engine.rate(InternetEvent(id, 0), smartTariff, balance).checkAmounts(), 0, 0, 0, 0.0, 200)
    check(balance == initialBalance)

    checkRating(engine.rate(CallEvent(id, 59), smartTariff, balance).checkAmounts(), 1, 1, 0, 0.0, 2)
    check(balance == PackageBalance(2, 2, 200))
    checkRating(engine.rate(CallEvent(id, 120), smartTariff, balance).checkAmounts(), 2, 2, 0, 0.0, 0)
    checkRating(engine.rate(CallEvent(id, 60), smartTariff, balance).checkAmounts(), 1, 0, 1, 2.0, 0)
    checkRating(engine.rate(SmsEvent(id, 5), smartTariff, balance).checkAmounts(), 5, 2, 3, 3.0, 0)
    check(balance == PackageBalance(0, 0, 200))

    val internetBalance = initialBalance.copy()
    checkRating(engine.rate(InternetEvent(id, 500), smartTariff, internetBalance).checkAmounts(), 500, 200, 300, 30.0, 0)
    check(internetBalance == PackageBalance(3, 2, 0))

    val beforeRejections = balance.copy()
    check(runCatching { engine.rate(CallEvent(id, -1), smartTariff, balance) }.exceptionOrNull() is IllegalArgumentException)
    check(runCatching { engine.rate(SmsEvent(id, -1), smartTariff, balance) }.exceptionOrNull() is IllegalArgumentException)
    check(runCatching { engine.rate(InternetEvent(id, -1), smartTariff, balance) }.exceptionOrNull() is IllegalArgumentException)
    val missingRule = runCatching { RatingEngine(emptyList()).rate(CallEvent(id, 60), smartTariff, balance) }.exceptionOrNull()
    check(missingRule is IllegalStateException && missingRule.message.orEmpty().contains("Не найдено правило"))
    val unknownSubscriber = runCatching {
        rateSubscriberEvent(CallEvent(9999L, 60), engine, mapOf(id to smartTariff), mapOf(id to balance))
    }.exceptionOrNull()
    check(unknownSubscriber is IllegalArgumentException && unknownSubscriber.message.orEmpty().contains("9999"))
    val wrongRule = runCatching { CallBillingRule().calculate(SmsEvent(id, 1), smartTariff, balance) }.exceptionOrNull()
    check(wrongRule is IllegalArgumentException)
    check(balance == beforeRejections)

    val emptyStats = calculateRatingStatistics(emptyList())
    check(emptyStats.totalEvents == 0)
    checkCost(emptyStats.totalCost, 0.0)

    val tariffs = mapOf(id to smartTariff, 1002L to smartTariff)
    val balances = tariffs.mapValues { (_, tariff) -> createPackageBalance(tariff) }
    val firstResult = rateSubscriberEvent(CallEvent(id, 60), engine, tariffs, balances).checkAmounts()
    checkRating(firstResult, 1, 1, 0, 0.0, 299)
    check(balances.getValue(1002L) == PackageBalance(300, 100, 5120))
    val secondResult = rateSubscriberEvent(CallEvent(1002L, 120), engine, tariffs, balances).checkAmounts()
    checkRating(secondResult, 2, 2, 0, 0.0, 298)
    check(balances.getValue(id) == PackageBalance(299, 100, 5120))
}

private fun verifyProTariff(engine: RatingEngine) {
    val proTariff = RatingTariff("PRO", 1.5, 0.5, 0.05, 500, 200, 10240)
    val balance = createPackageBalance(proTariff)
    check(balance == PackageBalance(500, 200, 10240))
    checkRating(engine.rate(CallEvent(1003L, 30060), proTariff, balance).checkAmounts(), 501, 500, 1, 1.50, 0)
    checkRating(engine.rate(SmsEvent(1003L, 202), proTariff, balance).checkAmounts(), 202, 200, 2, 1.00, 0)
    checkRating(engine.rate(InternetEvent(1003L, 10250), proTariff, balance).checkAmounts(), 10250, 10240, 10, 0.50, 0)
    check(balance == PackageBalance(0, 0, 0))
}

private fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f ₽", value)

private fun printRating(event: UsageEvent, tariff: RatingTariff, result: RatingResult) {
    val unit = when (result.serviceType) {
        "CALL" -> "мин."
        "SMS" -> "SMS"
        else -> "МБ"
    }

    println("-------------------------------------------")
    println("Абонент: ${result.subscriberId}")
    println("Тариф: ${tariff.name}")
    println("Тип услуги: ${result.serviceType}")
    println("Событие: ${describeEvent(event)}")
    println("Объём услуги: ${result.totalUnits} $unit")
    println("Остаток пакета до: ${result.remainingBefore} $unit")
    println("Использовано из пакета: ${result.packageUnits} $unit")
    println("Платный объём: ${result.paidUnits} $unit")
    println("Стоимость единицы услуги: ${formatMoney(result.unitPrice)}")
    println("Итоговая стоимость: ${formatMoney(result.cost)}")
    println("Остаток пакета после: ${result.remainingAfter} $unit")
}

private fun printSummary(
    stats: RatingStatistics,
    balancesBySubscriber: Map<Long, PackageBalance>,
    subscriberNames: Map<Long, String>
) {
    println("\n===========================================")
    println("              RATING SUMMARY")
    println("===========================================")
    println("Обработано событий: ${stats.totalEvents}")
    println("\nСТОИМОСТЬ ПО УСЛУГАМ")
    println("-------------------------------------------")
    println("Звонки: ${formatMoney(stats.costsByService["CALL"] ?: 0.0)}")
    println("SMS: ${formatMoney(stats.costsByService["SMS"] ?: 0.0)}")
    println("Интернет: ${formatMoney(stats.costsByService["INTERNET"] ?: 0.0)}")
    println("\nСТОИМОСТЬ ПО АБОНЕНТАМ")
    println("-------------------------------------------")
    stats.costsBySubscriber.forEach { (id, cost) ->
        println("Абонент $id (${subscriberNames.getValue(id)}): ${formatMoney(cost)}")
    }
    println("\nОСТАТКИ ПАКЕТОВ")
    println("-------------------------------------------")
    balancesBySubscriber.forEach { (id, balance) ->
        println("Абонент $id: ${balance.remainingMinutes} мин., ${balance.remainingSms} SMS, ${balance.remainingInternetMb} МБ")
    }
    println("\nОБЩАЯ СТАТИСТИКА")
    println("-------------------------------------------")
    println("Бесплатных событий: ${stats.freeEvents}")
    println("Платных событий: ${stats.paidEvents}")
    println("Общая стоимость: ${formatMoney(stats.totalCost)}")
    println("===========================================")
    println("Все контрольные проверки пройдены.")
    println("===========================================")
}

fun main() {
    val rules: List<BillingRule> = listOf(CallBillingRule(), SmsBillingRule(), InternetBillingRule())
    val engine = RatingEngine(rules)

    println("===========================================")
    println("           TELECOM RATING ENGINE")
    println("===========================================")
    val startCall = verifyControlScenarios(engine)
    println("Контрольный звонок на START (125 секунд): ${formatMoney(startCall.cost)}")
    verifyEdgeCases(engine)
    verifyProTariff(engine)
    println("Тариф PRO: контрольные проверки пройдены.")

    val subscriberNames = mapOf(1001L to "Иван Петров", 1002L to "Анна Смирнова")
    val tariffsBySubscriber = mapOf(1001L to startTariff, 1002L to smartTariff)
    val balancesBySubscriber = mapOf(1001L to createPackageBalance(startTariff), 1002L to PackageBalance(5, 3, 600))
    val events = createControlEvents()
    val results = events.map { event ->
        rateSubscriberEvent(event, engine, tariffsBySubscriber, balancesBySubscriber).checkAmounts()
    }
    val stats = calculateRatingStatistics(results)

    verifySequentialResults(results, stats)
    check(balancesBySubscriber.values.all { it == PackageBalance(0, 0, 0) })

    events.zip(results).forEach { (event, result) ->
        printRating(event, tariffsBySubscriber.getValue(event.subscriberId), result)
    }
    printSummary(stats, balancesBySubscriber, subscriberNames)
}
