package ua.krykhta.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import ua.krykhta.domain.ReminderRule
import ua.krykhta.domain.TypeSnapshot
import ua.krykhta.domain.alarmAt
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

    private fun alarmIntent(typeId: String, intent: Intent) = PendingIntent.getBroadcast(
        context,
        typeId.hashCode(),
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
