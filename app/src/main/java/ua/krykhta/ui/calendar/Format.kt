package ua.krykhta.ui.calendar

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

val UK: Locale = Locale.forLanguageTag("uk")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")
private val DAY_MONTH = DateTimeFormatter.ofPattern("d MMMM", UK)

fun monthTitle(month: YearMonth): String =
    month.month.getDisplayName(TextStyle.FULL_STANDALONE, UK).replaceFirstChar { it.uppercase() } + " " + month.year

fun formatTime(instant: Instant, zone: ZoneId): String = TIME.format(instant.atZone(zone))

fun formatDay(day: LocalDate): String = DAY_MONTH.format(day)
