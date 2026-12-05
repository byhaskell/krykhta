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
}
