package ua.krykhta.ui

import android.app.Activity
import android.net.Uri
import androidx.credentials.exceptions.GetCredentialException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ua.krykhta.KrykhtaApp
import ua.krykhta.data.JoinException
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.DateReminder
import ua.krykhta.domain.Family
import ua.krykhta.domain.Role
import ua.krykhta.domain.doctorReport
import ua.krykhta.domain.TypeState
import ua.krykhta.domain.toSnapshot
import ua.krykhta.quickadd.removeQuickShortcuts
import ua.krykhta.quickadd.updateQuickShortcuts
import ua.krykhta.reminders.SyncWorker
import ua.krykhta.reminders.toSnapshot
import ua.krykhta.update.downloadApk
import ua.krykhta.update.fetchLatestVersion
import ua.krykhta.update.installApk
import ua.krykhta.update.installedVersionCode
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

sealed interface AppState {
    data object Loading : AppState
    data object SignedOut : AppState
    data class NoFamily(val uid: String) : AppState
    data class InFamily(val family: Family, val uid: String, val role: Role) : AppState
}

sealed interface Update {
    data class Available(val versionName: String) : Update
    data class Downloading(val progress: Float) : Update
    data object Ready : Update
    data object Failed : Update
}

class AppViewModel(private val app: KrykhtaApp) : ViewModel() {
    private val _state = MutableStateFlow<AppState>(AppState.Loading)
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _update = MutableStateFlow<Update?>(null)
    val update: StateFlow<Update?> = _update.asStateFlow()
    private val updateApk = File(app.cacheDir, "krykhta.apk")

    // Після виходу з сім'ї слухачі отримують PERMISSION_DENIED раніше, ніж зміниться стан.
    @OptIn(ExperimentalCoroutinesApi::class)
    val typeStates: StateFlow<List<TypeState>> = state
        .flatMapLatest { s ->
            if (s is AppState.InFamily) {
                app.reminders.setFamily(s.family.id, s.uid, s.role)
                SyncWorker.enqueue(app)
                journal(s.family.id).observeTypeStates()
                    .onEach { states ->
                        app.reminders.sync(states.map { it.toSnapshot() })
                        updateQuickShortcuts(app, states.map { it.type })
                    }
                    .catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val dateReminders: StateFlow<List<DateReminder>> = state
        .flatMapLatest { s ->
            if (s is AppState.InFamily) {
                app.reminders.setFamily(s.family.id, s.uid, s.role)
                journal(s.family.id).observeDateReminders()
                    .onEach { list -> app.reminders.syncDated(list.map { it.toSnapshot() }) }
                    .catch { emit(emptyList()) }
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun saveDateReminder(reminder: DateReminder) {
        val s = state.value as AppState.InFamily
        journal(s.family.id).saveDateReminder(reminder, s.uid)
    }

    fun deleteDateReminder(id: String) {
        journal((state.value as AppState.InFamily).family.id).deleteDateReminder(id)
    }

    fun journal(familyId: String) = JournalRepository(app.db, familyId)

    fun canScheduleExactAlarms() = app.scheduler.canSchedule()

    fun observeFamily(familyId: String): Flow<Family> = app.families.observeFamily(familyId).catch {}

    fun setPhoto(uri: Uri) = launchAction {
        val familyId = (state.value as AppState.InFamily).family.id
        val photo = withContext(Dispatchers.Default) { encodeChildPhoto(app, uri) }
        app.families.setPhoto(familyId, photo)
    }

    fun setChildName(name: String) {
        app.families.setChildName((state.value as AppState.InFamily).family.id, name.trim())
    }

    fun removePhoto() {
        app.families.setPhoto((state.value as AppState.InFamily).family.id, null)
    }

    fun setRole(role: Role) {
        val s = state.value as AppState.InFamily
        app.families.setRole(s.family.id, s.uid, role)
        _state.value = s.copy(role = role)
    }

    suspend fun quietNights(): Boolean = app.reminders.quietNights()

    fun setQuietNights(enabled: Boolean) {
        viewModelScope.launch { app.reminders.setQuietNights(enabled) }
    }

    suspend fun buildDoctorReport(childName: String, days: Int): String {
        val s = state.value as AppState.InFamily
        val zone = ZoneId.systemDefault()
        val to = LocalDate.now(zone)
        val from = to.minusDays(days - 1L)
        val events = journal(s.family.id).fetchRange(from.atStartOfDay(zone).toInstant(), Instant.now())
        return doctorReport(childName, typeStates.value.map { it.type }, events, from, to, zone)
    }

    init {
        launchAction { load(app.auth.currentUid()) }
        viewModelScope.launch {
            val latest = runCatching { fetchLatestVersion() }.getOrNull() ?: return@launch
            if (latest.versionCode > installedVersionCode(app)) _update.value = Update.Available(latest.versionName)
        }
    }

    fun installUpdate() {
        when (_update.value) {
            Update.Ready -> installApk(app, updateApk)
            is Update.Available, Update.Failed -> viewModelScope.launch {
                _update.value = Update.Downloading(0f)
                _update.value = try {
                    downloadApk(updateApk) { _update.value = Update.Downloading(it) }
                    installApk(app, updateApk)
                    Update.Ready
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Update.Failed
                }
            }
            is Update.Downloading, null -> Unit
        }
    }

    fun signIn(activity: Activity) = launchAction { load(app.auth.signIn(activity)) }

    fun create(role: Role, childName: String) = launchAction {
        val uid = (state.value as AppState.NoFamily).uid
        enter(uid, app.families.createFamily(uid, role, childName.trim()))
    }

    fun join(role: Role, code: String) = launchAction {
        val uid = (state.value as AppState.NoFamily).uid
        enter(uid, app.families.joinFamily(uid, role, code))
    }

    fun leave() = launchAction {
        val s = state.value as AppState.InFamily
        app.families.leaveFamily(s.family.id, s.uid)
        app.reminders.clear()
        removeQuickShortcuts(app)
        SyncWorker.cancel(app)
        _state.value = AppState.NoFamily(s.uid)
    }

    private suspend fun load(uid: String?) {
        if (uid == null) {
            _state.value = AppState.SignedOut
        } else {
            enter(uid, app.families.findMyFamily(uid))
        }
    }

    private fun enter(uid: String, family: Family?) {
        _state.value = if (family == null) {
            AppState.NoFamily(uid)
        } else {
            AppState.InFamily(family, uid, family.memberRoles.getValue(uid))
        }
        if (family != null) viewModelScope.launch { runCatching { app.families.upgradeTypes(family) } }
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            _busy.value = true
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: JoinException) {
                _error.value = when (e.reason) {
                    JoinException.Reason.NOT_FOUND -> "Сім'ю з таким кодом не знайдено"
                    JoinException.Reason.FULL -> "У сім'ї вже двоє батьків"
                }
            } catch (e: GetCredentialException) {
                _error.value = "Не вдалося увійти"
            } catch (e: Exception) {
                _error.value = "Немає зв'язку, спробуйте ще раз"
            } finally {
                _busy.value = false
            }
            if (_state.value == AppState.Loading) _state.value = AppState.SignedOut
        }
    }
}
