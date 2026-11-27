package lab04

import lab03.CallEvent
import lab03.InternetEvent
import lab03.SmsEvent
import lab03.UsageEvent

data class UsageStatistics(
    val totalEvents: Int,
    val callCount: Int,
    val smsEventCount: Int,
    val internetEventCount: Int,
    val totalSmsSent: Long,
    val totalInternetTrafficMb: Long,
    val uniqueSubscribersCount: Int
)

fun findEventsBySubscriber(
    events: List<UsageEvent>,
    subscriberId: Long
): List<UsageEvent> = events.filter { it.subscriberId == subscriberId }

fun extractSubscriberIds(events: List<UsageEvent>): List<Long> = events.map { it.subscriberId }

fun findUniqueSubscribers(events: List<UsageEvent>): Set<Long> = extractSubscriberIds(events).toSet()

fun mergeEventBatches(batches: List<List<UsageEvent>>): List<UsageEvent> = batches.flatMap { it }

fun countCalls(events: List<UsageEvent>): Int = events.count { it is CallEvent }

fun countSmsEvents(events: List<UsageEvent>): Int = events.count { it is SmsEvent }

fun countInternetEvents(events: List<UsageEvent>): Int = events.count { it is InternetEvent }

fun calculateTotalInternetTraffic(
    events: List<UsageEvent>
): Long = events.filterIsInstance<InternetEvent>().sumOf { it.megabytes.toLong() }

fun calculateTotalSmsCount(
    events: List<UsageEvent>
): Long = events.filterIsInstance<SmsEvent>().sumOf { it.messageCount.toLong() }

fun groupEventsBySubscriber(
    events: List<UsageEvent>
): Map<Long, List<UsageEvent>> = events.groupBy { it.subscriberId }

fun countEventsPerSubscriber(events: List<UsageEvent>): Map<Long, Int> =
    groupEventsBySubscriber(events).mapValues { it.value.size }

fun calculateTrafficPerSubscriber(events: List<UsageEvent>): Map<Long, Long> {
    val grouped = groupEventsBySubscriber(events)
    val uniqueSubscribers = findUniqueSubscribers(events)
    return uniqueSubscribers.associate { subscriberId ->
        subscriberId to calculateTotalInternetTraffic(grouped[subscriberId].orEmpty())
    }
}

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

fun findMostActiveSubscriber(
    events: List<UsageEvent>
): Long? = groupEventsBySubscriber(events)
    .entries
    .sortedBy { it.key }
    .maxByOrNull { it.value.size }
    ?.key

fun calculateUsageStatistics(events: List<UsageEvent>): UsageStatistics = UsageStatistics(
    totalEvents = events.size,
    callCount = countCalls(events),
    smsEventCount = countSmsEvents(events),
    internetEventCount = countInternetEvents(events),
    totalSmsSent = calculateTotalSmsCount(events),
    totalInternetTrafficMb = calculateTotalInternetTraffic(events),
    uniqueSubscribersCount = findUniqueSubscribers(events).size
)
