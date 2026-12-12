package ua.krykhta.reminders

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import ua.krykhta.domain.DateReminder
import ua.krykhta.domain.Role
import ua.krykhta.domain.TypeSnapshot

@Serializable
data class LocalState(
    val familyId: String,
    val uid: String,
    val role: Role,
    val types: List<TypeSnapshot> = emptyList(),
    val quietNights: Boolean = false,
    val dated: List<DatedSnapshot> = emptyList(),
    val familySeenAtMs: Long? = null,
)

@Serializable
data class DatedSnapshot(val id: String, val title: String, val atMs: Long)

fun DateReminder.toSnapshot() = DatedSnapshot(id, title, at.toEpochMilli())

fun LocalState.withType(typeId: String, change: (TypeSnapshot) -> TypeSnapshot) =
    copy(types = types.map { if (it.id == typeId) change(it) else it })

private val Context.dataStore by preferencesDataStore("reminders")
private val STATE = stringPreferencesKey("state")

class ReminderStore(private val context: Context) {
    suspend fun read(): LocalState? = context.dataStore.data.first()[STATE]?.let { Json.decodeFromString(it) }

    suspend fun update(transform: (LocalState?) -> LocalState?): LocalState? {
        var result: LocalState? = null
        context.dataStore.edit { prefs ->
            result = transform(prefs[STATE]?.let { Json.decodeFromString<LocalState>(it) })
            result?.let { prefs[STATE] = Json.encodeToString(it) } ?: prefs.remove(STATE)
        }
        return result
    }
}
