package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class QuietHoursTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private fun kyiv(s: String): Instant = LocalDateTime.parse(s).atZone(zone).toInstant()

    @Test fun beforeQuietHours_unchanged() =
        assertEquals(kyiv("2026-12-04T21:59"), outsideQuietHours(kyiv("2026-12-04T21:59"), zone))

    @Test fun lateEvening_movesToNextMorning() =
        assertEquals(kyiv("2026-12-05T07:00"), outsideQuietHours(kyiv("2026-12-04T22:00"), zone))

    @Test fun night_movesToSameMorning() =
        assertEquals(kyiv("2026-12-05T07:00"), outsideQuietHours(kyiv("2026-12-05T03:30"), zone))

    @Test fun morning_unchanged() =
        assertEquals(kyiv("2026-12-05T07:00"), outsideQuietHours(kyiv("2026-12-05T07:00"), zone))

    @Test fun ruleTime_dueAtRuleTimeUnchanged() =
        assertEquals(kyiv("2026-12-05T10:00"), atRuleTime(kyiv("2026-12-05T10:00"), "10:00", kyiv("2026-12-04T12:00"), zone))

    @Test fun ruleTime_overdueBeforeRuleTime_firesTodayAtRuleTime() =
        assertEquals(kyiv("2026-12-05T10:00"), atRuleTime(kyiv("2026-12-05T08:00"), "10:00", kyiv("2026-12-05T08:00"), zone))

    @Test fun ruleTime_rescheduledMinuteAfterFiring_waitsUntilTomorrow() =
        assertEquals(kyiv("2026-12-06T10:00"), atRuleTime(kyiv("2026-12-05T10:01"), "10:00", kyiv("2026-12-05T10:01"), zone))

    @Test fun ruleTime_dailyRepeatSecondsLate_staysAtRuleTime() =
        assertEquals(
            kyiv("2026-12-06T10:00"),
            atRuleTime(kyiv("2026-12-06T10:00:05"), "10:00", kyiv("2026-12-05T10:00:05"), zone),
        )

    @Test fun ruleTime_driftedRepeat_movesToRuleTime() =
        assertEquals(kyiv("2026-12-06T20:00"), atRuleTime(kyiv("2026-12-06T10:02"), "20:00", kyiv("2026-12-05T15:00"), zone))
}
