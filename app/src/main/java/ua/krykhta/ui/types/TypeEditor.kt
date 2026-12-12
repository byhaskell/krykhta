package ua.krykhta.ui.types

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.krykhta.domain.COURSE_DAYS
import ua.krykhta.domain.DAYS_OPTIONS
import ua.krykhta.domain.EMOJI
import ua.krykhta.domain.EventType
import ua.krykhta.domain.INTERVAL_HOURS
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.dayWord
import ua.krykhta.domain.parseTags
import ua.krykhta.ui.calendar.formatDay
import java.time.LocalDate
import java.time.LocalTime

private const val DEFAULT_TIME = "10:00"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TypeEditor(type: EventType, types: List<EventType>, onSave: (EventType) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(type.name) }
    var icon by remember { mutableStateOf(type.icon.ifEmpty { EMOJI.first() }) }
    var hidden by remember { mutableStateOf(type.hidden) }
    var rule by remember { mutableStateOf(type.rule) }
    var tags by remember { mutableStateOf(type.tags.joinToString(", ")) }
    var quick by remember { mutableStateOf(type.quick) }
    var unit by remember { mutableStateOf(type.unit.orEmpty()) }
    var hasEnd by remember { mutableStateOf(type.hasEnd) }
    var effectTypeId by remember { mutableStateOf(type.effectTypeId) }
    var notifyFamily by remember { mutableStateOf(type.notifyFamily) }
    var pickTime by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Назва") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                EMOJI.forEach { e ->
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (e == icon) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                            .clickable { icon = e },
                        contentAlignment = Alignment.Center,
                    ) { Text(e, fontSize = 22.sp) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Приховати", Modifier.weight(1f))
                Switch(checked = hidden, onCheckedChange = { hidden = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("У швидкому записі")
                    Text(
                        "Довге натискання на іконку Крихти, до 4 типів",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = quick, onCheckedChange = { quick = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Сповіщати іншого з батьків")
                    Text(
                        "Коли хтось запише цю подію, інший дізнається протягом ~15 хв",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = notifyFamily, onCheckedChange = { notifyFamily = it })
            }
            OutlinedTextField(
                value = tags,
                onValueChange = { tags = it },
                label = { Text("Швидкі позначки через кому") },
                placeholder = { Text("твердий, нормальний, рідкий") },
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = unit,
                onValueChange = { unit = it },
                label = { Text("Одиниці дози чи виміру") },
                placeholder = { Text("мл, г") },
                supportingText = { Text("Через кому, якщо їх кілька: під час запису можна вибрати") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Має початок і кінець")
                    Text(
                        "Як сон: видно тривалість і суму за добу",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = hasEnd, onCheckedChange = { hasEnd = it })
            }
            val others = types.filter { it.id != type.id && !it.hidden }.sortedBy { it.order }
            if (others.isNotEmpty()) {
                Text("Показувати, через скільки після цього було", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(effectTypeId == null, { effectTypeId = null }, { Text("Не треба") })
                    others.forEach { t ->
                        FilterChip(effectTypeId == t.id, { effectTypeId = t.id }, { Text("${t.icon} ${t.name}") })
                    }
                }
            }

            Text("Нагадування", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(rule == ReminderRule.Off, { rule = ReminderRule.Off }, { Text("Вимкнено") })
                FilterChip(rule is ReminderRule.Interval, { rule = ReminderRule.Interval(INTERVAL_HOURS[2]) }, { Text("Кожні N год") })
                FilterChip(rule is ReminderRule.Days, { rule = ReminderRule.Days(3, DEFAULT_TIME) }, { Text("Якщо не було N днів") })
            }
            when (val r = rule) {
                ReminderRule.Off -> Unit
                is ReminderRule.Interval -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        INTERVAL_HOURS.forEach { h ->
                            FilterChip(r.hours == h, { rule = r.copy(hours = h) }, { Text("$h год") })
                        }
                    }
                    Text("Курс", style = MaterialTheme.typography.titleSmall)
                    val today = LocalDate.now()
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(r.until == null, { rule = r.copy(until = null) }, { Text("Без кінця") })
                        COURSE_DAYS.forEach { d ->
                            val until = today.plusDays(d - 1L).toString()
                            FilterChip(r.until == until, { rule = r.copy(until = until) }, { Text("$d ${dayWord(d)}") })
                        }
                    }
                    r.until?.let {
                        Text(
                            "Нагадування вимкнуться після ${formatDay(LocalDate.parse(it))}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is ReminderRule.Days -> {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DAYS_OPTIONS.forEach { d ->
                            FilterChip(r.days == d, { rule = r.copy(days = d) }, { Text("$d ${dayWord(d)}") })
                        }
                    }
                    OutlinedButton(onClick = { pickTime = true }) { Text("Нагадати о ${r.time}") }
                }
            }

            Button(
                onClick = {
                    onSave(
                        type.copy(
                            name = name.trim(), icon = icon, hidden = hidden, rule = rule, tags = parseTags(tags), quick = quick,
                            unit = unit.trim().ifEmpty { null }, hasEnd = hasEnd, effectTypeId = effectTypeId,
                            notifyFamily = notifyFamily,
                        ),
                    )
                },
                enabled = name.isNotBlank(),
            ) { Text("Зберегти") }
        }
    }

    val days = rule as? ReminderRule.Days
    if (pickTime && days != null) {
        val initial = LocalTime.parse(days.time)
        val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = false },
            confirmButton = {
                TextButton(onClick = {
                    rule = days.copy(time = "%02d:%02d".format(state.hour, state.minute))
                    pickTime = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { pickTime = false }) { Text("Скасувати") } },
            text = { TimePicker(state) },
        )
    }
}
