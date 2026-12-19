package com.ioslauncher

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import android.view.WindowManager

class EnhancedNotificationListenerService : NotificationListenerService() {

    private val dynamicIslandManager: DynamicIslandManager
    private val controlCenter: ControlCenterView
    private val notificationPanel: NotificationPanelView

    private var mediaSession: MediaSession? = null
    private var lastNotificationCategory: String? = null
    private var batteryLevel = -1
    private var isCharging = false

    init {
        // Initialize dynamic island manager - will be set by activity
        dynamicIslandManager = DynamicIslandManager(
            islandView = View(context),
            containerView = View(context),
            contentView = View(context),
            context = applicationContext
        )

        // Initialize control center and notification panel
        controlCenter = ControlCenterView(context)
        notificationPanel = NotificationPanelView(context)

        // Setup media session for control center
        mediaSession = MediaSession applicationContext, "IOSBlauncherEnhanced"
        mediaSession.isActive = true
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val key = sbn.key
        val packageName = sbn.packageName
        val notification = sbn.notification

        // Extract notification data
        val tickerText = if (notification.tickerText != null)
            notification.tickerText.toString() else "Notification"
        val title = notification.extras.getString("android.title") ?: "Unknown"
        val text = notification.extras.getString("android.text") ?: ""
        val timestamp = sbn.getTimestamp()

        // Update dynamic island based on notification type
        updateDynamicIsland(sbn)

        // Update battery state from Heads-up notifications
        updateBatteryState()

        Log.d("IOSBlauncher", "Notification posted: $packageName - $title")
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Handle notification removal - maybe hide dynamic island if no more active
        Log.d("IOSBlauncher", "Notification removed: ${sbn.key}")
    }

    private fun updateDynamicIsland(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        val notification = sbn.notification
        val extras = notification.extras

        when {
            // Media playback detection
            isMediaPlayback(extra = extras) -> {
                val isPlaying = isPlaying(extra = extras)
                val mediaController = getMediaController()
                dynamicIslandManager.showMediaPlayback(mediaController!!, isPlaying)
            }

            // Call detection
            isCallNotification(extra = extras) -> {
                val duration = calculateCallDuration(sbn)
                dynamicIslandManager.showCallDuration(duration)
            }

            // Navigation detection
            isNavigationNotification(extra = extras) -> {
                val distance = getNavigationDistance(extra = extras)
                val eta = getNavigationETA(extra = extras)
                dynamicIslandManager.showNavigationETA(distance, eta)
            }

            // Timer detection
            isTimerNotification(extra = extras) -> {
                val seconds = getTimerSeconds(extra = extras)
                dynamicIslandManager.showTimerRemaining(seconds)
            }

            // Recording detection
            isRecordingNotification(extra = extras) -> {
                val isRecording = isRecording(extra = extras)
                val duration = getRecordingDuration(extra = extras)
                dynamicIslandManager.showRecordingStatus(isRecording, duration)
            }

            // Alarm detection
            isAlarmNotification(extra = extras) -> {
                val timeRemaining = getAlarmTimeRemaining(extra = extras)
                dynamicIslandManager.showAlarm(timeRemaining)
            }

            // Default: hide or show brief summary
            else -> {
                // For regular notifications, show brief island then hide
                dynamicIslandManager.hide()
            }
        }
    }

    private fun isMediaPlayback(extra: android.os.Bundle): Boolean {
        return extra.containsKey("android.media.extra.PLAYBACK_STATE") ||
            extra.containsKey("android.media.metadata.TITLE")
    }

    private fun isPlaying(extra: android.os.Bundle): Boolean {
        if (!isMediaPlayback(extra)) return false
        val state = extra.getInt("android.media.extra.PLAYBACK_STATE", PlaybackState.STATE_STOPPED)
        return state == PlaybackState.STATE_PLAYING
    }

    private fun getMediaController(): MediaController? {
        return mediaSession?.controller
    }

    private fun isCallNotification(extra: android.os.Bundle): Boolean {
        return extra.getString("android.title")?.startsWith("Call") == true ||
            packageName == "com.android.phone" ||
            packageName == "com.google.android.dialer"
    }

    private fun calculateCallDuration(sbn: StatusBarNotification): Int {
        // Simplified - in real implementation would calc from notification timestamp
        return 120 // 2 minutes example
    }

    private fun isNavigationNotification(extra: android.os.Bundle): Boolean {
        return packageName == "com.google.android.maps" ||
            packageName == "com.apple.Maps" // Would be maps package on Android
    }

    private fun getNavigationDistance(extra: android.os.Bundle): Int {
        return 5000 // 5 km example
    }

    private fun getNavigationETA(extra: android.os.Bundle): Int {
        return 1800 // 30 minutes example
    }

    private fun isTimerNotification(extra: android.os.Bundle): Boolean {
        return extra.getString("android.title")?.startsWith("Timer") == true
    }

    private fun getTimerSeconds(extra: android.os.Bundle): Int {
        return extras.getInt("android.duration Millis", 300000) / 1000 // 5 min example
    }

    private fun isRecordingNotification(extra: android.os.Bundle): Boolean {
        return packageName == "com.android.providers.media" ||
            extra.getString("android.title")?.startsWith("Recording") == true
    }

    private fun isRecording(extra: android.os.Bundle): Boolean {
        return extra.getBoolean("android.record", false)
    }

    private fun getRecordingDuration(extra: android.os.Bundle): Int {
        return extra.getInt("android.duration Millis", 60000) / 1000
    }

    private fun isAlarmNotification(extra: android.os.Bundle): Boolean {
        return packageName == "com.android.alarm.clock" ||
            extra.getString("android.title")?.startsWith("Alarm") == true
    }

    private fun getAlarmTimeRemaining(extra: android.os.Bundle): Long {
        return extra.getLong("android.duration Millis", System.currentTimeMillis() + 3600000)
    }

    private fun updateBatteryState() {
        val powerManager = getSystemService(PowerManager::class.java) as PowerManager
        batteryLevel = powerManager.getBatteryLevel()
        isCharging = powerManager.isCharging()

        // Could update control center brightness indicator here
        controlCenter?.invalidate()
    }

    // Helper to get activity instance
    private fun getActivity(): HomeScreenActivity? {
        // In real implementation, would navigate from context
        return null
    }
}