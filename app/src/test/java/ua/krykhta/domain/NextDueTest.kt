package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class NextDueTest {
    private val kyivZone = ZoneId.of("Europe/Kyiv")
    private fun kyiv(s: String): Instant = LocalDateTime.parse(s).atZone(kyivZone).toInstant()
    private fun due(rule: ReminderRule, last: Instant?, now: Instant) = nextDue(rule, last, now, kyivZone)

    @Test fun off_returnsNull() =
        assertEquals(null, due(ReminderRule.Off, kyiv("2026-12-04T08:00"), kyiv("2026-12-04T09:00")))

    @Test fun interval_addsHours() =
        assertEquals(
            kyiv("2026-12-04T11:10"),
            due(ReminderRule.Interval(3), kyiv("2026-12-04T08:10"), kyiv("2026-12-04T09:00")),
        )

    @Test fun interval_noEvents_returnsNull() =
        assertEquals(null, due(ReminderRule.Interval(2), null, kyiv("2026-12-04T09:00")))

    @Test fun interval_overdue_stillFromLast() =
        assertEquals(
            kyiv("2026-12-04T10:00"),
            due(ReminderRule.Interval(2), kyiv("2026-12-04T08:00"), kyiv("2026-12-04T13:00")),
        )

    @Test fun interval_acrossDst_isAbsolute() {
        val last = Instant.parse("2027-03-28T00:30:00Z")
        assertEquals(Instant.parse("2027-03-28T02:30:00Z"), due(ReminderRule.Interval(2), last, last))
    }

    @Test fun days_nextDayAtTime() =
        assertEquals(
            kyiv("2026-12-05T10:00"),
            due(ReminderRule.Days(1, "10:00"), kyiv("2026-12-04T09:30"), kyiv("2026-12-04T09:31")),
        )

    @Test fun days_usesLocalDateOfLast() =
        assertEquals(
            kyiv("2026-12-07T10:00"),
            due(ReminderRule.Days(3, "10:00"), kyiv("2026-12-04T23:50"), kyiv("2026-12-05T00:00")),
        )

    @Test fun days_localDateDiffersFromUtc() =
        assertEquals(
            kyiv("2026-12-06T10:00"),
            due(ReminderRule.Days(1, "10:00"), kyiv("2026-12-05T00:30"), kyiv("2026-12-05T01:00")),
        )

    @Test fun days_noEvents_todayIfAhead() =
        assertEquals(kyiv("2026-12-04T10:00"), due(ReminderRule.Days(2, "10:00"), null, kyiv("2026-12-04T08:00")))

    @Test fun days_noEvents_exactlyNow_today() =
        assertEquals(kyiv("2026-12-04T10:00"), due(ReminderRule.Days(2, "10:00"), null, kyiv("2026-12-04T10:00")))

    @Test fun days_noEvents_tomorrowIfPassed() =
        assertEquals(kyiv("2026-12-05T10:00"), due(ReminderRule.Days(2, "10:00"), null, kyiv("2026-12-04T10:30")))

    @Test fun days_acrossDst_keepsWallClock() =
        assertEquals(
            Instant.parse("2027-03-28T07:00:00Z"),
            due(ReminderRule.Days(1, "10:00"), kyiv("2027-03-27T10:00"), kyiv("2027-03-27T11:00")),
        )

    @Test fun course_doseInsideCourse() =
        assertEquals(
            kyiv("2026-12-05T16:00"),
            due(ReminderRule.Interval(8, "2026-12-05"), kyiv("2026-12-05T08:00"), kyiv("2026-12-05T09:00")),
        )

    @Test fun course_doseAfterLastDayIsNotDue() =
        assertEquals(null, due(ReminderRule.Interval(8, "2026-12-05"), kyiv("2026-12-05T20:00"), kyiv("2026-12-05T21:00")))

    @Test fun inCourse_untilEndOfLastDay() =
        assertEquals(
            listOf(true, false, true),
            listOf(
                inCourse(ReminderRule.Interval(8, "2026-12-05"), kyiv("2026-12-05T23:59"), kyivZone),
                inCourse(ReminderRule.Interval(8, "2026-12-05"), kyiv("2026-12-06T00:00"), kyivZone),
                inCourse(ReminderRule.Interval(8), kyiv("2030-01-01T00:00"), kyivZone),
            ),
        )
}
