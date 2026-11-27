package lab04

import lab03.CallEvent
import lab03.InternetEvent
import lab03.SmsEvent
import lab03.UsageEvent

private fun createControlEvents(): List<UsageEvent> = listOf(
    CallEvent(1001L, 125),
    InternetEvent(1002L, 500),
    SmsEvent(1001L, 2),
    InternetEvent(1003L, 300),
    CallEvent(1002L, 60),
    InternetEvent(1001L, 200),
    SmsEvent(1004L, 1),
    CallEvent(1003L, 180),
    InternetEvent(1002L, 700),
    CallEvent(1005L, 90),
    InternetEvent(1001L, 100),
    InternetEvent(1004L, 400),
    SmsEvent(1005L, 3),
    InternetEvent(1003L, 200),
    SmsEvent(1002L, 1)
)

private fun verifyControlDataset(controlEvents: List<UsageEvent>) {
    println(">>> Проверка на контрольном наборе (15 событий)")
    println("Количество событий в контрольном наборе: ${controlEvents.size}")
    check(controlEvents.size == 15)

    // Задание 3: фильтрация по абоненту 1001L
    val events1001 = findEventsBySubscriber(controlEvents, 1001L)
    println("События абонента 1001 (${events1001.size} шт.): $events1001")
    check(events1001.size == 4)

    // Задание 4: map и toSet
    val allIds = extractSubscriberIds(controlEvents)
    val uniqueIds = findUniqueSubscribers(controlEvents)
    println("Всего ID (с повторениями): ${allIds.size}, уникальных абонентов: ${uniqueIds.size}")
    check(allIds.size == 15 && uniqueIds.size == 5)

    // Задание 5: flatMap для 3 партий по 5 событий
    val batches = listOf(
        controlEvents.subList(0, 5),
        controlEvents.subList(5, 10),
        controlEvents.subList(10, 15)
    )
    val mergedEvents = mergeEventBatches(batches)
    println("Объединено через flatMap: ${mergedEvents.size} событий, порядок сохранён: ${mergedEvents == controlEvents}")
    check(mergedEvents == controlEvents)

    // Задания 6–7: подсчёт звонков, SMS и трафика
    val controlStats = calculateUsageStatistics(controlEvents)
    println(
        "Статистика контрольного набора: всего=${controlStats.totalEvents}, " +
            "звонки=${controlStats.callCount}, SMS-события=${controlStats.smsEventCount}, " +
            "интернет-события=${controlStats.internetEventCount}, отправлено SMS=${controlStats.totalSmsSent}, " +
            "трафик=${controlStats.totalInternetTrafficMb} МБ, уник. абонентов=${controlStats.uniqueSubscribersCount}"
    )
    check(controlStats.callCount == 4)
    check(controlStats.smsEventCount == 4)
    check(controlStats.internetEventCount == 7)
    check(controlStats.totalSmsSent == 7L)
    check(controlStats.totalInternetTrafficMb == 2400L)
    check(controlStats.callCount + controlStats.smsEventCount + controlStats.internetEventCount == controlStats.totalEvents)

    // Задания 8–9: groupBy, mapValues, associate
    val countsPerSubscriber = countEventsPerSubscriber(controlEvents)
    val trafficPerSubscriber = calculateTrafficPerSubscriber(controlEvents)
    println("Сводка по абонентам (события / трафик):")
    countsPerSubscriber.keys.sorted().forEach { id ->
        println("  Абонент $id: событий=${countsPerSubscriber[id]}, трафик=${trafficPerSubscriber[id]} МБ")
    }
    check(trafficPerSubscriber[1005L] == 0L)

    // Задания 10–11: TOP-10 и самый активный абонент
    val topControl = findTopInternetUsers(controlEvents)
    val mostActiveControl = findMostActiveSubscriber(controlEvents)
    println("TOP интернет-пользователей (контрольный набор): $topControl")
    println("Наиболее активный абонент (контрольный набор): $mostActiveControl")
    check(topControl.map { it.first } == listOf(1002L, 1003L, 1004L, 1001L, 1005L))
    check(mostActiveControl == 1001L)
}

