package ua.krykhta.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import ua.krykhta.ui.calendar.CalendarScreen
import ua.krykhta.ui.calendar.CalendarViewModel
import ua.krykhta.ui.search.SearchScreen
import ua.krykhta.ui.stats.StatsScreen
import ua.krykhta.ui.types.TypesScreen

private enum class Route { CALENDAR, TYPES, SETTINGS, STATS, SEARCH }

@Composable
fun FamilyRoot(session: AppState.InFamily, vm: AppViewModel) {
    val journal = remember(session.family.id) { vm.journal(session.family.id) }
    val calendarVm = viewModel(key = session.family.id) { CalendarViewModel(journal) }
    val typeStates by vm.typeStates.collectAsStateWithLifecycle()
    val update by vm.update.collectAsStateWithLifecycle()
    val dateReminders by vm.dateReminders.collectAsStateWithLifecycle()
    val family by remember(session.family.id) { vm.observeFamily(session.family.id) }
        .collectAsStateWithLifecycle(session.family)
    var route by rememberSaveable { mutableStateOf(Route.CALENDAR) }
    val back = { route = Route.CALENDAR }
    BackHandler(enabled = route != Route.CALENDAR, onBack = back)
    val context = LocalContext.current
    var exactAlarmsAllowed by remember { mutableStateOf(true) }
    var notificationsAllowed by remember { mutableStateOf(true) }
    LifecycleResumeEffect(Unit) {
        exactAlarmsAllowed = vm.canScheduleExactAlarms()
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }

    when (route) {
        Route.CALENDAR -> CalendarScreen(
            session, family, journal, calendarVm, typeStates, dateReminders, exactAlarmsAllowed, notificationsAllowed,
            update, vm::installUpdate,
            onPhotoPicked = vm::setPhoto,
            onOpenTypes = { route = Route.TYPES },
            onOpenSettings = { route = Route.SETTINGS },
            onOpenStats = { route = Route.STATS },
            onOpenSearch = { route = Route.SEARCH },
        )
        Route.TYPES -> TypesScreen(typeStates.map { it.type }, journal, back)
        Route.SETTINGS -> SettingsScreen(session, family, vm, back)
        Route.STATS -> StatsScreen(typeStates.map { it.type }, journal, calendarVm, back)
        Route.SEARCH -> SearchScreen(typeStates.map { it.type }, journal, onOpenDay = {
            calendarVm.showDay(it)
            back()
        }, onBack = back)
    }
}
