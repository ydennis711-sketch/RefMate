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

private const val NOTIFICATION_ID = 1

enum class Alert(val vibration: LongArray) {
    WARNING(longArrayOf(0, 250, 150, 250)),
    TIME_UP(longArrayOf(0, 800, 300, 800, 300, 800, 300, 800))
}

// Sets alarms for when the phone is locked or in a pocket
object MatchAlarm {

    // dueAt uses the same clock as the timer: SystemClock.elapsedRealtime()
    fun schedule(context: Context, alert: Alert, dueAt: Long, message: String) {
        setAlarm(
            context, AlarmManager.ELAPSED_REALTIME_WAKEUP, dueAt,
            pendingIntent(context, alert, message)
        )
    }

    // Cancels alarms that haven't rung, and silences one that has
    fun cancel(context: Context) {
        val alarms = context.getSystemService(AlarmManager::class.java)
        for (alert in Alert.values()) alarms.cancel(pendingIntent(context, alert, ""))
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
    }

    fun canNotify(context: Context): Boolean {
        return Build.VERSION.SDK_INT < 33 ||
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun pendingIntent(context: Context, alert: Alert, message: String): PendingIntent {
        val intent = Intent(context, MatchAlarmReceiver::class.java)
        intent.putExtra("message", message)
        intent.putExtra("alert", alert.name)
        return PendingIntent.getBroadcast(
            context, alert.ordinal, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

// Rings at the exact time if the phone allows it, or as close as it can
fun setAlarm(context: Context, type: Int, time: Long, pending: PendingIntent) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
        alarms.setExactAndAllowWhileIdle(type, time, pending)
    } else {
        alarms.setAndAllowWhileIdle(type, time, pending)
    }
}

// Tapping a notification brings the app back
fun openAppIntent(context: Context): PendingIntent {
    val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
    return PendingIntent.getActivity(
        context, 0, open ?: Intent(),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
}

// Android runs this when the alarm goes off, even if the screen is off
class MatchAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!MatchAlarm.canNotify(context)) return
        val alert = Alert.valueOf(intent.getStringExtra("alert") ?: Alert.TIME_UP.name)
        val manager = context.getSystemService(NotificationManager::class.java)
        val channelId = createChannel(manager, alert, AppSettings.soundOn(context))

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_match)
            .setContentTitle(intent.getStringExtra("message"))
            .setContentText("Tap to open the match")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setTimeoutAfter(10_000)   // stop ringing after 10 seconds
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    // Android won't let an app change a channel's sound later, so there is one for each case
    private fun createChannel(manager: NotificationManager, alert: Alert, soundOn: Boolean): String {
        val rings = alert == Alert.TIME_UP && soundOn
        val (id, name) = when {
            alert == Alert.WARNING -> "match_warning" to "2 minute warning"
            rings -> "match_alerts" to "Time is up"
            else -> "match_alerts_silent" to "Time is up, vibrate only"
        }
        val channel = NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH)
        if (rings) {
            val asAlarm = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()
            channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), asAlarm)
        } else {
            channel.setSound(null, null)
        }
        channel.enableVibration(true)
        channel.vibrationPattern = alert.vibration
        manager.createNotificationChannel(channel)
        return id
    }
}
