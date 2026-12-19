package com.ioslauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.DisplayMetrics
import android.util.Log
import android.view.*
import android.view.WindowInsets.*
import android.widget.*
import androidx.core.view.*
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.*
import java.text.SimpleDateFormat

class HomeScreenActivity : BaseActivity() {

    private lateinit var appGrid: RecyclerView
    private lateinit var searchBar: MaterialSearchView
    private lateinit var dockLayout: LinearLayout
    private var installedPackages: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home_screen)

        // Setup status bar
        setupStatusBar()

        // Setup search bar
        searchBar = findViewById(R.id.searchBar)
        searchBar.setOnQueryTextListener(object : MaterialSearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean {
                filterApps(query)
                return true
            }
            override fun onQueryTextChange(newText: String?) {
                filterApps(newText)
            }
        })

        // App grid
        appGrid = findViewById(R.id.appGrid)
        appGrid.layoutManager = LinearLayoutManager(this)

        // Dock
        dockLayout = findViewById(R.id.dock)

        // Load installed apps
        loadInstalledApps()

        // Apply Liquid Glass
        applyLiquidGlass(findViewById(android.R.id.content))
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }
        installedPackages = apps.map { it.packageName }
        setupAppGrid(installedPackages)
        setupDock(apps.take(4))
    }

    private fun setupAppGrid(packageNames: List<String>) {
        val adapter = AppGridAdapter(this, packageNames) { pkg ->
            launchApp(pkg)
        }
        appGrid.adapter = adapter
    }

    private fun setupDock(apps: List<ApplicationInfo>) {
        dockLayout.removeAllViews()
        val params = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        for (appInfo in apps) {
            val btn = Button(this)
            btn.text = packageManager.getApplicationLabel(appInfo)
            btn.setCompoundDrawablesWithIntrinsicBounds(appInfo.loadIcon(packageManager), 0, 0, 0)
            btn.setTextColor(Color.WHITE)
            btn.textSize = 14f
            btn.gravity = android.view.Gravity.CENTER
            btn.layoutParams = params
            btn.setOnClickListener { launchApp(appInfo.packageName) }
            dockLayout.addView(btn)
        }
    }

    private fun filterApps(query: String?) {
        if (TextUtils.isEmpty(query)) {
            setupAppGrid(installedPackages)
            return
        }
        val lower = query!!.lowercase(Locale.getDefault())
        val filtered = installedPackages.filter { pkg ->
            val label = packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(pkg, 0)
            ).toString().lowercase()
            label.contains(lower)
        }
        setupAppGrid(filtered)
    }

    private fun launchApp(packageName: String) {
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Log.w("IOSBlauncher", "No launch intent for $packageName")
        }
    }

    private fun setupStatusBar() {
        window.statusBarColor = Color.parseColor("#1A1A1F")
        findViewById<View>(R.id.statusBar).setBackgroundResource(R.drawable.status_bar_gradient)
    }
}