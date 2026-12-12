package ua.krykhta.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.TypeSnapshot
import ua.krykhta.domain.alarmAt
import ua.krykhta.domain.atRuleTime
import ua.krykhta.domain.inCourse
import ua.krykhta.domain.nextDue
import ua.krykhta.domain.outsideQuietHours
import java.time.Instant
import java.time.ZoneId

class AlarmScheduler(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)

    fun canSchedule(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    fun schedule(type: TypeSnapshot, now: Instant, zone: ZoneId, quietNights: Boolean) {
        val at = if (type.hidden || type.rule == ReminderRule.Off) {
            null
        } else {
            val last = type.lastEventAtMs?.let(Instant::ofEpochMilli)
            alarmAt(nextDue(type.rule, last, now, zone), type.repeatAtMs?.let(Instant::ofEpochMilli), now)
                ?.let { if (quietNights && type.rule is ReminderRule.Interval) outsideQuietHours(it, zone) else it }
                ?.let { if (type.rule is ReminderRule.Days) atRuleTime(it, type.rule.time, now, zone) else it }
                ?.takeIf { inCourse(type.rule, it, zone) }
        }
        if (at == null || !canSchedule()) {
            cancel(type.id)
            return
        }
        val fire = Intent(context, AlarmReceiver::class.java)
            .putExtra(EXTRA_TYPE_ID, type.id)
            .putExtra(EXTRA_BASED_ON, type.lastEventAtMs ?: -1L)
        alarms.setAlarmClock(
            AlarmManager.AlarmClockInfo(at.toEpochMilli(), openAppIntent(context)),
            alarmIntent(type.id, fire),
        )
    }

    fun cancel(typeId: String) = alarms.cancel(alarmIntent(typeId, Intent(context, AlarmReceiver::class.java)))

    fun scheduleDated(reminder: DatedSnapshot, now: Instant) {
        if (reminder.atMs <= now.toEpochMilli() || !canSchedule()) {
            cancelDated(reminder.id)
            return
        }
        val fire = Intent(context, DatedAlarmReceiver::class.java)
            .putExtra(EXTRA_REMINDER_ID, reminder.id)
            .putExtra(EXTRA_TITLE, reminder.title)
        alarms.setAlarmClock(AlarmManager.AlarmClockInfo(reminder.atMs, openAppIntent(context)), alarmIntent(datedKey(reminder.id), fire))
    }

    fun cancelDated(id: String) =
        alarms.cancel(alarmIntent(datedKey(id), Intent(context, DatedAlarmReceiver::class.java)))

    private fun alarmIntent(key: String, intent: Intent) = PendingIntent.getBroadcast(
        context,
        key.hashCode(),
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
