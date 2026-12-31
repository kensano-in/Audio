package com.example.core.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.core.permissions.VerlynPermissions

object VerlynNotifications {
    const val CHANNEL_MONITOR = "verlyn_monitor"
    const val CHANNEL_BATTERY = "verlyn_battery"
    const val NOTIFICATION_ID_MONITOR = 7701
    const val NOTIFICATION_ID_BATTERY = 7702

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR,
            context.getString(R.string.notification_channel_monitor_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notification_channel_monitor_desc)
            setShowBadge(false)
        }
        val batteryChannel = NotificationChannel(
            CHANNEL_BATTERY,
            context.getString(R.string.notification_channel_battery_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_battery_desc)
        }
        manager.createNotificationChannel(monitorChannel)
        manager.createNotificationChannel(batteryChannel)
    }

    fun buildMonitorNotification(context: Context, statusText: String): Notification {
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(context.getString(R.string.notification_monitor_title))
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    fun notifyLowBattery(context: Context, deviceName: String, percent: Int) {
        if (!VerlynPermissions.hasPostNotifications(context)) return
        ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val notification = NotificationCompat.Builder(context, CHANNEL_BATTERY)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("$deviceName Battery Low")
            .setContentText("Headset reported $percent% remaining.")
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(NOTIFICATION_ID_BATTERY, notification)
    }
}
