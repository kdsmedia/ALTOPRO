package com.kdsmedia.cineprompt.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.kdsmedia.cineprompt.MainActivity
import com.kdsmedia.cineprompt.R

object VideoNotifications {
    const val CHANNEL_ID = "cineprompt_video"
    const val NOTIFICATION_ID = 4102

    fun notificationId(sceneNumber: Int): Int = NOTIFICATION_ID + sceneNumber

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Pembuatan video",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Progres pembuatan video scene oleh CinePrompt AI"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    fun build(
        context: Context,
        title: String,
        sceneNumber: Int,
        progress: Int
    ): Notification {
        ensureChannel(context)
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_video)
            .setContentTitle("Membuat video scene $sceneNumber")
            .setContentText(title)
            .setProgress(100, progress.coerceIn(0, 100), progress <= 0)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openApp)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }
}
