package ua.krykhta.domain

import java.time.Instant
import java.time.ZoneId

data class WidgetLine(val text: String, val overdue: Boolean)

fun widgetLines(types: List<TypeSnapshot>, now: Instant, zone: ZoneId): List<WidgetLine> =
    types.filter { !it.hidden && it.rule is ReminderRule.Days }.map { type ->
        val last = type.lastEventAtMs?.let(Instant::ofEpochMilli)
        val overdue = last != null && daysSince(last, now, zone) >= (type.rule as ReminderRule.Days).days
        WidgetLine("${type.icon} ${type.name}: ${sinceText(last, now, zone)}", overdue)
    }
