package ua.krykhta.data

import org.junit.Assert.assertEquals
import org.junit.Test
import ua.krykhta.domain.EventType
import ua.krykhta.domain.ReminderRule

class FirestoreMappingTest {
    @Test fun roundTrip() = listOf(ReminderRule.Off, ReminderRule.Interval(3), ReminderRule.Interval(8, "2026-12-10"), ReminderRule.Days(2, "10:00"))
        .forEach { assertEquals(it, reminderRuleFrom(it.toFirestore())) }

    @Test fun firestoreLongIsAccepted() =
        assertEquals(ReminderRule.Interval(3), reminderRuleFrom(mapOf("mode" to "interval", "hours" to 3L)))

    @Test fun missingIsOff() = assertEquals(ReminderRule.Off, reminderRuleFrom(null))

    @Test fun unknownModeIsOff() = assertEquals(ReminderRule.Off, reminderRuleFrom(mapOf("mode" to "???")))

    @Test fun eventTypeShape_hasNotifyFamily() = assertEquals(
        true,
        EventType("", "Туалет", "🚽", hidden = false, order = 0, rule = ReminderRule.Off, notifyFamily = true)
            .toFirestore()["notifyFamily"],
    )

    @Test fun intervalShape() =
        assertEquals(mapOf("mode" to "interval", "hours" to 3), ReminderRule.Interval(3).toFirestore())
}
