package com.vocab.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class StreakWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) render(context, appWidgetManager, id)
    }

    companion object {
        fun render(context: Context, mgr: AppWidgetManager, id: Int) {
            Store.init(context)
            val streak = Store.streak()
            val done = Store.today() > 0
            val rv = RemoteViews(context.packageName, R.layout.widget_streak)
            val who = Store.name.ifBlank { "друг" }
            var away = 0
            while (away < 30 && Store.dayCount(away) == 0) away++
            val state = when {
                done -> 2
                away >= 3 -> 1
                else -> 0
            }
            val cal = java.util.Calendar.getInstance()
            val hoursLeft = 24 - cal.get(java.util.Calendar.HOUR_OF_DAY) - 1
            val urgent = !done && streak > 0 && hoursLeft < 6
            val rnd = java.util.Random(System.currentTimeMillis() / 1_800_000L)
            val phrases = when (state) {
                2 -> listOf(
                    "$who, отличная работа!",
                    "Серия продолжается",
                    "На сегодня всё, лис гордится тобой",
                    "Завтра ждём снова"
                )
                1 -> listOf(
                    "Я скучаю, $who",
                    "Слова начали забываться…",
                    "Вернёшься сегодня?",
                    "Серия ждёт тебя"
                )
                else -> if (urgent) listOf(
                    "Осталось ~${hoursLeft + 1} ч, серия сгорит!",
                    "$who, спаси серию!",
                    "Пламя гаснет — один урок!"
                ) else if (hoursLeft >= 12) listOf(
                    "Доброе время для урока, $who",
                    "Целый день впереди"
                ) else listOf(
                    "$who, лис ждёт урок",
                    "Пять минут — и серия цела",
                    "Слова сами себя не выучат",
                    "Давай один быстрый урок?"
                )
            }
            AppIcon.sync(context, if (done) 4 else if (urgent) 2 else if (away >= 3) 3 else 1)
            val poseBase = intArrayOf(1, 5, 9)[state]
            val pose = if (urgent) 4 else poseBase + rnd.nextInt(4)
            val poseId = context.resources.getIdentifier("fox_pose_$pose", "drawable", context.packageName)
            if (poseId != 0) rv.setImageViewResource(R.id.s_fox, poseId)
            rv.setTextViewText(R.id.s_title, "🔥 $streak")
            rv.setTextViewText(R.id.s_sub, phrases[rnd.nextInt(phrases.size)])
            val pi = PendingIntent.getActivity(
                context, 1, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            rv.setOnClickPendingIntent(R.id.s_root, pi)
            mgr.updateAppWidget(id, rv)
            try {
                val am = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
                val nxt = System.currentTimeMillis() + 3_600_000L
                val pu = PendingIntent.getBroadcast(
                    context, 2, Intent(context, StreakWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, mgr.getAppWidgetIds(ComponentName(context, StreakWidget::class.java))),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                am.set(android.app.AlarmManager.RTC, nxt, pu)
            } catch (e: Exception) {
            }
        }

        fun refresh(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context)
                for (id in mgr.getAppWidgetIds(ComponentName(context, StreakWidget::class.java))) render(context, mgr, id)
            } catch (e: Exception) {
            }
        }
    }
}

object AppIcon {
    fun sync(ctx: Context, wanted: Int) {
        try {
            val n = if (Store.dynIcon) wanted else 1
            val pm = ctx.packageManager
            val cur = (1..4).firstOrNull {
                pm.getComponentEnabledSetting(ComponentName(ctx, "com.vocab.app.Icon$it")) ==
                    android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } ?: 1
            if (cur == n) return
            pm.setComponentEnabledSetting(
                ComponentName(ctx, "com.vocab.app.Icon$n"),
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED, android.content.pm.PackageManager.DONT_KILL_APP
            )
            for (i in 1..4) if (i != n) pm.setComponentEnabledSetting(
                ComponentName(ctx, "com.vocab.app.Icon$i"),
                android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED, android.content.pm.PackageManager.DONT_KILL_APP
            )
        } catch (e: Exception) {
        }
    }
}
