package com.seg2105.refmate

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import java.time.LocalDateTime
import java.time.ZoneId

private const val REMINDER_CHANNEL_ID = "reminders"

// Reminds the ref before a match
object Reminders {

    // Safe to call as often as we like: each match keeps only its newest reminder
    fun scheduleAll(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        for (match in MatchDatabase(context).getMatches()) {
            val intent = Intent(context, ReminderReceiver::class.java).putExtra("matchId", match.id)
            val pending = PendingIntent.getBroadcast(
                context, match.id.toInt(), intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val remindAt = reminderTime(match, LocalDateTime.now())
            if (remindAt == null) {
                alarms.cancel(pending)
            } else {
                val time = remindAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                setAlarm(context, AlarmManager.RTC_WAKEUP, time, pending)
            }
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!MatchAlarm.canNotify(context)) return
        // The match may have been deleted or started since the reminder was set
        val match = MatchDatabase(context).getMatch(intent.getLongExtra("matchId", 0)) ?: return
        if (match.phase != Phase.BEFORE) return

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                REMINDER_CHANNEL_ID, "Match reminders", NotificationManager.IMPORTANCE_HIGH
            )
        )
        val place = if (match.field.isEmpty()) "" else ", ${match.field}"
        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_match)
            .setColor(context.getColor(R.color.pitch_green))
            .setContentTitle("Kickoff at ${match.kickoff}$place")
            .setContentText("${match.home} v ${match.away}, ${match.ageGroup}")
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build()
        manager.notify(1000 + match.id.toInt(), notification)
    }
}

// Android forgets alarms when the phone restarts, so set them again
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Reminders.scheduleAll(context)
    }
}
