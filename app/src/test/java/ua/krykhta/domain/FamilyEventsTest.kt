package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class FamilyEventsTest {
    private val at = Instant.parse("2026-12-12T10:00:00Z")
    private val toilet = EventType("t1", "Туалет", "🚽", hidden = false, order = 0, rule = ReminderRule.Off, notifyFamily = true)
    private val feeding = EventType("t2", "Годування", "🍼", hidden = false, order = 1, rule = ReminderRule.Off)

    private fun added(typeId: String, byUid: String) =
        AddedEvent(Event("e-$typeId-$byUid", typeId, at, null, byUid, Role.MAMA), at)

    @Test fun otherParentsEventOfNotifiedType_shown() {
        val e = added("t1", "mama")
        assertEquals(listOf(toilet to e.event), familyEventsToShow(listOf(e), listOf(toilet, feeding), myUid = "tato"))
    }

    @Test fun ownEvent_skipped() =
        assertEquals(emptyList<Any>(), familyEventsToShow(listOf(added("t1", "tato")), listOf(toilet), myUid = "tato"))

    @Test fun typeWithoutFlag_skipped() =
        assertEquals(emptyList<Any>(), familyEventsToShow(listOf(added("t2", "mama")), listOf(feeding), myUid = "tato"))

    @Test fun hiddenType_skipped() = assertEquals(
        emptyList<Any>(),
        familyEventsToShow(listOf(added("t1", "mama")), listOf(toilet.copy(hidden = true)), myUid = "tato"),
    )
}
