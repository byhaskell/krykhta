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
import ua.krykhta.domain.toSnapshot
import java.util.concurrent.TimeUnit

private const val WORK_NAME = "sync"

class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as KrykhtaApp
        val state = app.store.read() ?: return Result.success()
        val journal = JournalRepository(app.db, state.familyId)
        app.reminders.sync(journal.fetchTypeStates().map { it.toSnapshot() })
        app.reminders.syncDated(journal.fetchDateReminders().map { it.toSnapshot() })
        return Result.success()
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
