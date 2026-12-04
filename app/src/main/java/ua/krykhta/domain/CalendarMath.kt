package ua.krykhta.domain

import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

fun monthCells(month: YearMonth): List<LocalDate?> {
    val leading = month.atDay(1).dayOfWeek.value - 1
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val trailing = (7 - (leading + days.size) % 7) % 7
    return List(leading) { null } + days + List(trailing) { null }
}

data class DayIcons(val icons: List<String>, val extra: Int)

fun dayIcons(dayEvents: List<Event>, types: List<EventType>, max: Int = 3): DayIcons {
    val typeIds = dayEvents.map { it.typeId }.toSet()
    val icons = types.sortedBy { it.order }.filter { it.id in typeIds }.map { it.icon }
    return DayIcons(icons.take(max), (icons.size - max).coerceAtLeast(0))
}

fun defaultEventTime(day: LocalDate, now: ZonedDateTime): LocalTime =
    if (day == now.toLocalDate()) now.toLocalTime().truncatedTo(ChronoUnit.MINUTES) else LocalTime.NOON
