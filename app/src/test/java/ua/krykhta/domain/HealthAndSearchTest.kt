package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class HealthAndSearchTest {
    private val laxative = EventType("l", "Проносне", "💧", false, 6, ReminderRule.Off, unit = "мл, г")
    private fun event(note: String?, typeId: String = "l") = Event("e", typeId, Instant.EPOCH, note, "u", Role.MAMA)

    @Test fun isHigh_onlyCelsiusFromThreshold() =
        assertEquals(
            listOf(true, true, false, false),
            listOf(isHigh(38.0, "°C"), isHigh(39.2, "°C"), isHigh(37.9, "°C"), isHigh(40.0, "мл")),
        )

    @Test fun matches_noteOrTypeNameIgnoringCase() =
        assertEquals(
            listOf(true, true, false, false),
            listOf(
                matches(event("Дали Лактулозу"), laxative, "лактулоз"),
                matches(event(null), laxative, "ПРОНОС"),
                matches(event("висип"), laxative, "кашель"),
                matches(event("щось"), laxative, "  "),
            ),
        )

    @Test fun upcoming_futureSortedByTime() {
        val now = Instant.parse("2026-12-07T10:00:00Z")
        val list = listOf(
            DateReminder("b", "Аналізи", Instant.parse("2026-12-20T08:00:00Z")),
            DateReminder("a", "Щеплення", Instant.parse("2026-12-15T08:00:00Z")),
            DateReminder("c", "Минуле", Instant.parse("2026-12-01T08:00:00Z")),
        )
        assertEquals(listOf("a", "b"), upcoming(list, now).map { it.id })
    }
}
