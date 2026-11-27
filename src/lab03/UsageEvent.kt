package lab03

/**
 * Общее событие потребления услуги связи.
 */
sealed interface UsageEvent {
    val subscriberId: Long
}

/**
 * Событие телефонного звонка.
 *
 * @property subscriberId идентификатор абонента
 * @property durationSeconds продолжительность звонка в секундах
 */
data class CallEvent(
    override val subscriberId: Long,
    val durationSeconds: Int
) : UsageEvent {
    init {
        require(durationSeconds >= 0) { "Продолжительность звонка не может быть отрицательной: $durationSeconds" }
    }
}

/**
 * Событие отправки SMS-сообщений.
 *
 * @property subscriberId идентификатор абонента
 * @property messageCount количество отправленных сообщений
 */
data class SmsEvent(
    override val subscriberId: Long,
    val messageCount: Int
) : UsageEvent {
    init {
        require(messageCount >= 0) { "Количество SMS не может быть отрицательным: $messageCount" }
    }
}

/**
 * Событие использования мобильного интернета.
 *
 * @property subscriberId идентификатор абонента
 * @property megabytes объём потреблённого трафика в мегабайтах
 */
data class InternetEvent(
    override val subscriberId: Long,
    val megabytes: Int
) : UsageEvent {
    init {
        require(megabytes >= 0) { "Объём трафика не может быть отрицательным: $megabytes" }
    }
}
