package lab04

import lab03.CallEvent
import lab03.InternetEvent
import lab03.SmsEvent
import lab03.UsageEvent
import kotlin.random.Random

private const val MIN_SUBSCRIBER_ID = 1001L
private const val MAX_SUBSCRIBER_ID_EXCLUSIVE = 2001L
private const val MAX_CALL_DURATION_EXCLUSIVE = 601
private const val MAX_SMS_COUNT_EXCLUSIVE = 6
private const val MAX_INTERNET_MB_EXCLUSIVE = 1001

/**
 * Генерирует список случайных событий потребления услуг связи с заданным [seed] для воспроизводимости.
 */
fun generateEvents(
    count: Int,
    seed: Int = 42
): List<UsageEvent> {
    require(count >= 0) { "Количество событий не может быть отрицательным: $count" }

    val random = Random(seed)
    return List(count) {
        val subscriberId = random.nextLong(MIN_SUBSCRIBER_ID, MAX_SUBSCRIBER_ID_EXCLUSIVE)
        when (random.nextInt(3)) {
            0 -> CallEvent(subscriberId, random.nextInt(1, MAX_CALL_DURATION_EXCLUSIVE))
            1 -> SmsEvent(subscriberId, random.nextInt(1, MAX_SMS_COUNT_EXCLUSIVE))
            else -> InternetEvent(subscriberId, random.nextInt(1, MAX_INTERNET_MB_EXCLUSIVE))
        }
    }
}
