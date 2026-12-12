package ua.krykhta.data

import com.google.android.gms.tasks.Task
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import ua.krykhta.domain.AddedEvent
import ua.krykhta.domain.DateReminder
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.Role
import ua.krykhta.domain.TypeState
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

class EventWrite(val id: String, val task: Task<Void>)

class JournalRepository(db: FirebaseFirestore, familyId: String) {
    private val family = db.collection("families").document(familyId)
    private val types = family.collection("types")
    private val events = family.collection("events")
    private val dateReminders = family.collection("reminders")

    fun observeTypes(): Flow<List<EventType>> =
        types.orderBy("order").snapshots().map { it.documents.map { d -> d.toEventType() } }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeTypeStates(): Flow<List<TypeState>> = observeTypes().flatMapLatest { list ->
        if (list.isEmpty()) {
            flowOf(emptyList())
        } else {
            combine(list.map { type -> latestQuery(type.id).snapshots().map { TypeState(type, it.latestAt()) } }) {
                it.toList()
            }
        }
    }

    fun observeMonth(month: YearMonth, zone: ZoneId): Flow<List<Event>> {
        val start = month.atDay(1).atStartOfDay(zone).toInstant()
        val end = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant()
        return events.whereGreaterThanOrEqualTo("at", Timestamp(start))
            .whereLessThan("at", Timestamp(end))
            .orderBy("at")
            .snapshots()
            .map { it.documents.map { d -> d.toEvent() } }
    }

    suspend fun fetchRange(from: Instant, until: Instant): List<Event> =
        events.whereGreaterThanOrEqualTo("at", Timestamp(from))
            .whereLessThan("at", Timestamp(until))
            .orderBy("at")
            .get().await()
            .documents.map { it.toEvent() }

    suspend fun fetchTypeStates(): List<TypeState> =
        types.orderBy("order").get().await().documents
            .map { it.toEventType() }
            .map { TypeState(it, latestEventAt(it.id)) }

    // createdAt має мікросекунди, а позначка — мілісекунди, тож +1 мс, щоб не показати ту саму подію знову.
    suspend fun fetchAddedSince(since: Instant): List<AddedEvent> =
        events.whereGreaterThanOrEqualTo("createdAt", Timestamp(since.plusMillis(1)))
            .orderBy("createdAt")
            .get().await()
            .documents.mapNotNull { d -> d.getTimestamp("createdAt")?.let { AddedEvent(d.toEvent(), it.toInstant()) } }

    suspend fun latestEventAt(typeId: String): Instant? = latestQuery(typeId).get().await().latestAt()

    // UI не чекає Task: офлайн він завершується лише після синхронізації.
    fun addEvent(
        typeId: String,
        at: Instant,
        note: String?,
        uid: String,
        role: Role,
        amount: Double? = null,
        endAt: Instant? = null,
        unit: String? = null,
    ): EventWrite = events.document().let { doc ->
        EventWrite(
            doc.id,
            doc.set(
                mapOf(
                    "typeId" to typeId,
                    "at" to Timestamp(at),
                    "note" to note?.takeIf { it.isNotBlank() },
                    "amount" to amount,
                    "unit" to unit,
                    "endAt" to endAt?.let(::Timestamp),
                    "byUid" to uid,
                    "byRole" to role.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ),
        )
    }

    fun updateEvent(event: Event) {
        events.document(event.id).update(
            mapOf(
                "typeId" to event.typeId,
                "at" to Timestamp(event.at),
                "note" to event.note?.takeIf { it.isNotBlank() },
                "amount" to event.amount,
                "unit" to event.unit,
                "endAt" to event.endAt?.let(::Timestamp),
            ),
        )
    }

    // Індекс typeId ↑, at ↓ уже є, тож читаємо від нових і перевертаємо.
    fun observeTypeEvents(typeId: String): Flow<List<Event>> =
        events.whereEqualTo("typeId", typeId).orderBy("at", Query.Direction.DESCENDING)
            .snapshots()
            .map { it.documents.map { d -> d.toEvent() }.reversed() }

    suspend fun fetchAll(): List<Event> =
        events.orderBy("at", Query.Direction.DESCENDING).get().await().documents.map { it.toEvent() }

    fun observeDateReminders(): Flow<List<DateReminder>> =
        dateReminders.orderBy("at").snapshots().map { it.documents.map { d -> d.toDateReminder() } }

    suspend fun fetchDateReminders(): List<DateReminder> =
        dateReminders.orderBy("at").get().await().documents.map { it.toDateReminder() }

    fun saveDateReminder(reminder: DateReminder, uid: String) {
        val doc = if (reminder.id.isEmpty()) dateReminders.document() else dateReminders.document(reminder.id)
        doc.set(mapOf("title" to reminder.title, "at" to Timestamp(reminder.at), "byUid" to uid))
    }

    fun deleteDateReminder(id: String) {
        dateReminders.document(id).delete()
    }

    fun deleteEvent(eventId: String) {
        events.document(eventId).delete()
    }

    fun saveType(type: EventType) {
        val doc = if (type.id.isEmpty()) types.document() else types.document(type.id)
        doc.set(type.toFirestore())
    }

    private fun latestQuery(typeId: String): Query =
        events.whereEqualTo("typeId", typeId).orderBy("at", Query.Direction.DESCENDING).limit(1)

    private fun QuerySnapshot.latestAt(): Instant? = documents.firstOrNull()?.getTimestamp("at")?.toInstant()
}
