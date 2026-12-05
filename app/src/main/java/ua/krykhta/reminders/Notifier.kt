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
import ua.krykhta.domain.TypeSnapshot
import ua.krykhta.domain.reminderText
import java.time.Instant
import java.time.ZoneId

private const val CHANNEL = "reminders"

class Notifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName("Нагадування")
                .build(),
        )
    }

    fun show(type: TypeSnapshot, now: Instant) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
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
