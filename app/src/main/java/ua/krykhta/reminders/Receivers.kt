package ua.krykhta.reminders

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import ua.krykhta.KrykhtaApp
import ua.krykhta.data.JournalRepository
import java.time.Instant

const val EXTRA_TYPE_ID = "typeId"
const val EXTRA_BASED_ON = "basedOnMs"
const val EXTRA_EVENT_ID = "eventId"
const val EXTRA_REMINDER_ID = "reminderId"
const val EXTRA_TITLE = "title"

// Ліміт broadcast-ресивера — 10 с, тож мережевий запит обмежуємо 8 с.
private const val SERVER_TIMEOUT_MS = 8_000L
private const val LOCAL_WRITE_WAIT_MS = 5_000L

private fun BroadcastReceiver.goAsyncIO(block: suspend () -> Unit) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

private val Context.app get() = applicationContext as KrykhtaApp

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val typeId = intent.getStringExtra(EXTRA_TYPE_ID) ?: return
        val basedOnMs = intent.getLongExtra(EXTRA_BASED_ON, -1L).takeIf { it >= 0 }
        val app = context.app
        goAsyncIO {
            val state = app.store.read() ?: return@goAsyncIO
            val latest = runCatching {
                withTimeout(SERVER_TIMEOUT_MS) { JournalRepository(app.db, state.familyId).latestEventAt(typeId) }
            }
            app.reminders.onAlarm(typeId, basedOnMs, latest)
        }
    }
}

class DoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val typeId = intent.getStringExtra(EXTRA_TYPE_ID) ?: return
        val app = context.app
        goAsyncIO {
            val state = app.store.read() ?: return@goAsyncIO
            val now = Instant.now()
            val write = JournalRepository(app.db, state.familyId).addEvent(typeId, now, null, state.uid, state.role)
            app.reminders.markDone(typeId, now)
            state.types.firstOrNull { it.id == typeId }?.let { app.notifier.showUndo(it, write.id) }
            // Даємо Firestore записати подію локально, доки процес живий; офлайн Task не завершиться.
            withTimeoutOrNull(LOCAL_WRITE_WAIT_MS) { write.task.await() }
        }
    }
}

class UndoReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val typeId = intent.getStringExtra(EXTRA_TYPE_ID) ?: return
        val eventId = intent.getStringExtra(EXTRA_EVENT_ID) ?: return
        val app = context.app
        app.notifier.cancelUndo(typeId)
        goAsyncIO {
            val state = app.store.read() ?: return@goAsyncIO
            val journal = JournalRepository(app.db, state.familyId)
            journal.deleteEvent(eventId)
            // Без відповіді лишаємо старий стан: його виправить наступна синхронізація.
            runCatching { withTimeout(SERVER_TIMEOUT_MS) { journal.latestEventAt(typeId) } }
                .onSuccess { app.reminders.undo(typeId, it) }
        }
    }
}

class DatedAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        context.app.notifier.showDated(id, intent.getStringExtra(EXTRA_TITLE).orEmpty())
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val handled = intent.action in setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
        if (!handled) return
        val app = context.app
        goAsyncIO { app.reminders.rescheduleAll() }
    }
}
