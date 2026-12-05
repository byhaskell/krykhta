package ua.krykhta.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

fun nextDue(rule: ReminderRule, lastEventAt: Instant?, now: Instant, zone: ZoneId): Instant? = when (rule) {
    ReminderRule.Off -> null
    is ReminderRule.Interval -> lastEventAt?.plus(Duration.ofHours(rule.hours.toLong()))?.takeIf { inCourse(rule, it, zone) }
    is ReminderRule.Days -> {
        val time = LocalTime.parse(rule.time)
        fun at(date: LocalDate) = ZonedDateTime.of(date, time, zone).toInstant()
        if (lastEventAt != null) {
            at(lastEventAt.atZone(zone).toLocalDate().plusDays(rule.days.toLong()))
        } else {
            val today = now.atZone(zone).toLocalDate()
            at(today).takeUnless { it.isBefore(now) } ?: at(today.plusDays(1))
        }
    }
}

// Курс ліків триває до кінця дня `until` включно.
fun inCourse(rule: ReminderRule, at: Instant, zone: ZoneId): Boolean {
    val until = (rule as? ReminderRule.Interval)?.until ?: return true
    return at < LocalDate.parse(until).plusDays(1).atStartOfDay(zone).toInstant()
}
