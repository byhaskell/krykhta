package ua.krykhta.domain

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit

fun dayWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "день"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "дні"
    else -> "днів"
}

fun daysSince(lastEventAt: Instant, now: Instant, zone: ZoneId): Int =
    ChronoUnit.DAYS.between(lastEventAt.atZone(zone).toLocalDate(), now.atZone(zone).toLocalDate()).toInt()

fun sinceText(lastEventAt: Instant?, now: Instant, zone: ZoneId): String {
    if (lastEventAt == null) return "ще не було"
    return when (val days = daysSince(lastEventAt, now, zone)) {
        0 -> "сьогодні"
        1 -> "вчора"
        else -> "$days ${dayWord(days)} тому"
    }
}

fun reminderText(rule: ReminderRule, lastEventAt: Instant?, now: Instant, zone: ZoneId): String = when {
    lastEventAt == null -> "Ще жодного разу не відмічено"
    rule is ReminderRule.Days -> {
        val days = daysSince(lastEventAt, now, zone)
        "Не було вже $days ${dayWord(days)} — зверніть увагу"
    }
    else -> "Минуло ${Duration.between(lastEventAt, now).toHours()} год від останнього разу"
}

// Подію «раз на N діб» (туалет) не прискориш, тож повтор кожні 15 хв був би спамом.
fun repeatEvery(rule: ReminderRule): Duration =
    if (rule is ReminderRule.Days) Duration.ofDays(1) else Duration.ofMinutes(15)
