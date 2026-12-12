package ua.krykhta.domain

import java.time.Instant

data class AddedEvent(val event: Event, val createdAt: Instant)

fun familyEventsToShow(added: List<AddedEvent>, types: List<EventType>, myUid: String): List<Pair<EventType, Event>> {
    val notified = types.filter { it.notifyFamily && !it.hidden }.associateBy { it.id }
    return added.map { it.event }
        .filter { it.byUid != myUid }
        .mapNotNull { event -> notified[event.typeId]?.let { it to event } }
}
