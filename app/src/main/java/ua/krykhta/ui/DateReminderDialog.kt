package ua.krykhta.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import ua.krykhta.domain.DateReminder
import ua.krykhta.ui.calendar.formatDay
import ua.krykhta.ui.theme.Nursery
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

private enum class Picking { DATE, TIME }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateReminderDialog(
    reminder: DateReminder?,
    zone: ZoneId,
    onSave: (DateReminder) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val start = reminder?.at?.atZone(zone)
    var title by remember { mutableStateOf(reminder?.title.orEmpty()) }
    var date by remember { mutableStateOf(start?.toLocalDate() ?: LocalDate.now(zone).plusDays(1)) }
    var time by remember { mutableStateOf(start?.toLocalTime() ?: LocalTime.of(10, 0)) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    val at = date.atTime(time).atZone(zone).toInstant()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (reminder == null) "Нове нагадування" else "Нагадування") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Що нагадати") },
                    placeholder = { Text("Щеплення, лікар") },
                    singleLine = true,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill(formatDay(date), Nursery.Sky) { picking = Picking.DATE }
                    Pill("о ${"%02d:%02d".format(time.hour, time.minute)}", Nursery.Sky) { picking = Picking.TIME }
                }
                if (at <= Instant.now()) {
                    Text("Цей час уже минув", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (reminder != null) {
                    TextButton(onClick = onDelete) { Text("Видалити нагадування", color = MaterialTheme.colorScheme.error) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(DateReminder(reminder?.id.orEmpty(), title.trim(), at)) },
                enabled = title.isNotBlank() && at > Instant.now(),
            ) { Text("Зберегти") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Скасувати") } },
    )

    when (picking) {
        Picking.DATE -> {
            // DatePicker працює з опівночами в UTC.
            val state = rememberDatePickerState(date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            DatePickerDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        state.selectedDateMillis?.let { date = Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate() }
                        picking = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Скасувати") } },
            ) { DatePicker(state) }
        }
        Picking.TIME -> {
            val state = rememberTimePickerState(time.hour, time.minute, is24Hour = true)
            AlertDialog(
                onDismissRequest = { picking = null },
                confirmButton = {
                    TextButton(onClick = {
                        time = LocalTime.of(state.hour, state.minute)
                        picking = null
                    }) { Text("OK") }
                },
                dismissButton = { TextButton(onClick = { picking = null }) { Text("Скасувати") } },
                text = { TimePicker(state) },
            )
        }
        null -> Unit
    }
}
