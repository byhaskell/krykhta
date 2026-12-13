package ua.krykhta.ui.types

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.EventType
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.dayWord
import ua.krykhta.ui.calendar.RoundButton
import ua.krykhta.ui.calendar.Sticker
import ua.krykhta.ui.calendar.formatDay
import ua.krykhta.ui.theme.Nursery
import java.time.LocalDate

fun ruleLabel(rule: ReminderRule): String = when (rule) {
    ReminderRule.Off -> "Без нагадувань"
    is ReminderRule.Interval -> "Кожні ${rule.hours} год" + rule.until?.let { ", курс до ${formatDay(LocalDate.parse(it))}" }.orEmpty()
    is ReminderRule.Days -> "Нагадати, якщо не було ${rule.days} ${dayWord(rule.days)}, о ${rule.time}"
}

@Composable
fun TypesScreen(types: List<EventType>, journal: JournalRepository, onBack: () -> Unit) {
    var editing by remember { mutableStateOf<EventType?>(null) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundButton("‹", Nursery.Lilac, onBack)
            Text("Типи подій", style = MaterialTheme.typography.headlineMedium)
        }
        types.sortedBy { it.order }.forEach { type ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Nursery.Paper)
                    .clickable { editing = type }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Sticker(type.icon, if (type.hidden) Nursery.Sky else Nursery.sticker(type.order), 44.dp)
                Column(Modifier.weight(1f)) {
                    Text(type.name, style = MaterialTheme.typography.titleMedium, color = if (type.hidden) muted else Nursery.Ink)
                    Text(
                        if (type.hidden) "Приховано" else ruleLabel(type.rule),
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }
            }
        }
        Button(onClick = {
            val order = (types.maxOfOrNull { it.order } ?: -1) + 1
            editing = EventType("", "", "", hidden = false, order = order, rule = ReminderRule.Off)
        }) { Text("Новий тип") }
    }

    editing?.let { type ->
        // Без key стан редактора лишається від попереднього типу й зберігається в інший.
        key(type.id, type.order) {
            TypeEditor(
                type = type,
                types = types,
                onSave = {
                    journal.saveType(it)
                    editing = null
                },
                onDismiss = { editing = null },
            )
        }
    }
}
