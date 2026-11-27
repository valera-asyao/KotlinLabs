package lab03

import lab2.Account
import lab2.Subscriber
import lab2.Tariff
import java.util.Locale

private fun formatMoney(value: Double): String = String.format(Locale.US, "%.2f ₽", value)

fun main() {
    val subscribersList = listOf(
        Subscriber(
            id = 1001,
            name = "Иван Петров",
            phoneNumber = "+79991234567",
            email = "ivan@example.com",
            tariff = Tariff.STANDARD,
            account = Account("ACC-1001", 100.0)
        ),
        Subscriber(
            id = 1002,
            name = "Анна Смирнова",
            phoneNumber = "+79997654321",
            email = null,
            tariff = Tariff.PREMIUM,
            account = Account("ACC-1002", 250.0)
        )
    )
    val subscribers = subscribersList.associateBy { it.id.toLong() }

    println("===========================================")
    println("       TELECOM BILLING — ЛАБОРАТОРНАЯ № 3  ")
    println("===========================================")
    println("Начальные остатки на счетах:")
    subscribersList.forEach { sub ->
        println("  Абонент ${sub.id} (${sub.name}, ${sub.tariff}): ${formatMoney(sub.account.balance)}")
    }

    println("\n>>> Основной сценарий проверки:")
    val mainScenarioEvents = listOf(
        CallEvent(subscriberId = 1001L, durationSeconds = 125),
        SmsEvent(subscriberId = 1001L, messageCount = 1),
        InternetEvent(subscriberId = 1002L, megabytes = 750)
    )
    mainScenarioEvents.forEach { processUsageEvent(it, subscribers) }

    println("\nОстатки на счетах после основного сценария:")
    subscribersList.forEach { sub ->
        println("  Абонент ${sub.id} (${sub.name}): ${formatMoney(sub.account.balance)}")
    }

    println("\n>>> Дополнительные проверки:")
    val extraEvents = listOf(
        // Несуществующий абонент
        CallEvent(subscriberId = 9999L, durationSeconds = 60),
        // Попытка списать сумму больше доступного баланса (у 1001 осталось 93 ₽; 1000 MB = 100 ₽)
        InternetEvent(subscriberId = 1001L, megabytes = 1000),
        // Граничные значения длительности звонка: ровно 60 сек. (1 мин = 2 ₽) и 61 сек. (2 мин = 4 ₽)
        CallEvent(subscriberId = 1001L, durationSeconds = 60),
        CallEvent(subscriberId = 1001L, durationSeconds = 61)
    )
    extraEvents.forEach { processUsageEvent(it, subscribers) }

    println("\nИтоговые остатки на счетах после всех проверок:")
    subscribersList.forEach { sub ->
        println("  Абонент ${sub.id} (${sub.name}): ${formatMoney(sub.account.balance)}")
    }
    println("===========================================")
}
