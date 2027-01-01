package com.example

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.widget.RemoteViews
import com.example.R

class DailyKuralWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_daily_kural)
            views.setTextViewText(R.id.widget_title, "காதல் ஓலைச்சுவடி")
            views.setTextViewText(
                R.id.widget_kural_text,
                "இன்றைய காதல் குறளைக் காண ஆப்பைத் திறக்கவும்..."
            )
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
