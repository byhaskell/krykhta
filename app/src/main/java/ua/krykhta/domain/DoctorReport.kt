package ua.krykhta.domain

import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val PERIOD = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val ENTRY = DateTimeFormatter.ofPattern("dd.MM HH:mm")
private val TIME = DateTimeFormatter.ofPattern("HH:mm")

fun timesWord(n: Int): String = when {
    n % 10 == 1 && n % 100 != 11 -> "раз"
    n % 10 in 2..4 && n % 100 !in 12..14 -> "рази"
    else -> "разів"
}

private fun daysLabel(days: Double): String {
    val rounded = Math.round(days * 10) / 10.0
    return if (rounded % 1.0 == 0.0) {
        rounded.toInt().let { "$it ${dayWord(it)}" }
    } else {
        String.format(Locale.ROOT, "%.1f", rounded).replace('.', ',') + " дня"
    }
}

fun doctorReport(
    childName: String,
    types: List<EventType>,
    events: List<Event>,
    from: LocalDate,
    to: LocalDate,
    zone: ZoneId,
): String {
    val header = "Звіт Крихти: $childName\n${PERIOD.format(from)} – ${PERIOD.format(to)}"
    val byType = events.groupBy { it.typeId }
    val typesById = types.associateBy { it.id }
    val sections = types.sortedBy { it.order }.mapNotNull { type ->
        val list = byType[type.id]?.sortedBy { it.at } ?: return@mapNotNull null
        buildList {
            add("${type.icon} ${type.name}: ${list.size} ${timesWord(list.size)}" + totalSuffix(type, list))
            if (type.rule is ReminderRule.Days && list.size >= 2) {
                val gaps = list.zipWithNext { a, b -> Duration.between(a.at, b.at).toMinutes() / (24 * 60.0) }
                add("Проміжок між разами: у середньому ${daysLabel(gaps.average())}, найдовший ${daysLabel(gaps.max())}")
            }
            val effectType = type.effectTypeId?.let(typesById::get)
            list.forEach { e ->
                val effect = effectType?.let { t ->
                    " → ${t.icon} " + (effectAfter(e, events, t.id)?.let(::effectText) ?: "ще не було")
                }
                add(entryText(e, type, zone) + effect.orEmpty())
            }
        }.joinToString("\n")
    }
    return if (sections.isEmpty()) "$header\n\nЗа цей період записів немає." else "$header\n\n" + sections.joinToString("\n\n")
}

private fun totalSuffix(type: EventType, events: List<Event>): String {
    val amounts = events.filter { it.amount != null }.groupBy { eventUnit(it, type) }
    val total = totalDuration(events)
    return when {
        amounts.isNotEmpty() ->
            ", разом " + amounts.map { (unit, list) -> amountText(list.sumOf { it.amount!! }, unit) }.joinToString(" і ")
        !total.isZero -> ", разом ${durationText(total)}"
        else -> ""
    }
}

private fun entryText(event: Event, type: EventType, zone: ZoneId): String = buildString {
    append(ENTRY.format(event.at.atZone(zone)))
    event.endAt?.let { end -> append("–" + TIME.format(end.atZone(zone)) + " (" + durationText(Duration.between(event.at, end)) + ")") }
    event.amount?.let {
        val unit = eventUnit(event, type)
        append(" " + amountText(it, unit))
        if (isHigh(it, unit)) append(" (висока)")
    }
    event.note?.let { append(" — $it") }
}
