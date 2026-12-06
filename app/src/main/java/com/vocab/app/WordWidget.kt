package com.vocab.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class WordWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        Store.init(context)
        Data.load(context)
        val w = Data.wordOfDay()
        for (id in appWidgetIds) {
            val rv = RemoteViews(context.packageName, R.layout.widget_word)
            rv.setTextViewText(R.id.w_word, w?.s ?: "—")
            rv.setTextViewText(R.id.w_meaning, w?.m ?: "")
            val pi = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.w_root, pi)
            appWidgetManager.updateAppWidget(id, rv)
        }
    }
}
