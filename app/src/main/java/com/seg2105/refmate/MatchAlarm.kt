package com.seg2105.refmate

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat

private const val CHANNEL_ID = "match_alerts"
private const val NOTIFICATION_ID = 1

// Sets an alarm for when the phone is locked or in a pocket
object MatchAlarm {

    // dueAt uses the same clock as the timer: SystemClock.elapsedRealtime()
    fun schedule(context: Context, dueAt: Long, message: String) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        val pending = pendingIntent(context, message)
        val exactAllowed = Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()
        if (exactAllowed) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, dueAt, pending)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, dueAt, pending)
        }
    }

    // Cancels an alarm that hasn't rung, and silences one that has
    fun cancel(context: Context) {
        context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, ""))
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    fun canNotify(context: Context): Boolean {
        return Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun pendingIntent(context: Context, message: String): PendingIntent {
        val intent = Intent(context, MatchAlarmReceiver::class.java)
        intent.putExtra("message", message)
        return PendingIntent.getBroadcast(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

// Android runs this when the alarm goes off, even if the screen is off
class MatchAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!MatchAlarm.canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        createChannel(manager)

        // Tapping the notification brings the match back
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val openPending = PendingIntent.getActivity(
            context, 0, open ?: Intent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(intent.getStringExtra("message"))
            .setContentText("Tap to open the match")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .setTimeoutAfter(10_000)   // stop ringing after 10 seconds
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun createChannel(manager: NotificationManager) {
        val channel = NotificationChannel(
            CHANNEL_ID, "Match alerts", NotificationManager.IMPORTANCE_HIGH
        )
        val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        val asAlarm = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .build()
        channel.setSound(sound, asAlarm)
        channel.enableVibration(true)
        channel.vibrationPattern = longArrayOf(0, 800, 300, 800, 300, 800, 300, 800)
        manager.createNotificationChannel(channel)
    }
}
