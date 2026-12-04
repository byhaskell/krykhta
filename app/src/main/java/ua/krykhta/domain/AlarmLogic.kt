package ua.krykhta.domain

import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
data class TypeSnapshot(
    val id: String,
    val name: String,
    val icon: String,
    val hidden: Boolean,
    val rule: ReminderRule,
    val lastEventAtMs: Long?,
    val repeatAtMs: Long? = null,
)

fun alarmAt(due: Instant?, repeatAt: Instant?, now: Instant): Instant? = when {
    repeatAt != null -> maxOf(repeatAt, now)
    due != null -> maxOf(due, now)
    else -> null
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
