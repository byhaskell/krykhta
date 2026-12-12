package ua.krykhta.reminders

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import ua.krykhta.KrykhtaApp
import ua.krykhta.data.JournalRepository
import ua.krykhta.domain.EventType
import ua.krykhta.domain.familyEventsToShow
import ua.krykhta.domain.toSnapshot
import java.time.Instant
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "sync"

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as KrykhtaApp
        val state = app.store.read() ?: return Result.success()
        val journal = JournalRepository(app.db, state.familyId)
        val types = journal.fetchTypeStates()
        app.reminders.sync(types.map { it.toSnapshot() })
        app.reminders.syncDated(journal.fetchDateReminders().map { it.toSnapshot() })
        notifyFamilyEvents(app, state, journal, types.map { it.type })
        return Result.success()
    }

    // Перший запуск лише ставить позначку, щоб не показати всю історію.
    private suspend fun notifyFamilyEvents(app: KrykhtaApp, state: LocalState, journal: JournalRepository, types: List<EventType>) {
        val since = state.familySeenAtMs?.let(Instant::ofEpochMilli)
        val seenAt = if (since == null) {
            Instant.now()
        } else {
            val added = journal.fetchAddedSince(since)
            familyEventsToShow(added, types, state.uid).forEach { (type, event) -> app.notifier.showFamilyEvent(type, event) }
            added.maxOfOrNull { it.createdAt } ?: return
        }
        app.store.update { it?.copy(familySeenAtMs = seenAt.toEpochMilli()) }
    }

    companion object {
        fun enqueue(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }
}
