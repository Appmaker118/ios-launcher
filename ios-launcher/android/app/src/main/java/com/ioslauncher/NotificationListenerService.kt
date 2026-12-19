package com.ioslauncher

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

class NotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val key = sbn.key
        val packageName = sbn.packageName
        val tickerText = sbn.tickerText

        // Log notification
        Log.d("IOSBlauncher", "Notification posted: $packageName - $key")

        // Here you could implement custom notification handling,
        // dynamic island display, etc.
        // For now, just forward to system
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        Log.d("IOSBlauncher", "Notification removed: ${sbn.key}")
    }
}