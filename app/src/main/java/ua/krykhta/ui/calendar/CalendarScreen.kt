package ua.krykhta.ui.calendar

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.Celebration
import ua.krykhta.domain.DateReminder
import ua.krykhta.domain.Event
import ua.krykhta.domain.celebrationFor
import ua.krykhta.domain.Family
import ua.krykhta.domain.TypeState
import ua.krykhta.domain.defaultEventTime
import ua.krykhta.domain.endAfter
import ua.krykhta.ui.AppState
import ua.krykhta.ui.Update
import ua.krykhta.ui.decodeChildPhoto
import ua.krykhta.ui.theme.Nursery
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

// Новий об'єкт на кожен запис, щоб ефект перезапускався й для двох однакових подій поспіль.
private class Cheer(val kind: Celebration, val icon: String)

private sealed interface Editing {
    data object New : Editing
    data class Existing(val event: Event) : Editing
}

@Composable
fun CalendarScreen(
    session: AppState.InFamily,
    family: Family,
    journal: JournalRepository,
    vm: CalendarViewModel,
    typeStates: List<TypeState>,
    dateReminders: List<DateReminder>,
    exactAlarmsAllowed: Boolean,
    notificationsAllowed: Boolean,
    update: Update?,
    onUpdate: () -> Unit,
    onPhotoPicked: (Uri) -> Unit,
    onOpenTypes: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSearch: () -> Unit,
) {
    val zone = ZoneId.systemDefault()
    val month by vm.month.collectAsStateWithLifecycle()
    val selectedDay by vm.selectedDay.collectAsStateWithLifecycle()
    val monthEvents by vm.monthEvents.collectAsStateWithLifecycle()
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = Instant.now()
        }
    }
    var editing by remember { mutableStateOf<Editing?>(null) }
    var celebration by remember { mutableStateOf<Cheer?>(null) }
    val lastUnit = { typeId: String -> monthEvents.filter { it.typeId == typeId && it.unit != null }.maxByOrNull { it.at }?.unit }

    val types = typeStates.map { it.type }
    val typesById = types.associateBy { it.id }
    val today = now.atZone(zone).toLocalDate()
    val dayEvents = monthEvents.filter { it.at.atZone(zone).toLocalDate() == selectedDay }

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChildAvatar(family.photo, onPhotoPicked)
                Text(family.childName, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium, maxLines = 1)
                Text(
                    "Типи",
                    Modifier.clip(RoundedCornerShape(50)).background(Nursery.Mint).clickable(onClick = onOpenTypes)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Nursery.contentOn(Nursery.Mint),
                )
                StatsButton(onOpenStats)
                RoundButton("⚙️", Nursery.Paper, onOpenSettings)
            }
            if (update != null) UpdateBanner(update, onUpdate)
            if (!notificationsAllowed) {
                WarningBanner(
                    "Сповіщення вимкнено — нагадування не з'являтимуться.",
                    "Увімкнути сповіщення",
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, LocalContext.current.packageName),
                )
            }
            if (!exactAlarmsAllowed) {
                WarningBanner(
                    "Без дозволу на точні будильники нагадування не прийдуть вчасно.",
                    "Дозволити точні будильники",
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:${LocalContext.current.packageName}".toUri()),
                )
            }
            SinceCards(typeStates, now, zone)
            MonthGrid(
                month, selectedDay, today, monthEvents, types, zone,
                onDayClick = {
                    vm.select(it)
                    editing = Editing.New
                },
                onPrev = vm::prevMonth,
                onNext = vm::nextMonth,
            )
            val lastById = typeStates.associate { it.type.id to it.lastEventAt }
            val dayReminders = dateReminders.filter { it.at.atZone(zone).toLocalDate() == selectedDay }
            DayPanel(selectedDay, today, dayEvents, dayReminders, typesById, zone, monthEvents, { lastById[it] }) {
                editing = Editing.Existing(it)
            }
            NextReminders(typeStates, now, zone)
            Text(
                "🔍 Знайти в записах",
                Modifier.align(Alignment.CenterHorizontally).clip(RoundedCornerShape(50)).background(Nursery.Paper)
                    .clickable(onClick = onOpenSearch).padding(horizontal = 20.dp, vertical = 12.dp),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        celebration?.let { c ->
            key(c) { CelebrationOverlay(c.kind, c.icon) { celebration = null } }
        }
    }

    when (val e = editing) {
        null -> Unit
        Editing.New -> EventEditor(
            event = null,
            day = selectedDay,
            types = types.filter { !it.hidden },
            initialTime = defaultEventTime(selectedDay, ZonedDateTime.now(zone)),
            initialEnd = null,
            lastUnit = lastUnit,
            onSave = { typeId, time, note, amount, unit, end ->
                val at = selectedDay.atTime(time).atZone(zone).toInstant()
                journal.addEvent(typeId, at, note, session.uid, session.role, amount, end?.let { endAfter(at, it, zone) }, unit)
                editing = null
                typesById[typeId]?.let { celebration = Cheer(celebrationFor(it.icon), it.icon) }
            },
            onDelete = {},
            onDismiss = { editing = null },
        )
        is Editing.Existing -> EventEditor(
            event = e.event,
            day = e.event.at.atZone(zone).toLocalDate(),
            types = types.filter { !it.hidden || it.id == e.event.typeId },
            initialTime = e.event.at.atZone(zone).toLocalTime(),
            initialEnd = e.event.endAt?.atZone(zone)?.toLocalTime(),
            lastUnit = lastUnit,
            onSave = { typeId, time, note, amount, unit, end ->
                val at = e.event.at.atZone(zone).toLocalDate().atTime(time).atZone(zone).toInstant()
                val endAt = end?.let { endAfter(at, it, zone) }
                journal.updateEvent(e.event.copy(typeId = typeId, at = at, note = note, amount = amount, unit = unit, endAt = endAt))
                editing = null
            },
            onDelete = {
                journal.deleteEvent(e.event.id)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
private fun WarningBanner(text: String, action: String, intent: Intent) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(text)
        TextButton(onClick = { context.startActivity(intent) }) { Text(action) }
    }
}

private val STATS_BARS = listOf(Nursery.Mint to 0.45f, Nursery.Sun to 0.8f, Nursery.Bubblegum to 0.6f)

@Composable
private fun StatsButton(onClick: () -> Unit) {
    Canvas(Modifier.size(40.dp).clip(CircleShape).background(Nursery.Paper).clickable(onClick = onClick)) {
        val barWidth = 6.dp.toPx()
        val gap = 3.dp.toPx()
        val bottom = size.height - 11.dp.toPx()
        val maxHeight = size.height - 22.dp.toPx()
        var left = (size.width - STATS_BARS.size * barWidth - (STATS_BARS.size - 1) * gap) / 2
        STATS_BARS.forEach { (color, share) ->
            val height = maxHeight * share
            drawRoundRect(color, Offset(left, bottom - height), Size(barWidth, height), CornerRadius(barWidth / 2))
            left += barWidth + gap
        }
    }
}

@Composable
fun ChildAvatar(photo: String?, onPicked: (Uri) -> Unit) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let(onPicked) }
    val image = remember(photo) { photo?.let(::decodeChildPhoto) }
    var viewing by remember { mutableStateOf(false) }
    val pick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    Box(
        Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(Nursery.Paper)
            .padding(3.dp)
            .clip(CircleShape)
            .background(Nursery.Peach)
            .clickable { if (image != null) viewing = true else pick() },
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) {
            Image(image, contentDescription = "Фото дитини", Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text("📷", fontSize = 24.sp)
        }
    }
    if (viewing && image != null) {
        Dialog(onDismissRequest = { viewing = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(32.dp)).background(Nursery.Paper).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    image,
                    contentDescription = "Фото дитини",
                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(24.dp)),
                    contentScale = ContentScale.Crop,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { viewing = false }) { Text("Закрити") }
                    Button(onClick = {
                        viewing = false
                        pick()
                    }) { Text("Замінити фото") }
                }
            }
        }
    }
}
