package com.seg2105.refmate

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

private const val LIVE_CHANNEL_ID = "live_match"
private const val LIVE_NOTIFICATION_ID = 2

// Shows the clock and score on the lock screen while the app is not open.
// Android moves the clock by itself, so the app doesn't have to keep running.
object LiveNotification {

    // clockZero is the real time when the clock shows 00:00.
    // For half-time it is the time when the break ends, and the clock counts down.
    fun show(context: Context, title: String, score: String, clockZero: Long, countDown: Boolean) {
        if (!MatchAlarm.canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)

        val channel = NotificationChannel(
            LIVE_CHANNEL_ID, "Live match clock", NotificationManager.IMPORTANCE_DEFAULT
        )
        channel.setSound(null, null)
        manager.createNotificationChannel(channel)

        // Tapping it brings the match back
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
        val openPending = PendingIntent.getActivity(
            context, 1, open ?: Intent(),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, LIVE_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_match)
            .setColor(context.getColor(R.color.pitch_green))
            .setContentTitle(score)
            .setContentText(title)
            .setWhen(clockZero)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(countDown)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPending)
            .build()
        manager.notify(LIVE_NOTIFICATION_ID, notification)
    }

    fun hide(context: Context) {
        context.getSystemService(NotificationManager::class.java).cancel(LIVE_NOTIFICATION_ID)
    }
}
