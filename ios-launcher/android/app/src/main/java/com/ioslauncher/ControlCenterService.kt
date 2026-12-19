package com.ioslauncher

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

class ControlCenterService : Service() {

    override fun onCreate() {
        super.onCreate()
        Log.d("IOSBlauncher", "ControlCenterService started")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Control center is UI-based, service just ensures it's available
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d("IOSBlauncher", "ControlCenterService destroyed")
    }
}