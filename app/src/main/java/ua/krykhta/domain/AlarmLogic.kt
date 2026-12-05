package ua.krykhta.domain

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

@Serializable
data class TypeSnapshot(
    val id: String,
    val name: String,
    val icon: String,
    val hidden: Boolean,
    val rule: ReminderRule,
    val lastEventAtMs: Long?,
    val repeatAtMs: Long? = null,
    val quick: Boolean = false,
)

fun alarmAt(due: Instant?, repeatAt: Instant?, now: Instant): Instant? = when {
    repeatAt != null -> maxOf(repeatAt, now)
    due != null -> maxOf(due, now)
    else -> null
}

private val QUIET_FROM = LocalTime.of(22, 0)
private val QUIET_UNTIL = LocalTime.of(7, 0)

fun outsideQuietHours(at: Instant, zone: ZoneId): Instant {
    val local = at.atZone(zone)
    val time = local.toLocalTime()
    return when {
        time >= QUIET_FROM -> local.toLocalDate().plusDays(1).atTime(QUIET_UNTIL).atZone(zone).toInstant()
        time < QUIET_UNTIL -> local.toLocalDate().atTime(QUIET_UNTIL).atZone(zone).toInstant()
        else -> at
    }
}

// Сховище тримає мілісекунди, а Firestore повертає мікросекунди.
fun isAlreadyDone(basedOn: Instant?, serverLatest: Instant?): Boolean =
    serverLatest != null && (basedOn == null || serverLatest.toEpochMilli() > basedOn.toEpochMilli())

data class Reconciled(val snapshots: List<TypeSnapshot>, val resetIds: Set<String>)

fun reconcile(old: List<TypeSnapshot>, fresh: List<TypeSnapshot>): Reconciled {
    val oldById = old.associateBy { it.id }
    val resetIds = mutableSetOf<String>()
    val snapshots = fresh.map { new ->
        val prev = oldById[new.id] ?: return@map new.copy(repeatAtMs = null)
        val same = prev.lastEventAtMs == new.lastEventAtMs && prev.rule == new.rule && prev.hidden == new.hidden
        if (same) {
            new.copy(repeatAtMs = prev.repeatAtMs)
        } else {
            resetIds += new.id
            new.copy(repeatAtMs = null)
        }
    }
    return Reconciled(snapshots, resetIds)
}
