package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class DoctorReportTest {
    private val zone = ZoneId.of("Europe/Kyiv")
    private fun kyiv(s: String): Instant = LocalDateTime.parse(s).atZone(zone).toInstant()
    private val toilet = EventType("t", "Туалет", "🚽", false, 2, ReminderRule.Days(3, "10:00"))
    private val laxative = EventType("l", "Проносне", "💧", false, 6, ReminderRule.Off)
    private val feeding = EventType("f", "Годування", "🍼", false, 0, ReminderRule.Off)
    private fun event(typeId: String, at: String, note: String? = null) = Event(at, typeId, kyiv(at), note, "u", Role.TATO)
    private val from = LocalDate.parse("2026-11-28")
    private val to = LocalDate.parse("2026-12-05")

    @Test fun report_groupsByTypeWithIntervalsAndNotes() =
        assertEquals(
            """
            Звіт Крихти: Мілана
            28.11.2026 – 05.12.2026

            🚽 Туалет: 3 рази
            Проміжок між разами: у середньому 2,5 дня, найдовший 3 дні
            29.11 10:00 — нормальний
            02.12 10:00
            04.12 10:00 — твердий

            💧 Проносне: 1 раз
            01.12 09:00 — 5 мл
            """.trimIndent(),
            doctorReport(
                "Мілана",
                listOf(laxative, toilet, feeding),
                listOf(
                    event("t", "2026-12-04T10:00", "твердий"),
                    event("l", "2026-12-01T09:00", "5 мл"),
                    event("t", "2026-11-29T10:00", "нормальний"),
                    event("t", "2026-12-02T10:00"),
                ),
                from, to, zone,
            ),
        )

    @Test fun report_emptyPeriod() =
        assertEquals(
            "Звіт Крихти: Мілана\n28.11.2026 – 05.12.2026\n\nЗа цей період записів немає.",
            doctorReport("Мілана", listOf(toilet), emptyList(), from, to, zone),
        )

    @Test fun timesWord_ukrainianPlurals() =
        assertEquals(listOf("раз", "рази", "разів", "разів", "раз"), listOf(1, 3, 5, 12, 21).map(::timesWord))
}
