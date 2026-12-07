package ua.krykhta.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

fun parseAmount(text: String): Double? = text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }

fun formatAmount(amount: Double): String =
    BigDecimal(amount).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',')

fun unitsOf(type: EventType): List<String> = type.unit?.let(::parseTags).orEmpty()

// Старі записи без власної одиниці показуються в першій одиниці типу.
fun eventUnit(event: Event, type: EventType?): String? = event.unit ?: type?.let(::unitsOf)?.firstOrNull()

fun amountText(amount: Double, unit: String?): String = listOfNotNull(formatAmount(amount), unit).joinToString(" ")

fun durationText(duration: Duration): String {
    val hours = duration.toHours()
    val minutes = duration.toMinutesPart()
    return listOfNotNull(hours.takeIf { it > 0 }?.let { "$it год" }, minutes.takeIf { it > 0 || hours == 0L }?.let { "$it хв" })
        .joinToString(" ")
}

fun endAfter(start: Instant, endTime: LocalTime, zone: ZoneId): Instant {
    val local = start.atZone(zone)
    val sameDay = local.toLocalDate().atTime(endTime).atZone(zone)
    return (if (sameDay.isAfter(local)) sameDay else sameDay.plusDays(1)).toInstant()
}

fun Event.duration(): Duration? = endAt?.let { Duration.between(at, it) }

fun totalDuration(events: List<Event>): Duration = events.mapNotNull { it.duration() }.fold(Duration.ZERO, Duration::plus)

fun effectAfter(event: Event, events: List<Event>, effectTypeId: String): Duration? =
    events.filter { it.typeId == effectTypeId && it.at > event.at }
        .minByOrNull { it.at }
        ?.let { Duration.between(event.at, it.at) }

fun effectText(duration: Duration): String {
    val hours = duration.toHours()
    return when {
        hours < 1 -> "через ${duration.toMinutes()} хв"
        hours < 48 -> "через $hours год"
        else -> (hours / 24).toInt().let { "через $it ${dayWord(it)}" }
    }
}

// Для типів з початком і кінцем (сон) — години за день, для решти — кількість разів.
fun dayValues(events: List<Event>, type: EventType, month: YearMonth, zone: ZoneId): List<Double> {
    val byDay = events.filter { it.typeId == type.id }.groupBy { it.at.atZone(zone).toLocalDate() }
    return (1..month.lengthOfMonth()).map { d ->
        val dayEvents = byDay[month.atDay(d)].orEmpty()
        if (type.hasEnd) totalDuration(dayEvents).toMinutes() / 60.0 else dayEvents.size.toDouble()
    }
}
