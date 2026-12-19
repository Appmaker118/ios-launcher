package com.ioslauncher

import android.content.Intent
import android.os.Bundle
import android.util.Log

class MainLauncherActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check intent action
        val action = intent.action
        Log.d("IOSBlauncher", "MainLauncherActivity action: $action")

        // If launched from home screen app click
        if (intent.hasExtra("app_id")) {
            val appId = intent.getStringExtra("app_id")
            Log.d("IOSBlauncher", "Launching app: $appId")

            // Navigate to home screen with app context
            val homeIntent = Intent(this@MainLauncherActivity, HomeScreenActivity::class.java)
            homeIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(homeIntent)
            finish()
        } else {
            // Default: show lock screen first
            val lockIntent = Intent(this@MainLauncherActivity, LockScreenActivity::class.java)
            lockIntent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(lockIntent)
            finish()
        }
    }
}