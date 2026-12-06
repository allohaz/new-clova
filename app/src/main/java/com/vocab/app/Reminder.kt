package com.vocab.app

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.util.Calendar

object Reminder {
    const val CHANNEL = "reminder"

    private fun pending(ctx: Context): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
        return PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = pending(ctx)
        am.cancel(pi)
        if (!Store.remind) return
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, Store.rHour)
        c.set(Calendar.MINUTE, Store.rMin)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis()) c.add(Calendar.DAY_OF_YEAR, 1)
        am.setInexactRepeating(AlarmManager.RTC, c.timeInMillis, AlarmManager.INTERVAL_DAY, pi)
    }

    fun show(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        if (Build.VERSION.SDK_INT >= 26) {
            // тихий канал: без звука и вибрации
            val ch = NotificationChannel(CHANNEL, "Напоминания", NotificationManager.IMPORTANCE_LOW)
            ch.setSound(null, null)
            ch.enableVibration(false)
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(ch)
        }
        val now = System.currentTimeMillis()
        val due = Data.words.count { Store.isDue(it.w, now) }
        val wod = Data.wordOfDay()
        val hi = if (Store.name.isBlank()) "" else "${Store.name}, "
        val wordLine = if (wod != null) " Слово дня: ${wod.s} — ${wod.m}." else ""
        val streak = Store.streak()
        val text = (if (due > 0) "${hi}к повторению: $due ${plural(due)}." else "${hi}пора пройти урок.") +
            (if (streak > 0 && Store.today() == 0) " Серия $streak ${daysWord(streak)} ждёт." else "") + wordLine
        val open = PendingIntent.getActivity(
            ctx, 2, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Время для слов")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(open)
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(7, n)
        } catch (e: SecurityException) {
        }
    }

    fun plural(n: Int): String {
        val a = n % 100
        val b = n % 10
        return when {
            a in 11..14 -> "слов"
            b == 1 -> "слово"
            b in 2..4 -> "слова"
            else -> "слов"
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Store.init(context)
        Data.load(context)
        Reminder.show(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Store.init(context)
            Reminder.schedule(context)
        }
    }
}
