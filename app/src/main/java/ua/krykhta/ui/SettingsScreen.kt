package ua.krykhta.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ua.krykhta.domain.DateReminder
import ua.krykhta.domain.Family
import ua.krykhta.domain.Role
import ua.krykhta.domain.dayWord
import ua.krykhta.domain.upcoming
import ua.krykhta.ui.calendar.ChildAvatar
import ua.krykhta.ui.calendar.RoundButton
import ua.krykhta.ui.calendar.formatDay
import ua.krykhta.ui.calendar.formatTime
import ua.krykhta.ui.theme.Nursery
import java.time.Instant
import java.time.ZoneId

private val REPORT_DAYS = listOf(7, 14, 30)

@Composable
fun SettingsScreen(session: AppState.InFamily, family: Family, vm: AppViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var confirmLeave by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var quietNights by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(Unit) { quietNights = vm.quietNights() }
    var reportDays by rememberSaveable { mutableIntStateOf(REPORT_DAYS[1]) }
    var reportError by remember { mutableStateOf<String?>(null) }
    val dateReminders by vm.dateReminders.collectAsStateWithLifecycle()
    var editingReminder by remember { mutableStateOf<DateReminder?>(null) }
    var addingReminder by remember { mutableStateOf(false) }
    val zone = ZoneId.systemDefault()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundButton("‹", Nursery.Lilac, onBack)
            Text("Налаштування", style = MaterialTheme.typography.headlineMedium)
        }

        Section {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChildAvatar(family.photo, vm::setPhoto)
                Column(Modifier.weight(1f)) {
                    Text(family.childName, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
                    Text(
                        if (family.photo == null) "Торкніться 📷, щоб додати фото" else "Прибрати фото",
                        Modifier.clickable(enabled = family.photo != null, onClick = vm::removePhoto),
                        style = MaterialTheme.typography.bodySmall,
                        color = Nursery.Muted,
                    )
                }
                RoundButton("✏️", Nursery.Sun) { renaming = true }
            }
        }

        Section("Хто ви") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Role.entries.forEach { role ->
                    val color = if (role == Role.MAMA) Nursery.Bubblegum else Nursery.Lilac
                    Pill(role.label, if (session.role == role) color else Nursery.Sky) { vm.setRole(role) }
                }
            }
        }

        Section("Код для приєднання") {
            Text(session.family.code, style = MaterialTheme.typography.displaySmall, fontFamily = FontFamily.Monospace)
            Text(
                "Другий з батьків вводить його після входу через Google.",
                style = MaterialTheme.typography.bodySmall,
                color = Nursery.Muted,
            )
            Pill("Скопіювати", Nursery.Mint) {
                context.getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText("Код", session.family.code))
            }
        }

        Section("Нагадування вночі") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Не нагадувати з 22:00 до 07:00")
                    Text(
                        "Для нагадувань «кожні N год». Діє лише на цьому телефоні.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Nursery.Muted,
                    )
                }
                Switch(
                    checked = quietNights == true,
                    enabled = quietNights != null,
                    onCheckedChange = {
                        quietNights = it
                        vm.setQuietNights(it)
                    },
                )
            }
        }

        Section("Нагадування на дату") {
            Text(
                "Щеплення, лікар, аналізи: сповіщення прийде обом батькам.",
                style = MaterialTheme.typography.bodySmall,
                color = Nursery.Muted,
            )
            upcoming(dateReminders, Instant.now()).forEach { r ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Nursery.Sky)
                        .clickable { editingReminder = r }.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🔔 ${r.title}", Modifier.weight(1f), maxLines = 1)
                    Text(
                        "${formatDay(r.at.atZone(zone).toLocalDate())} о ${formatTime(r.at, zone)}",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Pill("Додати нагадування", Nursery.Mint) { addingReminder = true }
        }

        Section("Звіт для лікаря") {
            Text(
                "Усі записи за період: можна надіслати в месенджер або показати на прийомі.",
                style = MaterialTheme.typography.bodySmall,
                color = Nursery.Muted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                REPORT_DAYS.forEach { d ->
                    Pill("$d ${dayWord(d)}", if (reportDays == d) Nursery.Sun else Nursery.Sky) { reportDays = d }
                }
            }
            Pill("Поділитися звітом", Nursery.Mint) {
                reportError = null
                scope.launch {
                    try {
                        val text = vm.buildDoctorReport(family.childName, reportDays)
                        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(send, "Звіт для лікаря"))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        reportError = "Не вдалося зібрати звіт, спробуйте ще раз"
                    }
                }
            }
            ErrorText(reportError)
        }

        TextButton(onClick = { confirmLeave = true }, enabled = !busy) {
            Text("Вийти з сім'ї", color = MaterialTheme.colorScheme.error)
        }
        ErrorText(error)
        Text(
            "Версія ${context.packageManager.getPackageInfo(context.packageName, 0).versionName}",
            Modifier.padding(horizontal = 12.dp),
            color = Nursery.Muted,
        )
    }

    if (addingReminder || editingReminder != null) {
        val close = {
            addingReminder = false
            editingReminder = null
        }
        DateReminderDialog(
            reminder = editingReminder,
            zone = zone,
            onSave = {
                vm.saveDateReminder(it)
                close()
            },
            onDelete = {
                editingReminder?.let { vm.deleteDateReminder(it.id) }
                close()
            },
            onDismiss = close,
        )
    }

    if (renaming) {
        var name by remember { mutableStateOf(family.childName) }
        AlertDialog(
            onDismissRequest = { renaming = false },
            title = { Text("Ім'я дитини") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(
                    onClick = {
                        vm.setChildName(name)
                        renaming = false
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Зберегти") }
            },
            dismissButton = { TextButton(onClick = { renaming = false }) { Text("Скасувати") } },
        )
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Вийти з сім'ї?") },
            text = { Text("Записані події залишаться.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    vm.leave()
                }) { Text("Вийти") }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Скасувати") } },
        )
    }
}

@Composable
internal fun Section(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Nursery.Paper).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (title != null) Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
internal fun Pill(text: String, color: Color, onClick: () -> Unit) {
    Text(
        text,
        Modifier.clip(RoundedCornerShape(50)).background(color).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        style = MaterialTheme.typography.labelLarge,
        fontSize = 15.sp,
        color = Nursery.contentOn(color),
    )
}
