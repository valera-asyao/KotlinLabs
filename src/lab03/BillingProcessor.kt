package lab03

import lab2.AccountState
import lab2.Subscriber
import lab2.calculateChargedMinutes
import java.util.Locale
import kotlin.math.roundToLong

private const val CALL_PRICE_PER_MINUTE = 2.0
private const val SMS_PRICE_PER_MESSAGE = 1.0
private const val INTERNET_PRICE_PER_MEGABYTE = 0.10

enum class EventProcessingStatus {
    SUCCESS,
    SUBSCRIBER_NOT_FOUND,
    REJECTED_INSUFFICIENT_FUNDS,
    REJECTED_BLOCKED
}

data class EventProcessingResult(
    val event: UsageEvent,
    val serviceName: String,
    val cost: Double,
    val balanceBefore: Double?,
    val balanceAfter: Double?,
    val status: EventProcessingStatus
)

/**
 * Рассчитывает стоимость события потребления услуги по единым фиксированным ставкам.
 */
fun calculateEventCost(event: UsageEvent): Double = when (event) {
    is CallEvent -> {
        val minutes = calculateChargedMinutes(event.durationSeconds)
        roundMoney(minutes * CALL_PRICE_PER_MINUTE)
    }
    is SmsEvent -> roundMoney(event.messageCount * SMS_PRICE_PER_MESSAGE)
    is InternetEvent -> roundMoney(event.megabytes * INTERNET_PRICE_PER_MEGABYTE)
}

/**
 * Возвращает человекочитаемое название типа услуги.
 */
fun describeEvent(event: UsageEvent): String = when (event) {
    is CallEvent -> "Телефонный звонок (${event.durationSeconds} сек., ${calculateChargedMinutes(event.durationSeconds)} мин.)"
    is SmsEvent -> "SMS (${event.messageCount} сообщ.)"
    is InternetEvent -> "Мобильный интернет (${event.megabytes} MB)"
}

/**
 * Обрабатывает событие потребления услуги связи: находит абонента, рассчитывает стоимость,
 * проверяет возможность списания и обновляет баланс при достаточности средств.
 */
fun processUsageEvent(
    event: UsageEvent,
    subscribers: Map<Long, Subscriber>
): EventProcessingResult {
    val serviceName = when (event) {
        is CallEvent -> "Телефонный звонок"
        is SmsEvent -> "SMS"
        is InternetEvent -> "Мобильный интернет"
    }
    val cost = calculateEventCost(event)
    val subscriber = subscribers[event.subscriberId]

    if (subscriber == null) {
        val result = EventProcessingResult(
            event = event,
            serviceName = serviceName,
            cost = cost,
            balanceBefore = null,
            balanceAfter = null,
            status = EventProcessingStatus.SUBSCRIBER_NOT_FOUND
        )
        printProcessingResult(result, null)
        return result
    }

    val account = subscriber.account
    val balanceBefore = account.balance
    require(balanceBefore >= 0 && balanceBefore.isFinite()) { "Некорректный баланс счёта ${account.accountNumber}" }

    val status = when {
        account.state == AccountState.BLOCKED -> EventProcessingStatus.REJECTED_BLOCKED
        balanceBefore + 1e-9 < cost -> EventProcessingStatus.REJECTED_INSUFFICIENT_FUNDS
        else -> {
            account.balance = roundMoney((balanceBefore - cost).coerceAtLeast(0.0))
            EventProcessingStatus.SUCCESS
        }
    }

    val result = EventProcessingResult(
        event = event,
        serviceName = serviceName,
        cost = cost,
        balanceBefore = balanceBefore,
        balanceAfter = account.balance,
        status = status
    )
    printProcessingResult(result, subscriber)
    return result
}

private fun roundMoney(value: Double): Double = (value * 100.0).roundToLong() / 100.0

private fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f ₽", value)

private fun printProcessingResult(result: EventProcessingResult, subscriber: Subscriber?) {
    println("-------------------------------------------")
    println("Событие: ${describeEvent(result.event)}")
    println("ID абонента: ${result.event.subscriberId}")
    if (subscriber != null) {
        println("Абонент: ${subscriber.name} (тариф ${subscriber.tariff}, счёт ${subscriber.account.accountNumber})")
    }
    println("Стоимость услуги: ${formatMoney(result.cost)}")

    when (result.status) {
        EventProcessingStatus.SUCCESS -> {
            println("Баланс до: ${formatMoney(result.balanceBefore!!)}")
            println("Баланс после: ${formatMoney(result.balanceAfter!!)}")
            println("Результат: Списание выполнено успешно")
        }
        EventProcessingStatus.SUBSCRIBER_NOT_FOUND -> {
            println("Результат: Ошибка — абонент с ID ${result.event.subscriberId} не найден")
        }
        EventProcessingStatus.REJECTED_INSUFFICIENT_FUNDS -> {
            println("Доступный баланс: ${formatMoney(result.balanceBefore!!)}")
            println("Результат: Операция отклонена из-за нехватки средств")
        }
        EventProcessingStatus.REJECTED_BLOCKED -> {
            println("Доступный баланс: ${formatMoney(result.balanceBefore!!)}")
            println("Результат: Операция отклонена — лицевой счёт заблокирован")
        }
    }
}