private fun verifyEdgeCases(largeEvents: List<UsageEvent>) {
    // 1. Пустой список событий
    val empty = emptyList<UsageEvent>()
    val emptyStats = calculateUsageStatistics(empty)
    check(emptyStats.totalEvents == 0 && emptyStats.callCount == 0 && emptyStats.totalInternetTrafficMb == 0L)

    // 2. Поиск неизвестного абонента
    check(findEventsBySubscriber(createControlEvents(), 9999L).isEmpty())

    // 3. Список только из звонков -> интернет-трафик равен 0
    val callsOnly = listOf(CallEvent(1001L, 30), CallEvent(1002L, 90))
    check(calculateTotalInternetTraffic(callsOnly) == 0L)

    // 4. Список только из интернет-событий -> количество звонков равно 0
    val internetOnly = listOf(InternetEvent(1001L, 100), InternetEvent(1002L, 200))
    check(countCalls(internetOnly) == 0)

    // 5. Несколько интернет-сессий одного абонента -> трафик суммируется
    val sameSubInternet = listOf(InternetEvent(1001L, 150), InternetEvent(1001L, 250))
    check(calculateTrafficPerSubscriber(sameSubInternet)[1001L] == 400L)

    // 6. Менее 10 абонентов -> TOP содержит доступное количество
    check(findTopInternetUsers(createControlEvents(), limit = 10).size == 5)

    // 7. Одинаковый трафик у нескольких абонентов -> сортировка по возрастанию ID
    val tieTraffic = listOf(
        InternetEvent(1003L, 500),
        InternetEvent(1001L, 500),
        InternetEvent(1002L, 500)
    )
    check(findTopInternetUsers(tieTraffic).map { it.first } == listOf(1001L, 1002L, 1003L))

    // 8. Пустой список при поиске максимума -> null
    check(findMostActiveSubscriber(empty) == null)

    // 9. Повторная генерация с тем же seed -> результаты совпадают
    check(generateEvents(0, seed = 42).isEmpty())
    val regenerated = generateEvents(100_000, seed = 42)
    check(largeEvents == regenerated)

    // 10. Проверка допустимости диапазонов и суммы типов событий для 100 000 записей
    check(largeEvents.size == 100_000)
    check(largeEvents.all { it.subscriberId in 1001L..2000L })
    val largeStats = calculateUsageStatistics(largeEvents)
    check(largeStats.callCount + largeStats.smsEventCount + largeStats.internetEventCount == largeStats.totalEvents)
}

private fun printAnalyticsReport(events: List<UsageEvent>) {
    val stats = calculateUsageStatistics(events)
    val topUsers = findTopInternetUsers(events, limit = 10)
    val countsPerSubscriber = countEventsPerSubscriber(events)
    val mostActiveId = findMostActiveSubscriber(events)
    val mostActiveCount = mostActiveId?.let { countsPerSubscriber[it] } ?: 0

    println("\n===========================================")
    println("          TELECOM USAGE ANALYTICS")
    println("===========================================")
    println("%-25s %d".format("Всего событий:", stats.totalEvents))
    println("%-25s %d".format("Уникальных абонентов:", stats.uniqueSubscribersCount))
    println("\nСТАТИСТИКА ПО УСЛУГАМ")
    println("-------------------------------------------")
    println("%-25s %d".format("Количество звонков:", stats.callCount))
    println("%-25s %d".format("SMS-события:", stats.smsEventCount))
    println("%-25s %d".format("Отправлено SMS:", stats.totalSmsSent))
    println("%-25s %d".format("Интернет-события:", stats.internetEventCount))
    println("%-25s %d MB".format("Общий трафик:", stats.totalInternetTrafficMb))
    println("\nTOP-10 ПО ИНТЕРНЕТ-ТРАФИКУ")
    println("-------------------------------------------")
    topUsers.forEachIndexed { index, (subscriberId, trafficMb) ->
        println("%2d. Абонент %-12d %d MB".format(index + 1, subscriberId, trafficMb))
    }
    println("\nНАИБОЛЕЕ АКТИВНЫЙ АБОНЕНТ")
    println("-------------------------------------------")
    println("%-25s %s".format("ID абонента:", mostActiveId ?: "нет данных"))
    println("%-25s %d".format("Количество событий:", mostActiveCount))
    println("===========================================")
}

fun main() {
    val controlEvents = createControlEvents()
    verifyControlDataset(controlEvents)

    val generatedEvents = generateEvents(count = 100_000, seed = 42)
    verifyEdgeCases(generatedEvents)
    println("\nВсе проверки корректности (задание 15) пройдены успешно.")

    printAnalyticsReport(generatedEvents)
}
