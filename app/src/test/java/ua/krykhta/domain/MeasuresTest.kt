package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

class MeasuresTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private fun kyiv(s: String): Instant = LocalDateTime.parse(s).atZone(zone).toInstant()
    private fun event(typeId: String, at: String, end: String? = null) =
        Event(at, typeId, kyiv(at), null, "u", Role.MAMA, endAt = end?.let(::kyiv))

    @Test fun parseAmount_acceptsCommaAndRejectsJunk() =
        assertEquals(listOf(2.5, 3.0, null, null, null), listOf("2,5", " 3 ", "", "abc", "0").map(::parseAmount))

    @Test fun formatAmount_dropsZerosAndUsesComma() =
        assertEquals(listOf("2,5", "3", "0,33"), listOf(2.5, 3.0, 0.333).map(::formatAmount))

    @Test fun amountText_withAndWithoutUnit() =
        assertEquals(listOf("2,5 мл", "3"), listOf(amountText(2.5, "мл"), amountText(3.0, null)))

    @Test fun durationText_hoursAndMinutes() =
        assertEquals(
            listOf("9 год 30 хв", "45 хв", "9 год"),
            listOf(Duration.ofMinutes(570), Duration.ofMinutes(45), Duration.ofHours(9)).map(::durationText),
        )

    @Test fun endAfter_earlierTimeMeansNextDay() =
        assertEquals(kyiv("2026-12-03T06:30"), endAfter(kyiv("2026-12-02T21:00"), LocalTime.of(6, 30), zone))

    @Test fun endAfter_laterTimeSameDay() =
        assertEquals(kyiv("2026-12-03T15:00"), endAfter(kyiv("2026-12-03T13:00"), LocalTime.of(15, 0), zone))

    @Test fun effectAfter_firstEffectEventAfter() =
        assertEquals(
            Duration.ofHours(14),
            effectAfter(
                event("l", "2026-12-01T09:00"),
                listOf(event("t", "2026-12-02T08:00"), event("t", "2026-11-30T10:00"), event("t", "2026-12-01T23:00")),
                "t",
            ),
        )

    @Test fun effectAfter_noneYet() =
        assertEquals(null, effectAfter(event("l", "2026-12-01T09:00"), listOf(event("t", "2026-11-30T10:00")), "t"))

    @Test fun effectText_minutesHoursDays() =
        assertEquals(
            listOf("через 30 хв", "через 14 год", "через 2 дні"),
            listOf(Duration.ofMinutes(30), Duration.ofHours(14), Duration.ofHours(50)).map(::effectText),
        )

    @Test fun totalDuration_onlyFinished() =
        assertEquals(
            Duration.ofMinutes(690),
            totalDuration(
                listOf(
                    event("s", "2026-12-02T21:00", "2026-12-03T06:30"),
                    event("s", "2026-12-03T13:00", "2026-12-03T15:00"),
                    event("s", "2026-12-03T20:00"),
                ),
            ),
        )

    @Test fun dayValues_countsPerDay() {
        val type = EventType("t", "Туалет", "🚽", false, 2, ReminderRule.Off)
        val values = dayValues(
            listOf(event("t", "2026-12-01T09:00"), event("t", "2026-12-01T20:00"), event("t", "2026-12-03T09:00"), event("x", "2026-12-02T09:00")),
            type, YearMonth.of(2026, 12), zone,
        )
        assertEquals(31, values.size)
        assertEquals(listOf(2.0, 0.0, 1.0), values.take(3))
    }

    @Test fun dayValues_hoursForTypesWithEnd() {
        val type = EventType("s", "Сон", "😴", false, 3, ReminderRule.Off, hasEnd = true)
        val values = dayValues(
            listOf(event("s", "2026-12-02T21:00", "2026-12-03T06:30"), event("s", "2026-12-03T13:00", "2026-12-03T15:00")),
            type, YearMonth.of(2026, 12), zone,
        )
        assertEquals(listOf(0.0, 9.5, 2.0), values.take(3))
    }

    @Test fun unitsOf_splitsByComma() =
        assertEquals(listOf("мл", "г"), unitsOf(EventType("l", "Проносне", "💧", false, 6, ReminderRule.Off, unit = "мл, г")))

    @Test fun eventUnit_ownOrTypeFirst() {
        val type = EventType("l", "Проносне", "💧", false, 6, ReminderRule.Off, unit = "мл, г")
        val old = event("l", "2026-12-01T09:00")
        assertEquals(listOf("г", "мл"), listOf(eventUnit(old.copy(unit = "г"), type), eventUnit(old, type)))
    }
}
