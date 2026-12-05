package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class ReminderTextTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private fun kyiv(s: String): Instant = LocalDateTime.parse(s).atZone(zone).toInstant()

    @Test fun dayWord_ukrainianPlurals() =
        assertEquals(
            listOf("день", "дні", "дні", "днів", "днів", "днів", "день", "дні"),
            listOf(1, 2, 4, 5, 11, 14, 21, 22).map(::dayWord),
        )

    @Test fun days_countsCalendarDaysSinceLast() =
        assertEquals(
            "Не було вже 3 дні — зверніть увагу",
            reminderText(ReminderRule.Days(3, "10:00"), kyiv("2026-12-01T23:30"), kyiv("2026-12-04T10:00"), zone),
        )

    @Test fun interval_countsHoursSinceLast() =
        assertEquals(
            "Минуло 3 год від останнього разу",
            reminderText(ReminderRule.Interval(3), kyiv("2026-12-04T07:10"), kyiv("2026-12-04T10:15"), zone),
        )

    @Test fun noEvents() =
        assertEquals(
            "Ще жодного разу не відмічено",
            reminderText(ReminderRule.Days(1, "10:00"), null, kyiv("2026-12-04T10:00"), zone),
        )

    @Test fun repeatEvery_daysRuleRepeatsDaily() =
        assertEquals(Duration.ofDays(1), repeatEvery(ReminderRule.Days(3, "10:00")))

    @Test fun repeatEvery_intervalRuleRepeatsEvery15Minutes() =
        assertEquals(Duration.ofMinutes(15), repeatEvery(ReminderRule.Interval(2)))

    @Test fun daysOptions_upToAWeek() = assertEquals((1..7).toList(), DAYS_OPTIONS)

    @Test fun since_neverRecorded() = assertEquals("ще не було", sinceText(null, kyiv("2026-12-04T10:00"), zone))

    @Test fun since_sameCalendarDay() =
        assertEquals("сьогодні", sinceText(kyiv("2026-12-04T00:10"), kyiv("2026-12-04T23:50"), zone))

    @Test fun since_previousCalendarDay() =
        assertEquals("вчора", sinceText(kyiv("2026-12-03T23:50"), kyiv("2026-12-04T00:10"), zone))

    @Test fun since_severalDays() =
        assertEquals("3 дні тому", sinceText(kyiv("2026-12-01T09:00"), kyiv("2026-12-04T08:00"), zone))
}
