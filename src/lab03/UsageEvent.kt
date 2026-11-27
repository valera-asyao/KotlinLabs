package lab03

sealed interface UsageEvent {
    val subscriberId: Long
}

data class CallEvent(
    override val subscriberId: Long,
    val durationSeconds: Int
) : UsageEvent {
    init {
        require(durationSeconds >= 0) { "Продолжительность звонка не может быть отрицательной: $durationSeconds" }
    }
}

data class SmsEvent(
    override val subscriberId: Long,
    val messageCount: Int
) : UsageEvent {
    init {
        require(messageCount >= 0) { "Количество SMS не может быть отрицательным: $messageCount" }
    }
}

data class InternetEvent(
    override val subscriberId: Long,
    val megabytes: Int
) : UsageEvent {
    init {
        require(megabytes >= 0) { "Объём трафика не может быть отрицательным: $megabytes" }
    }
}
