package ua.krykhta.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import ua.krykhta.ui.theme.Nursery

@Composable
fun SettingsScreen(session: AppState.InFamily, busy: Boolean, error: String?, onLeave: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var confirmLeave by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Назад") }
            Text("Налаштування", style = MaterialTheme.typography.titleLarge)
        }
        Text("Дитина: ${session.family.childName}")
        Text("Ваша роль: ${session.role.label}")
        HorizontalDivider()
        Text("Код для приєднання", style = MaterialTheme.typography.titleMedium)
        Text(session.family.code, style = MaterialTheme.typography.displaySmall, fontFamily = FontFamily.Monospace)
        OutlinedButton(onClick = {
            context.getSystemService(ClipboardManager::class.java)
                .setPrimaryClip(ClipData.newPlainText("Код", session.family.code))
        }) { Text("Скопіювати") }
        HorizontalDivider()
        TextButton(onClick = { confirmLeave = true }, enabled = !busy) {
            Text("Вийти з сім'ї", color = MaterialTheme.colorScheme.error)
        }
        ErrorText(error)
        HorizontalDivider()
        Text(
            "Версія ${context.packageManager.getPackageInfo(context.packageName, 0).versionName}",
            color = Nursery.Muted,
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
                    onLeave()
                }) { Text("Вийти") }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Скасувати") } },
        )
    }
}
