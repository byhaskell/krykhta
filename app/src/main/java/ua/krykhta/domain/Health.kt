package ua.krykhta.domain

import java.time.Instant

const val FEVER_CELSIUS = 38.0

fun isHigh(amount: Double, unit: String?): Boolean = unit == "°C" && amount >= FEVER_CELSIUS

fun matches(event: Event, type: EventType?, query: String): Boolean {
    val q = query.trim()
    if (q.isEmpty()) return false
    return event.note?.contains(q, ignoreCase = true) == true || type?.name?.contains(q, ignoreCase = true) == true
}

data class DateReminder(val id: String, val title: String, val at: Instant)

fun upcoming(reminders: List<DateReminder>, now: Instant): List<DateReminder> =
    reminders.filter { it.at > now }.sortedBy { it.at }
