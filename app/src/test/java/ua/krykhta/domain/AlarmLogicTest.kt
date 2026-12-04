package ua.krykhta.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class AlarmLogicTest {
    private val t = Instant.parse("2026-12-04T10:00:00Z")
    private fun min(m: Long) = Duration.ofMinutes(m)

    @Test fun alarmAt_pendingRepeatWinsOverDue() =
        assertEquals(t + min(5), alarmAt(due = t + min(120), repeatAt = t + min(5), now = t))

    @Test fun alarmAt_missedRepeatFiresNow() =
        assertEquals(t, alarmAt(due = t + min(120), repeatAt = t - min(10), now = t))

    @Test fun alarmAt_futureDue() =
        assertEquals(t + min(120), alarmAt(due = t + min(120), repeatAt = null, now = t))

    @Test fun alarmAt_overdueFiresNow() =
        assertEquals(t, alarmAt(due = t - min(60), repeatAt = null, now = t))

    @Test fun alarmAt_nothingToSchedule() =
        assertEquals(null, alarmAt(due = null, repeatAt = null, now = t))

    @Test fun isAlreadyDone_cases() {
        assertFalse(isAlreadyDone(basedOn = null, serverLatest = null))
        assertTrue(isAlreadyDone(basedOn = null, serverLatest = t))
        assertFalse(isAlreadyDone(basedOn = t, serverLatest = t))
        assertTrue(isAlreadyDone(basedOn = t, serverLatest = t + min(1)))
        assertFalse(isAlreadyDone(basedOn = t, serverLatest = t - min(60)))
    }

    @Test fun isAlreadyDone_ignoresSubMillisecondServerPrecision() =
        assertFalse(isAlreadyDone(basedOn = t, serverLatest = t.plusNanos(456_000)))

    private val base = TypeSnapshot(
        id = "t1", name = "Годування", icon = "🍼", hidden = false,
        rule = ReminderRule.Interval(3), lastEventAtMs = 1000, repeatAtMs = 5000,
    )
    private val fresh = base.copy(repeatAtMs = null)

    @Test fun reconcile_unchanged_keepsRepeat() {
        val r = reconcile(listOf(base), listOf(fresh))
        assertEquals(5000L, r.snapshots.single().repeatAtMs)
        assertEquals(emptySet<String>(), r.resetIds)
    }

    @Test fun reconcile_newerEvent_resets() = assertReset(fresh.copy(lastEventAtMs = 2000))

    @Test fun reconcile_latestDeleted_resets() = assertReset(fresh.copy(lastEventAtMs = 500))

    @Test fun reconcile_ruleOff_resets() = assertReset(fresh.copy(rule = ReminderRule.Off))

    @Test fun reconcile_hidden_resets() = assertReset(fresh.copy(hidden = true))

    @Test fun reconcile_renameOnly_keepsRepeat() {
        val r = reconcile(listOf(base), listOf(fresh.copy(name = "Їжа")))
        assertEquals(5000L, r.snapshots.single().repeatAtMs)
        assertEquals("Їжа", r.snapshots.single().name)
        assertEquals(emptySet<String>(), r.resetIds)
    }

    @Test fun reconcile_newType_notReset() {
        val t2 = fresh.copy(id = "t2")
        val r = reconcile(listOf(base), listOf(fresh, t2))
        assertEquals(null, r.snapshots.single { it.id == "t2" }.repeatAtMs)
        assertFalse("t2" in r.resetIds)
    }

    private fun assertReset(changed: TypeSnapshot) {
        val r = reconcile(listOf(base), listOf(changed))
        assertEquals(null, r.snapshots.single().repeatAtMs)
        assertEquals(setOf("t1"), r.resetIds)
    }
}
