package ua.krykhta.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import ua.krykhta.domain.Role

@Composable
fun OnboardingScreen(
    error: String?,
    busy: Boolean,
    onCreate: (Role, String) -> Unit,
    onJoin: (Role, String) -> Unit,
) {
    var role by rememberSaveable { mutableStateOf<Role?>(null) }
    var childName by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Хто ви?", style = MaterialTheme.typography.titleLarge)
        RolePicker(role) { role = it }

        HorizontalDivider()
        Text("Нова сім'я", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = childName,
            onValueChange = { childName = it },
            label = { Text("Ім'я дитини") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = { onCreate(role!!, childName) },
            enabled = !busy && role != null && childName.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Створити сім'ю") }

        HorizontalDivider()
        Text("Приєднатися до сім'ї", style = MaterialTheme.typography.titleMedium)
        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text("Код") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(
            onClick = { onJoin(role!!, code) },
            enabled = !busy && role != null && code.isNotBlank(),
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Приєднатися") }

        ErrorText(error)
    }
}

@Composable
fun RolePicker(selected: Role?, onSelect: (Role) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Role.entries.forEach { r ->
            FilterChip(selected = selected == r, onClick = { onSelect(r) }, label = { Text(r.label) })
        }
    }
}
