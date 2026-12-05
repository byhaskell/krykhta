package ua.krykhta.quickadd

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.IconCompat
import ua.krykhta.domain.EventType
import ua.krykhta.domain.quickTypes
import ua.krykhta.reminders.DoneReceiver
import ua.krykhta.reminders.EXTRA_TYPE_ID
import ua.krykhta.ui.theme.Nursery

private const val EXTRA_LABEL = "label"
private const val ICON_PX = 216

class QuickAddActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val typeId = intent.getStringExtra(EXTRA_TYPE_ID)
        if (typeId != null) {
            sendBroadcast(Intent(this, DoneReceiver::class.java).putExtra(EXTRA_TYPE_ID, typeId))
            Toast.makeText(applicationContext, "${intent.getStringExtra(EXTRA_LABEL)} записано", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}

fun updateQuickShortcuts(context: Context, types: List<EventType>) {
    val shortcuts = quickTypes(types).map { type ->
        val intent = Intent(context, QuickAddActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .putExtra(EXTRA_TYPE_ID, type.id)
            .putExtra(EXTRA_LABEL, "${type.icon} ${type.name}")
        ShortcutInfoCompat.Builder(context, type.id)
            .setShortLabel(type.name)
            .setLongLabel("${type.name} зараз")
            .setIcon(stickerIcon(type.icon, Nursery.sticker(type.order).toArgb()))
            .setIntent(intent)
            .build()
    }
    ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
}

fun removeQuickShortcuts(context: Context) = ShortcutManagerCompat.removeAllDynamicShortcuts(context)

private fun stickerIcon(emoji: String, color: Int): IconCompat {
    val bitmap = createBitmap(ICON_PX, ICON_PX)
    val canvas = Canvas(bitmap)
    canvas.drawColor(color)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = ICON_PX * 0.36f
        textAlign = Paint.Align.CENTER
    }
    canvas.drawText(emoji, ICON_PX / 2f, ICON_PX / 2f - (paint.descent() + paint.ascent()) / 2, paint)
    return IconCompat.createWithAdaptiveBitmap(bitmap)
}
