package ua.krykhta.ui.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.eventUnit
import ua.krykhta.domain.unitsOf
import ua.krykhta.domain.formatAmount
import ua.krykhta.domain.parseAmount
import ua.krykhta.domain.parseTags
import ua.krykhta.domain.toggleTag
import ua.krykhta.ui.theme.Nursery
import java.time.LocalDate
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditor(
    event: Event?,
    day: LocalDate,
    types: List<EventType>,
    initialTime: LocalTime,
    initialEnd: LocalTime?,
    lastUnit: (typeId: String) -> String?,
    onSave: (typeId: String, time: LocalTime, note: String, amount: Double?, unit: String?, end: LocalTime?) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    var typeId by remember { mutableStateOf(event?.typeId) }
    var time by remember { mutableStateOf(initialTime) }
    var note by remember { mutableStateOf(event?.note.orEmpty()) }
    var amount by remember { mutableStateOf(event?.amount?.let(::formatAmount).orEmpty()) }
    var end by remember { mutableStateOf(initialEnd) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (event == null) "Що було?" else "Подія", style = MaterialTheme.typography.headlineMedium)
            Text(formatDay(day), color = Nursery.Muted)
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 3,
            ) {
                types.forEach { t -> TypeTile(t, selected = typeId == t.id) { typeId = t.id } }
            }
            val type = types.firstOrNull { it.id == typeId }
            val tags = type?.tags.orEmpty()
            if (tags.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    tags.forEach { tag ->
                        FilterChip(tag in parseTags(note), { note = toggleTag(note, tag) }, { Text(tag) })
                    }
                }
            }
            val units = type?.let(::unitsOf).orEmpty()
            var unit by remember(typeId) {
                val own = event?.takeIf { it.typeId == typeId }?.let { eventUnit(it, type) }
                mutableStateOf((own ?: typeId?.let(lastUnit))?.takeIf { it in units } ?: units.firstOrNull())
            }
            if (units.isNotEmpty()) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text(if (units.size == 1) "Скільки, ${units.first()}" else "Скільки") },
                    isError = amount.isNotBlank() && parseAmount(amount) == null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (units.size > 1) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        units.forEach { u -> FilterChip(unit == u, { unit = u }, { Text(u) }) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                val startLabel = if (type?.hasEnd == true) "Початок" else "Час"
                OutlinedButton(onClick = { picking = Picking.START }) { Text("$startLabel: ${clock(time)}") }
                if (type?.hasEnd == true) {
                    OutlinedButton(onClick = { picking = Picking.END }) { Text("Кінець: " + (end?.let(::clock) ?: "—")) }
                    if (end != null) TextButton(onClick = { end = null }) { Text("Прибрати") }
                }
            }
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Нотатка") },
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = {
                    val hasEnd = type?.hasEnd == true
                    val dose = type?.unit?.let { parseAmount(amount) }
                    onSave(typeId!!, time, note, dose, unit.takeIf { dose != null }, end.takeIf { hasEnd })
                },
                enabled = typeId != null && (type?.unit == null || amount.isBlank() || parseAmount(amount) != null),
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text("Записати", style = MaterialTheme.typography.titleMedium) }
            if (event != null) {
                TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Видалити подію", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    picking?.let { target ->
        val initial = if (target == Picking.END) end ?: time else time
        val state = rememberTimePickerState(initial.hour, initial.minute, is24Hour = true)
        AlertDialog(
            onDismissRequest = { picking = null },
            confirmButton = {
                TextButton(onClick = {
                    val picked = LocalTime.of(state.hour, state.minute)
                    if (target == Picking.END) end = picked else time = picked
                    picking = null
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { picking = null }) { Text("Скасувати") } },
            text = { TimePicker(state) },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Видалити подію?") },
            confirmButton = { TextButton(onClick = onDelete) { Text("Видалити") } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Скасувати") } },
        )
    }
}

private enum class Picking { START, END }

private fun clock(time: LocalTime) = "%02d:%02d".format(time.hour, time.minute)

@Composable
private fun TypeTile(type: EventType, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Nursery.Sky else Color.Transparent)
            .border(if (selected) 3.dp else 0.dp, if (selected) Nursery.Bubblegum else Color.Transparent, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Sticker(type.icon, Nursery.sticker(type.order), 56.dp, if (selected) -6f else 0f)
        Text(type.name, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}
