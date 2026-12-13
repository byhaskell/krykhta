package ua.krykhta.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import ua.krykhta.KrykhtaApp
import ua.krykhta.R
import ua.krykhta.domain.widgetLines
import ua.krykhta.reminders.LocalState
import ua.krykhta.reminders.doneIntent
import ua.krykhta.reminders.openAppIntent
import java.time.Instant
import java.time.ZoneId

private val BUTTONS = listOf(R.id.widget_quick_1, R.id.widget_quick_2, R.id.widget_quick_3, R.id.widget_quick_4)

class KrykhtaWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val app = context.applicationContext as KrykhtaApp
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                update(app, app.store.read())
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        fun update(context: Context, state: LocalState?) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, KrykhtaWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, render(context, state))
        }

        private fun render(context: Context, state: LocalState?): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget)
            views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
            val lines = state?.let { widgetLines(it.types, Instant.now(), ZoneId.systemDefault()) }.orEmpty()
            val text = if (state == null) "Увійдіть у Крихту" else lines.joinToString("\n") { it.text }
            views.setViewVisibility(R.id.widget_card, if (text.isEmpty()) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widget_title, if (state == null) View.GONE else View.VISIBLE)
            views.setTextViewText(R.id.widget_since, text)
            val overdue = lines.any { it.overdue }
            views.setTextColor(R.id.widget_since, context.getColor(if (overdue) R.color.widget_alert else R.color.widget_text))
            views.setInt(R.id.widget_card, "setBackgroundResource", if (overdue) R.drawable.widget_card_alert else R.drawable.widget_card)
            val quick = state?.types.orEmpty().filter { it.quick && !it.hidden }
            views.setViewVisibility(R.id.widget_quick_row, if (quick.isEmpty()) View.GONE else View.VISIBLE)
            BUTTONS.forEachIndexed { i, id ->
                val type = quick.getOrNull(i)
                views.setViewVisibility(id, if (type == null) View.GONE else View.VISIBLE)
                if (type != null) {
                    views.setTextViewText(id, "${type.icon} ${type.name}")
                    views.setOnClickPendingIntent(id, doneIntent(context, type.id))
                }
            }
            return views
        }
    }
}
