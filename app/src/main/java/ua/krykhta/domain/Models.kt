package ua.krykhta.domain

import java.time.Instant

enum class Role(val id: String, val label: String) {
    MAMA("mama", "мама"),
    TATO("tato", "тато");

    companion object {
        fun of(id: String?): Role? = entries.firstOrNull { it.id == id }
    }
}

data class Family(
    val id: String,
    val childName: String,
    val code: String,
    val members: List<String>,
    val memberRoles: Map<String, Role>,
    val photo: String? = null,
    val typesVersion: Int = 0,
)

data class EventType(
    val id: String,
    val name: String,
    val icon: String,
    val hidden: Boolean,
    val order: Int,
    val rule: ReminderRule,
    val tags: List<String> = emptyList(),
    val quick: Boolean = false,
)

fun parseTags(text: String): List<String> = text.split(',').map { it.trim() }.filter { it.isNotEmpty() }

// Лаунчери показують у меню іконки щонайбільше 4–5 ярликів.
fun quickTypes(types: List<EventType>): List<EventType> =
    types.filter { it.quick && !it.hidden }.sortedBy { it.order }.take(4)

data class Event(
    val id: String,
    val typeId: String,
    val at: Instant,
    val note: String?,
    val byUid: String,
    val byRole: Role,
)

data class TypeState(val type: EventType, val lastEventAt: Instant?)

fun TypeState.toSnapshot() = TypeSnapshot(
    id = type.id,
    name = type.name,
    icon = type.icon,
    hidden = type.hidden,
    rule = type.rule,
    lastEventAtMs = lastEventAt?.toEpochMilli(),
)

// Збільшити, коли змінюється набір типів за замовчуванням: старі сім'ї отримають оновлення при вході.
const val TYPES_VERSION = 3

val TOILET = EventType(
    "", "Туалет", "🚽", hidden = false, order = 2, rule = ReminderRule.Days(3, "10:00"),
    tags = listOf("твердий", "нормальний", "рідкий"), quick = true,
)
val LAXATIVE = EventType("", "Проносне", "💧", hidden = false, order = 6, rule = ReminderRule.Off, quick = true)

val DEFAULT_TYPES = listOf(
    EventType("", "Годування", "🍼", hidden = false, order = 0, rule = ReminderRule.Off),
    EventType("", "Ліки", "💊", hidden = false, order = 1, rule = ReminderRule.Off),
    TOILET,
    EventType("", "Сон", "😴", hidden = false, order = 3, rule = ReminderRule.Off),
    EventType("", "Купання", "🛁", hidden = false, order = 4, rule = ReminderRule.Off),
    EventType("", "Температура", "🌡️", hidden = false, order = 5, rule = ReminderRule.Off),
    LAXATIVE,
)
