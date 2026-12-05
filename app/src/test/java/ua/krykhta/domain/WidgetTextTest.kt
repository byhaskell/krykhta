package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class WidgetTextTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private fun kyiv(s: String): Instant = LocalDateTime.parse(s).atZone(zone).toInstant()
    private val now = kyiv("2026-12-05T09:00")
    private fun snapshot(id: String, rule: ReminderRule, last: String?, hidden: Boolean = false) =
        TypeSnapshot(id, id, "🚽", hidden, rule, last?.let { kyiv(it).toEpochMilli() })

    @Test fun widgetLines_onlyVisibleDaysTypes() =
        assertEquals(
            listOf(WidgetLine("🚽 Туалет: 3 дні тому", overdue = true), WidgetLine("🚽 Купання: вчора", overdue = false)),
            widgetLines(
                listOf(
                    snapshot("Туалет", ReminderRule.Days(3, "10:00"), "2026-12-02T20:00"),
                    snapshot("Годування", ReminderRule.Interval(3), "2026-12-05T08:00"),
                    snapshot("Купання", ReminderRule.Days(2, "19:00"), "2026-12-04T19:00"),
                    snapshot("Сховане", ReminderRule.Days(2, "19:00"), null, hidden = true),
                ),
                now, zone,
            ),
        )

    @Test fun widgetLines_neverHappenedIsNotOverdue() =
        assertEquals(
            listOf(WidgetLine("🚽 Туалет: ще не було", overdue = false)),
            widgetLines(listOf(snapshot("Туалет", ReminderRule.Days(3, "10:00"), null)), now, zone),
        )
}
