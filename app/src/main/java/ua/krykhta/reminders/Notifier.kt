package ua.krykhta.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import ua.krykhta.MainActivity
import ua.krykhta.R
import ua.krykhta.domain.Event
import ua.krykhta.domain.EventType
import ua.krykhta.domain.TypeSnapshot
import ua.krykhta.domain.reminderText
import ua.krykhta.ui.calendar.formatTime
import java.time.Instant
import java.time.ZoneId

private const val CHANNEL = "reminders"
private const val UNDO_CHANNEL = "undo"
private const val UNDO_MS = 60_000L
private const val FAMILY_CHANNEL = "family"

fun datedKey(id: String) = "date:$id"
private fun undoKey(typeId: String) = "undo:$typeId"

class Notifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Нагадування")
                .build(),
        )
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(UNDO_CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Швидкі записи")
                .setSound(null, null)
                .setVibrationEnabled(false)
                .build(),
        )
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(FAMILY_CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName("Події сім'ї")
                .build(),
        )
    }

    private fun allowed() = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun show(type: TypeSnapshot, now: Instant) {
        if (!allowed()) return
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${type.icon} ${type.name}")
            .setContentText(reminderText(type.rule, type.lastEventAtMs?.let(Instant::ofEpochMilli), now, ZoneId.systemDefault()))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Відмітити", doneIntent(context, type.id))
            .build()
        manager.notify(type.id.hashCode(), notification)
    }

    fun showDated(id: String, title: String) {
        if (!allowed()) return
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("🔔 $title")
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        manager.notify(datedKey(id).hashCode(), notification)
    }

    fun showFamilyEvent(type: EventType, event: Event) {
        if (!allowed()) return
        val notification = NotificationCompat.Builder(context, FAMILY_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${type.icon} ${type.name}")
            .setContentText("${event.byRole.label} · ${formatTime(event.at, ZoneId.systemDefault())}")
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        manager.notify("family:${event.id}".hashCode(), notification)
    }

    fun showUndo(type: TypeSnapshot, eventId: String) {
        if (!allowed()) return
        val undo = PendingIntent.getBroadcast(
            context,
            undoKey(type.id).hashCode(),
            Intent(context, UndoReceiver::class.java).putExtra(EXTRA_TYPE_ID, type.id).putExtra(EXTRA_EVENT_ID, eventId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val notification = NotificationCompat.Builder(context, UNDO_CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("${type.icon} ${type.name} записано")
            .setTimeoutAfter(UNDO_MS)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "Скасувати", undo)
            .build()
        manager.notify(undoKey(type.id).hashCode(), notification)
    }

    fun cancelUndo(typeId: String) = manager.cancel(undoKey(typeId).hashCode())

    fun cancel(typeId: String) = manager.cancel(typeId.hashCode())

    fun cancelAll() = manager.cancelAll()
}

fun doneIntent(context: Context, typeId: String): PendingIntent = PendingIntent.getBroadcast(
    context,
    typeId.hashCode(),
    Intent(context, DoneReceiver::class.java).putExtra(EXTRA_TYPE_ID, typeId),
    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
)

fun openAppIntent(context: Context): PendingIntent =
    PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
