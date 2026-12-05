package ua.krykhta

import android.app.Application
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import ua.krykhta.data.AuthRepository
import ua.krykhta.data.FamilyRepository
import ua.krykhta.reminders.AlarmScheduler
import ua.krykhta.reminders.Notifier
import ua.krykhta.reminders.ReminderStore
import ua.krykhta.reminders.Reminders
import ua.krykhta.widget.KrykhtaWidget

class KrykhtaApp : Application() {
    // Уся історія має лишатися на телефоні, тож кеш без обмеження розміру.
    val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder().setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED).build(),
                )
                .build()
        }
    }
    val auth by lazy { AuthRepository(FirebaseAuth.getInstance()) }
    val families by lazy { FamilyRepository(db) }
    val store by lazy { ReminderStore(this) }
    val scheduler by lazy { AlarmScheduler(this) }
    val notifier by lazy { Notifier(this) }
    val reminders by lazy { Reminders(store, scheduler, notifier) { KrykhtaWidget.update(this, it) } }

    override fun onCreate() {
        super.onCreate()
        notifier.ensureChannel()
    }
}
