package com.example.service.foreground

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.R
import com.example.core.notifications.VerlynNotifications
import com.example.core.permissions.VerlynPermissions

/**
 * Minimal opt-in foreground service for connected headphone state monitoring.
 * Uses Android 14+ connectedDevice foregroundServiceType and avoids wake locks or polling.
 */
class HeadphoneMonitorService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }
        val statusText = intent?.getStringExtra(EXTRA_STATUS_TEXT)
            ?: getString(R.string.notification_monitor_disconnected)
        val notification = VerlynNotifications.buildMonitorNotification(this, statusText)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                VerlynNotifications.NOTIFICATION_ID_MONITOR,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
                } else {
                    0
                },
            )
        } else {
            startForeground(VerlynNotifications.NOTIFICATION_ID_MONITOR, notification)
        }
        return START_STICKY
    }

    companion object {
        const val ACTION_STOP = "com.example.verlyn.action.STOP_MONITOR"
        const val EXTRA_STATUS_TEXT = "extra_status_text"

        fun startIfPermitted(context: Context, statusText: String) {
            if (!VerlynPermissions.hasBluetoothConnect(context)) return
            val intent = Intent(context, HeadphoneMonitorService::class.java).apply {
                putExtra(EXTRA_STATUS_TEXT, statusText)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, HeadphoneMonitorService::class.java))
        }
    }
}
