package ua.krykhta.data

import com.google.firebase.firestore.DocumentSnapshot
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.Family
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.Role
import java.time.Instant

fun ReminderRule.toFirestore(): Map<String, Any> = when (this) {
    ReminderRule.Off -> mapOf("mode" to "off")
    is ReminderRule.Interval -> mapOf("mode" to "interval", "hours" to hours)
    is ReminderRule.Days -> mapOf("mode" to "days", "days" to days, "time" to time)
}

fun reminderRuleFrom(map: Map<String, Any?>?): ReminderRule {
    val number = { key: String -> (map?.get(key) as? Number)?.toInt() }
    return when (map?.get("mode")) {
        "interval" -> number("hours")?.let { ReminderRule.Interval(it) }
        "days" -> {
            val days = number("days")
            val time = map["time"] as? String
            if (days != null && time != null) ReminderRule.Days(days, time) else null
        }
        else -> null
    } ?: ReminderRule.Off
}

fun DocumentSnapshot.toFamily() = Family(
    id = id,
    childName = getString("childName").orEmpty(),
    code = getString("code").orEmpty(),
    members = (get("members") as? List<*>).orEmpty().filterIsInstance<String>(),
    memberRoles = (get("memberRoles") as? Map<*, *>).orEmpty()
        .mapNotNull { (uid, role) -> Role.of(role as? String)?.let { uid as String to it } }
        .toMap(),
    photo = getString("photo"),
    typesVersion = getLong("typesVersion")?.toInt() ?: 0,
)

@Suppress("UNCHECKED_CAST")
fun DocumentSnapshot.toEventType() = EventType(
    id = id,
    name = getString("name").orEmpty(),
    icon = getString("icon").orEmpty(),
    hidden = getBoolean("hidden") ?: false,
    order = getLong("order")?.toInt() ?: 0,
    rule = reminderRuleFrom(get("reminder") as? Map<String, Any?>),
    tags = (get("tags") as? List<*>).orEmpty().filterIsInstance<String>(),
    quick = getBoolean("quick") ?: false,
)

fun DocumentSnapshot.toEvent() = Event(
    id = id,
    typeId = getString("typeId").orEmpty(),
    at = getTimestamp("at")?.toInstant() ?: Instant.EPOCH,
    note = getString("note"),
    byUid = getString("byUid").orEmpty(),
    byRole = Role.of(getString("byRole")) ?: Role.MAMA,
)

fun EventType.toFirestore(): Map<String, Any> = mapOf(
    "name" to name,
    "icon" to icon,
    "hidden" to hidden,
    "order" to order,
    "reminder" to rule.toFirestore(),
    "tags" to tags,
    "quick" to quick,
)
