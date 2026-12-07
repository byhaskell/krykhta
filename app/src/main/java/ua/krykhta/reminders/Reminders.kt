package ua.krykhta.reminders

import ua.krykhta.domain.Role
import ua.krykhta.domain.TypeSnapshot
import ua.krykhta.domain.isAlreadyDone
import ua.krykhta.domain.reconcile
import ua.krykhta.domain.repeatEvery
import java.time.Instant
import java.time.ZoneId

class Reminders(
    private val store: ReminderStore,
    private val scheduler: AlarmScheduler,
    private val notifier: Notifier,
    private val onChanged: (LocalState?) -> Unit,
) {
    suspend fun setFamily(familyId: String, uid: String, role: Role) {
        store.update { old ->
            if (old?.familyId == familyId && old.uid == uid) old.copy(role = role) else LocalState(familyId, uid, role)
        }
    }

    suspend fun sync(fresh: List<TypeSnapshot>) {
        var resetIds = emptySet<String>()
        val state = store.update { old ->
            old?.let {
                val r = reconcile(it.types, fresh)
                resetIds = r.resetIds
                it.copy(types = r.snapshots)
            }
        } ?: return
        resetIds.forEach(notifier::cancel)
        scheduleAll(state)
        onChanged(state)
    }

    suspend fun onAlarm(typeId: String, basedOnMs: Long?, serverLatest: Result<Instant?>) {
        val now = Instant.now()
        val newer = serverLatest.getOrNull()?.takeIf { isAlreadyDone(basedOnMs?.let(Instant::ofEpochMilli), it) }
        val state = store.update { s ->
            s?.withType(typeId) {
                if (newer != null) {
                    it.copy(lastEventAtMs = newer.toEpochMilli(), repeatAtMs = null)
                } else {
                    it.copy(repeatAtMs = (now + repeatEvery(it.rule)).toEpochMilli())
                }
            }
        } ?: return
        val type = state.types.firstOrNull { it.id == typeId } ?: return
        if (newer != null) notifier.cancel(typeId) else notifier.show(type, now)
        scheduler.schedule(type, now, ZoneId.systemDefault(), state.quietNights)
        onChanged(state)
    }

    suspend fun markDone(typeId: String, at: Instant) {
        notifier.cancel(typeId)
        setLast(typeId, at)
    }

    suspend fun undo(typeId: String, latest: Instant?) = setLast(typeId, latest)

    suspend fun syncDated(fresh: List<DatedSnapshot>) {
        var old = emptyList<DatedSnapshot>()
        val state = store.update { s ->
            old = s?.dated.orEmpty()
            s?.copy(dated = fresh)
        } ?: return
        val freshIds = fresh.map { it.id }.toSet()
        old.filter { it.id !in freshIds }.forEach { scheduler.cancelDated(it.id) }
        scheduleDated(state)
    }

    suspend fun quietNights(): Boolean = store.read()?.quietNights ?: false

    suspend fun setQuietNights(enabled: Boolean) {
        store.update { it?.copy(quietNights = enabled) }?.let(::scheduleAll)
    }

    suspend fun rescheduleAll() {
        // Після оновлення застосунку лаунчер показує початковий макет віджета, тож малюємо його знову.
        val state = store.read()
        state?.let {
            scheduleAll(it)
            scheduleDated(it)
        }
        onChanged(state)
    }

    suspend fun clear() {
        store.read()?.let { s ->
            s.types.forEach { scheduler.cancel(it.id) }
            s.dated.forEach { scheduler.cancelDated(it.id) }
        }
        notifier.cancelAll()
        store.update { null }
        onChanged(null)
    }

    private suspend fun setLast(typeId: String, at: Instant?) {
        val state = store.update { s ->
            s?.withType(typeId) { it.copy(lastEventAtMs = at?.toEpochMilli(), repeatAtMs = null) }
        } ?: return
        state.types.firstOrNull { it.id == typeId }
            ?.let { scheduler.schedule(it, Instant.now(), ZoneId.systemDefault(), state.quietNights) }
        onChanged(state)
    }

    private fun scheduleDated(state: LocalState) {
        val now = Instant.now()
        state.dated.forEach { scheduler.scheduleDated(it, now) }
    }

    private fun scheduleAll(state: LocalState) {
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        state.types.forEach { scheduler.schedule(it, now, zone, state.quietNights) }
    }
}
