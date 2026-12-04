package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

class CalendarMathTest {
    private val kyiv = ZoneId.of("Europe/Kyiv")

    @Test fun monthCells_december2026_startsOnTuesday() {
        val cells = monthCells(YearMonth.of(2026, 12))
        assertEquals(35, cells.size)
        assertEquals(null, cells[0])
        assertEquals(LocalDate.of(2026, 12, 1), cells[1])
        assertEquals(LocalDate.of(2026, 12, 31), cells[31])
        assertEquals(listOf(null, null, null), cells.subList(32, 35))
    }

    @Test fun monthCells_february2027_exactFourWeeks() {
        val cells = monthCells(YearMonth.of(2027, 2))
        assertEquals(28, cells.size)
        assertEquals(LocalDate.of(2027, 2, 1), cells[0])
    }

    private val types = listOf("🍼", "💊", "🚽", "😴", "🛁").mapIndexed { i, icon ->
        EventType("t$i", "n$i", icon, hidden = false, order = i, rule = ReminderRule.Off)
    }
    private fun event(typeIndex: Int, minute: Long) =
        Event("e$typeIndex-$minute", "t$typeIndex", Instant.EPOCH.plusSeconds(minute * 60), null, "u", Role.MAMA)

    @Test fun dayIcons_eachTypeOnceInTypeOrder() =
        assertEquals(
            DayIcons(listOf("🍼", "💊"), 0),
            dayIcons(listOf(event(1, 1), event(0, 2), event(0, 3)), types),
        )

    @Test fun dayIcons_overflowCountsExtraTypes() =
        assertEquals(
            DayIcons(listOf("🍼", "💊", "🚽"), 2),
            dayIcons((4 downTo 0).map { event(it, it.toLong()) }, types, max = 3),
        )

    @Test fun defaultEventTime_todayIsNowTruncatedToMinutes() =
        assertEquals(
            LocalTime.of(9, 41),
            defaultEventTime(LocalDate.of(2026, 12, 4), LocalDateTime.parse("2026-12-04T09:41:37").atZone(kyiv)),
        )

    @Test fun defaultEventTime_otherDayIsNoon() =
        assertEquals(
            LocalTime.NOON,
            defaultEventTime(LocalDate.of(2026, 12, 3), LocalDateTime.parse("2026-12-04T09:41:37").atZone(kyiv)),
        )
}
