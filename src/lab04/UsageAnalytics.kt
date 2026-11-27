package lab04

import lab03.CallEvent
import lab03.InternetEvent
import lab03.SmsEvent
import lab03.UsageEvent

/**
 * Сводная статистика потребления услуг связи по коллекции событий.
 */
data class UsageStatistics(
    val totalEvents: Int,
    val callCount: Int,
    val smsEventCount: Int,
    val internetEventCount: Int,
    val totalSmsSent: Long,
    val totalInternetTrafficMb: Long,
    val uniqueSubscribersCount: Int
)

/**
 * Возвращает все события, принадлежащие абоненту с идентификатором [subscriberId].
 */
fun findEventsBySubscriber(
    events: List<UsageEvent>,
    subscriberId: Long
): List<UsageEvent> = events.filter { it.subscriberId == subscriberId }

/**
 * Извлекает список идентификаторов абонентов из событий с сохранением повторений.
 */
fun extractSubscriberIds(events: List<UsageEvent>): List<Long> = events.map { it.subscriberId }

/**
 * Возвращает множество уникальных идентификаторов абонентов.
 */
fun findUniqueSubscribers(events: List<UsageEvent>): Set<Long> = extractSubscriberIds(events).toSet()

/**
 * Объединяет несколько партий событий в единый список с сохранением порядка.
 */
fun mergeEventBatches(batches: List<List<UsageEvent>>): List<UsageEvent> = batches.flatMap { it }

/**
 * Подсчитывает количество телефонных звонков.
 */
fun countCalls(events: List<UsageEvent>): Int = events.count { it is CallEvent }

/**
 * Подсчитывает количество событий отправки SMS.
 */
fun countSmsEvents(events: List<UsageEvent>): Int = events.count { it is SmsEvent }

/**
 * Подсчитывает количество интернет-сессий.
 */
fun countInternetEvents(events: List<UsageEvent>): Int = events.count { it is InternetEvent }

/**
 * Рассчитывает общий объём интернет-трафика в мегабайтах.
 */
fun calculateTotalInternetTraffic(
    events: List<UsageEvent>
): Long = events.filterIsInstance<InternetEvent>().sumOf { it.megabytes.toLong() }

/**
 * Рассчитывает общее количество отправленных SMS-сообщений.
 */
fun calculateTotalSmsCount(
    events: List<UsageEvent>
): Long = events.filterIsInstance<SmsEvent>().sumOf { it.messageCount.toLong() }

/**
 * Группирует события по идентификатору абонента.
 */
fun groupEventsBySubscriber(
    events: List<UsageEvent>
): Map<Long, List<UsageEvent>> = events.groupBy { it.subscriberId }

/**
 * Возвращает словарь с количеством событий для каждого абонента.
 */
fun countEventsPerSubscriber(events: List<UsageEvent>): Map<Long, Int> =
    groupEventsBySubscriber(events).mapValues { it.value.size }

/**
 * Возвращает словарь с суммарным интернет-трафиком (МБ) для каждого уникального абонента.
 */
fun calculateTrafficPerSubscriber(events: List<UsageEvent>): Map<Long, Long> {
    val grouped = groupEventsBySubscriber(events)
    val uniqueSubscribers = findUniqueSubscribers(events)
    return uniqueSubscribers.associate { subscriberId ->
        subscriberId to calculateTotalInternetTraffic(grouped[subscriberId].orEmpty())
    }
}

/**
 * Формирует рейтинг первых [limit] абонентов по объёму интернет-трафика.
 * При одинаковом трафике абоненты упорядочиваются по возрастанию ID.
 */
fun findTopInternetUsers(
    events: List<UsageEvent>,
    limit: Int = 10
): List<Pair<Long, Long>> {
    require(limit >= 0) { "Лимит не может быть отрицательным: $limit" }
    if (limit == 0) return emptyList()

    return calculateTrafficPerSubscriber(events)
        .entries
        .sortedBy { it.key }
        .sortedByDescending { it.value }
        .take(limit)
        .map { it.key to it.value }
}

/**
 * Находит идентификатор абонента с наибольшим количеством событий.
 * При равенстве выбирается абонент с наименьшим ID; для пустого списка возвращает null.
 */
fun findMostActiveSubscriber(
    events: List<UsageEvent>
): Long? = groupEventsBySubscriber(events)
    .entries
    .sortedBy { it.key }
    .maxByOrNull { it.value.size }
    ?.key

/**
 * Формирует общую статистику потребления услуг по всей коллекции событий.
 */
fun calculateUsageStatistics(events: List<UsageEvent>): UsageStatistics = UsageStatistics(
    totalEvents = events.size,
    callCount = countCalls(events),
    smsEventCount = countSmsEvents(events),
    internetEventCount = countInternetEvents(events),
    totalSmsSent = calculateTotalSmsCount(events),
    totalInternetTrafficMb = calculateTotalInternetTraffic(events),
    uniqueSubscribersCount = findUniqueSubscribers(events).size
)
