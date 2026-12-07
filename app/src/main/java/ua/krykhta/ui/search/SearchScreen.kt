package ua.krykhta.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.matches
import ua.krykhta.ui.calendar.RoundButton
import ua.krykhta.ui.calendar.Sticker
import ua.krykhta.ui.calendar.formatDay
import ua.krykhta.ui.calendar.formatTime
import ua.krykhta.ui.theme.Nursery
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun SearchScreen(types: List<EventType>, journal: JournalRepository, onOpenDay: (LocalDate) -> Unit, onBack: () -> Unit) {
    val zone = ZoneId.systemDefault()
    val typesById = types.associateBy { it.id }
    var query by rememberSaveable { mutableStateOf("") }
    var events by remember { mutableStateOf<List<Event>?>(null) }
    var failed by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        focus.requestFocus()
        events = try {
            journal.fetchAll()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
            emptyList()
        }
    }
    val found = events.orEmpty().filter { matches(it, typesById[it.typeId], query) }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundButton("‹", Nursery.Lilac, onBack)
            Text("Пошук", style = MaterialTheme.typography.headlineMedium)
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            placeholder = { Text("Слово з нотатки або назва типу") },
            singleLine = true,
        )
        val hint = when {
            failed -> "Не вдалося завантажити записи, спробуйте ще раз"
            events == null -> "Завантажую записи…"
            query.isBlank() -> null
            found.isEmpty() -> "Нічого не знайдено"
            else -> null
        }
        hint?.let { Text(it, color = Nursery.Muted) }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(found, key = { it.id }) { event ->
                val type = typesById[event.typeId]
                val day = event.at.atZone(zone).toLocalDate()
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Nursery.Paper)
                        .clickable { onOpenDay(day) }.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Sticker(type?.icon.orEmpty(), Nursery.sticker(type?.order ?: 0), 40.dp)
                    Column(Modifier.weight(1f)) {
                        Text("${type?.name.orEmpty()}, ${formatDay(day)} ${day.year}, ${formatTime(event.at, zone)}", style = MaterialTheme.typography.titleSmall)
                        event.note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Nursery.Muted) }
                    }
                }
            }
        }
    }
}
