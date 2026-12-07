package ua.krykhta.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.krykhta.domain.DateReminder
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.Role
import ua.krykhta.domain.TypeState
import ua.krykhta.domain.amountText
import ua.krykhta.domain.eventUnit
import ua.krykhta.domain.isHigh
import ua.krykhta.domain.duration
import ua.krykhta.domain.durationText
import ua.krykhta.domain.effectAfter
import ua.krykhta.domain.effectText
import ua.krykhta.domain.totalDuration
import ua.krykhta.domain.nextDue
import ua.krykhta.ui.theme.Crayon
import ua.krykhta.ui.theme.Nursery
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun DayPanel(
    day: LocalDate,
    today: LocalDate,
    events: List<Event>,
    reminders: List<DateReminder>,
    typesById: Map<String, EventType>,
    zone: ZoneId,
    monthEvents: List<Event>,
    lastEventAt: (typeId: String) -> Instant?,
    onEventClick: (Event) -> Unit,
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            if (day == today) "Сьогодні, ${formatDay(day)}" else formatDay(day),
            style = MaterialTheme.typography.headlineSmall,
        )
        reminders.forEach {
            Text("🔔 ${formatTime(it.at, zone)} ${it.title}", style = MaterialTheme.typography.titleSmall)
        }
        if (events.isEmpty()) {
            Text("Торкніться дня в календарі, щоб записати подію.", color = Nursery.Muted)
        }
        events.groupBy { it.typeId }.forEach { (typeId, list) ->
            val type = typesById[typeId] ?: return@forEach
            val total = totalDuration(list)
            if (type.hasEnd && !total.isZero) {
                Text("${type.icon} ${type.name} за добу: ${durationText(total)}", style = MaterialTheme.typography.titleSmall)
            }
        }
        events.sortedBy { it.at }.forEach { event ->
            val type = typesById[event.typeId]
            val unit = eventUnit(event, type)
            val high = event.amount?.let { isHigh(it, unit) } == true
            val effect = type?.effectTypeId?.let { effectId -> effectLine(event, monthEvents, typesById[effectId], lastEventAt(effectId)) }
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Nursery.Paper)
                    .clickable { onEventClick(event) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Sticker(type?.icon.orEmpty(), Nursery.sticker(type?.order ?: 0), 40.dp)
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val end = event.endAt?.let { "–" + formatTime(it, zone) }.orEmpty()
                        Text(formatTime(event.at, zone) + end, fontFamily = Crayon, fontSize = 20.sp)
                        Text(type?.name.orEmpty(), style = MaterialTheme.typography.titleSmall)
                        event.amount?.let {
                            Text(
                                amountText(it, unit),
                                style = MaterialTheme.typography.titleSmall,
                                color = if (high) MaterialTheme.colorScheme.error else Color.Unspecified,
                            )
                        }
                    }
                    if (high) Text("висока", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                    listOfNotNull(event.duration()?.let(::durationText), event.note, effect).forEach {
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = Nursery.Muted)
                    }
                }
                RolePill(event.byRole)
            }
        }
    }
}

// Наступна подія може бути вже в іншому місяці: тоді нічого не показуємо.
private fun effectLine(event: Event, monthEvents: List<Event>, effectType: EventType?, effectLastAt: Instant?): String? {
    effectType ?: return null
    val after = effectAfter(event, monthEvents, effectType.id)
    return when {
        after != null -> "${effectType.icon} ${effectText(after)}"
        effectLastAt == null || effectLastAt <= event.at -> "${effectType.icon} ще не було"
        else -> null
    }
}

@Composable
private fun RolePill(role: Role) {
    val color = if (role == Role.MAMA) Nursery.Bubblegum else Nursery.Lilac
    Text(
        role.label,
        Modifier.clip(RoundedCornerShape(50)).background(color).padding(horizontal = 10.dp, vertical = 4.dp),
        style = MaterialTheme.typography.labelMedium,
        color = Nursery.contentOn(color),
    )
}

@Composable
fun NextReminders(typeStates: List<TypeState>, now: Instant, zone: ZoneId) {
    val upcoming = typeStates
        .filter { !it.type.hidden && it.type.rule != ReminderRule.Off }
        .mapNotNull { s -> nextDue(s.type.rule, s.lastEventAt, now, zone)?.let { s.type to it } }
        .sortedBy { it.second }
    if (upcoming.isEmpty()) return
    val today = now.atZone(zone).toLocalDate()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Наступні нагадування", style = MaterialTheme.typography.headlineSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            upcoming.forEach { (type, due) ->
                val overdue = due <= now
                val dueDay = due.atZone(zone).toLocalDate()
                val dayPart = if (dueDay == today) "" else "${formatDay(dueDay)} "
                val background = if (overdue) MaterialTheme.colorScheme.error else Nursery.Paper
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(background)
                        .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Sticker(type.icon, Nursery.sticker(type.order), 28.dp)
                    Text(
                        "${dayPart}о ${formatTime(due, zone)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Nursery.contentOn(background),
                    )
                }
            }
        }
    }
}
