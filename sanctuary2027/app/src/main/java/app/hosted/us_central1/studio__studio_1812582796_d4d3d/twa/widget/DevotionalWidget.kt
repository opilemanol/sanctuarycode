package app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.MainActivity
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.R
import app.hosted.us_central1.studio__studio_1812582796_d4d3d.twa.data.DevotionalRepository
import java.time.LocalDate

class DevotionalWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val devotional = DevotionalRepository(context).getForDate(LocalDate.now())
        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_devotional)
            views.setTextViewText(R.id.widgetRef, devotional.scripture_ref)
            views.setTextViewText(R.id.widgetVerse, devotional.memory_verse)
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pending = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widgetRoot, pending)
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
