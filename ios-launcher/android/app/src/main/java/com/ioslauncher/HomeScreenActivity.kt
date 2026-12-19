package com.ioslauncher

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.service.notification.StatusBarNotification
import android.text.TextUtils
import android.util.AttributeSet
import android.util.DisplayMetrics
import android.util.Log
import android.view.*
import android.view.WindowInsets.*
import android.widget.*
import androidx.core.view.*
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.lang.ref.WeakReference
import java.util.*
import java.text.SimpleDateFormat

// ============================================================
// Dynamic Island with Live Activities
// ============================================================

class DynamicIslandManager @JvmOverloads constructor(
    private val islandView: View,
    private val containerView: View,
    private val contentView: View,
    context: Context
) {
    private var currentState: IslandState = IslandState.HIDDEN
    private var currentMediaController: android.media.session.MediaController? = null
    private var activeRunnable: Runnable? = null

    enum class IslandState {
        HIDDEN, MEDIA, CALL, NAVIGATION, TIMER, RECORDING, ALARM
    }

    fun showMediaPlayback(mediaController: android.media.session.MediaController, isPlaying: Boolean) {
        currentMediaController = mediaController
        currentState = IslandState.MEDIA
        updateIslandUI(
            resourceId = if (isPlaying) R.drawable.ic_pause_circle_outline else R.drawable.ic_play_circle_outline,
            subtitle = "Now Playing"
        )
        startAutoHideTimer()
    }

    fun showCallDuration(durationSeconds: Int) {
        currentState = IslandState.CALL
        val minutes = durationSeconds / 60
        val secs = durationSeconds % 60
        updateIslandUI(
            resourceId = R.drawable.ic_call_end,
            subtitle = "$minutes:$secs%02d".format(secs)
        )
        startAutoHideTimer()
    }

    fun showNavigationETA(distanceMeters: Int, etaSeconds: Int) {
        currentState = IslandState.NAVIGATION
        val mins = etaSeconds / 60
        updateIslandUI(
            resourceId = R.drawable.ic_directions,
            subtitle = "%d km – %d min".format(distanceMeters / 1000, mins)
        )
        startAutoHideTimer()
    }

    fun showTimerRemaining(seconds: Int) {
        currentState = IslandState.TIMER
        val mins = seconds / 60
        updateIslandUI(
            resourceId = R.drawable.ic_timer,
            subtitle = "%d:%02d".format(mins, seconds % 60)
        )
        startAutoHideTimer()
    }

    fun showRecordingStatus(isRecording: Boolean, durationSeconds: Int) {
        currentState = IslandState.RECORDING
        val mins = durationSeconds / 60
        val icon = if (isRecording) R.drawable.ic_record_pause else R.drawable.ic_record
        updateIslandUI(resourceId = icon, subtitle = "Recording %d:%02d".format(mins, durationSeconds % 60))
        startAutoHideTimer()
    }

    fun showAlarm(timeRemainingMillis: Long) {
        currentState = IslandState.ALARM
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = timeRemainingMillis
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        updateIslandUI(
            resourceId = R.drawable.ic_alarm,
            subtitle = "Alarm at ${sdf.format(calendar.time)}"
        )
        startAutoHideTimer()
    }

    fun hide() {
        currentState = IslandState.HIDDEN
        islandView.visibility = View.GONE
        containerView.visibility = View.GONE
        contentView.visibility = View.GONE
        removeAutoHideTimer()
    }

    private fun updateIslandUI(resourceId: Int, subtitle: String) {
        // Update container – black pill, original iPhone size (44×44 dp)
        containerView.background = android.graphics.drawable.shape.ShapeDrawable(
            android.graphics.drawable.shapes.OvalShape()
        ).apply {
            paint.color = android.graphics.Color.BLACK
        }

        // Update content dot – white, with current activity indicator
        contentView.backgroundResource = resourceId

        // Show the island
        islandView.visibility = View.VISIBLE
        containerView.visibility = View.VISIBLE
        contentView.visibility = View.VISIBLE

        // Force layout with original iPhone dimensions
        val metrics = DisplayMetrics()
        // noinspectionStatement
        ActivityRef(context).windowManager.getDefaultDisplay().getMetrics(metrics)
        val widthDp = 44f // Original iPhone dynamic island size
        val heightDp = 44f
        val widthPx = widthDp * metrics.density
        val heightPx = heightDp * metrics.density
        containerView.layoutParams = LinearLayout.LayoutParams(widthPx.toInt(), heightPx.toInt())
        contentView.layoutParams = LinearLayout.LayoutParams(
            (widthPx - 16).toInt(),
            (heightPx - 16).toInt()
        )
    }

    private fun startAutoHideTimer() {
        removeAutoHideTimer()
        activeRunnable = object : Runnable() {
            override fun run() { hide() }
        }
        Handler(Looper.getMainLooper()).postDelayed(activeRunnable, 5000)
    }

    private fun removeAutoHideTimer() {
        activeRunnable?.let { Handler(Looper.getMainLooper()).removeCallbacks(it) }
        activeRunnable = null
    }
}

// Helper to get activity from context
object ActivityRef {
    @Volatile var instance: HomeScreenActivity? = null
}

// ============================================================
// Control Center (pull from top-right) – NO live clock
// ============================================================

class ControlCenterView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : FrameLayout(context, attrs, defStyle) {

    private var isOpen = false
    private var onToggle: ((Boolean) -> Unit)? = null
    private var brightnesSeek = 0f
    private var isSeeking = false

    private val toggleHandler = object : Handler(Looper.getMainLooper()) {
        handleMessage(msg: Message) {
            when (msg.what) {
                1 -> {
                    animate().alpha(1f).translationX(0f).setDuration(200)
                    isOpen = true
                    onToggle?.invoke(true)
                }
                2 -> {
                    animate().alpha(0f).translationX(80f).setDuration(200)
                    isOpen = false
                    onToggle?.invoke(false)
                }
            }
        }
    }

    init {
        setClickable(true)
        setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    if (!isSeeking) {
                        toggleHandler.sendMessage(Message.obtain(toggleHandler, if (isOpen) 2 else 1))
                    }
                }
            }
            true
        }

        // Inflate control center layout – NO clock, only real CC icons
        inflate(context, R.layout.control_center, this)

        // Brightness slider
        val brightnessSeekBar = findViewById<SeekBar>(R.id.brightnessSeekBar)
        brightnessSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                brightnesSeek = progress / 255f
                if (fromUser) {
                    val attrs = android.util.AttributeSet()
                    // noinspectionStatement
                    ActivityRef.instance?.window?.setAttributes(
                        android.view.WindowManager.LayoutParams().apply {
                            screenBrightness = brightnesSeek
                        }
                    )
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar) { isSeeking = true }
            override fun onStopTrackingTouch(seekBar: SeekBar) { isSeeking = false }
        })

        // Setup quick toggles
        setupQuickToggles()
        // NO setupClock() – removed live clock per request
    }

    private fun setupQuickToggles() {
        // WiFi
        findViewById<View>(R.id.toggleWifi).setOnClickListener {
            val intent = Intent(android.content.Intent.ACTION_MAIN).apply {
                addCategory(android.content.Intent.CATEGORY_ALTERNATIVE)
                putExtra("state", !isWifiEnabled())
            }
            context.startActivity(intent)
        }

        // Bluetooth
        findViewById<View>(R.id.toggleBluetooth).setOnClickListener {
            val intent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE)
            context.startActivity(intent)
        }

        // Do Not Disturb
        findViewById<View>(R.id.toggleDND).setOnClickListener {
            val intent = Intent(android.provider.Settings.ACTION_DO_NOT_DISTURB_SETTINGS)
            context.startActivity(intent)
        }

        // Auto Brightness
        findViewById<View>(R.id.toggleAutoBrightness).setOnClickListener {
            val intent = Intent(android.provider.Settings.ACTION_AUTO_BRIGHTNESS_SETTINGS)
            context.startActivity(intent)
        }
    }

    private fun isWifiEnabled(): Boolean {
        val wifiManager = context.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager
        return wifiManager.isWifiEnabled
    }

    fun setOnToggleListener(listener: ((Boolean) -> Unit)?) { this.onToggle = listener }
}

// ============================================================
// Notification Panel (pull from top-left)
// ============================================================

class NotificationPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : FrameLayout(context, attrs, defStyle) {

    private var isOpen = false
    private var onNotificationClick: ((StatusBarNotification) -> Unit)? = null
    private var notifications: List<StatusBarNotification> = emptyList()

    private val toggleHandler = object : Handler(Looper.getMainLooper()) {
        handleMessage(msg: Message) {
            when (msg.what) {
                1 -> animateOpen()
                2 -> animateClose()
            }
        }
    }

    init {
        setClickable(true)
        setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    toggleHandler.sendMessage(Message.obtain(toggleHandler, if (isOpen) 2 else 1))
                }
            }
            true
        }

        inflate(context, R.layout.notification_panel, this)

        // Swipe down to dismiss
        findViewById<RecyclerView>(R.id.notificationList).setOnScrollListener(object :
            RecyclerView.OnScrollListener() {
            override fun onScrolled(view: RecyclerView?, dx: Float, dy: Float) {
                if (dy > 200) { // Swipe down to dismiss
                    toggleHandler.sendMessage(Message.obtain(toggleHandler, 2))
                }
            }
        })

        loadRecentNotifications()
    }

    private fun loadRecentNotifications() {
        notifications = generatePlaceholderNotifications()
        val adapter = NotificationAdapter(notifications) { sbn ->
            onNotificationClick?.invoke(sbn)
            hide()
        }
        findViewById<RecyclerView>(R.id.notificationList).adapter = adapter
    }

    private fun generatePlaceholderNotifications(): List<StatusBarNotification> {
        val sbn1 = StatusBarNotification(
            "com.android.phone", "Call",
            System.currentTimeMillis(),
            "New voicemail",
            "12:30 PM",
            PendingIntent.getActivity(context, 0, Intent(context, Activity::class.java), 0),
            null, null, null, null, null, null, null, null, null
        )

        val sbn2 = StatusBarNotification(
            "com.whatsapp", "Msg",
            System.currentTimeMillis(),
            "New message",
            "2:15 PM",
            PendingIntent.getActivity(context, 1, Intent(context, Activity::class.java), 0),
            null, null, null, null, null, null, null, null, null
        )

        return listOf(sbn1, sbn2)
    }

    fun setOnNotificationClickListener(listener: ((StatusBarNotification) -> Unit)?) {
        this.onNotificationClick = listener
    }

    fun open() { toggleHandler.sendMessage(Message.obtain(toggleHandler, 1)) }
    fun close() { toggleHandler.sendMessage(Message.obtain(toggleHandler, 2)) }

    private fun animateOpen() {
        isOpen = true
        alpha = 0f
        animate().alpha(1f).setDuration(300)
        bringToFront()
    }

    private fun animateClose() {
        isOpen = false
        alpha = 1f
        animate().alpha(0f).setDuration(300)
        sendToBack()
    }

    // Inner adapter for notification list
    class NotificationAdapter(
        private val items: List<StatusBarNotification>,
        private val onClick: (StatusBarNotification) -> Unit
    ) : RecyclerView.Adapter<NotificationAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val title: TextView = view.findViewById(R.id.notifTitle)
            val subtitle: TextView = view.findViewById(R.id.notifSubtitle)
            val time: TextView = view.findViewById(R.id.notifTime)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.notification_item, parent, false)
            return ViewHolder(view)
        }

        override fun getItemCount(): Int = items.size

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val sbn = items[position]
            holder.title.text = sbn.tickerText?.toString() ?: "Notification"
            holder.subtitle.text = sbn.opaqueExtras?.getString("android.title") ?: "Unknown"
            val sdf = java.text.SimpleDateFormat("hh:mm a", Locale.getDefault())
            holder.time.text = sdf.format(Date.from(sbn.getTimestamp()))
            holder.itemView.setOnClickListener { onClick(sbn) }
        }
    }
}

// ============================================================
// Home Screen Activity – Full iOS 27 experience
// ============================================================

class HomeScreenActivity : BaseActivity() {

    private lateinit var appGrid: RecyclerView
    private lateinit var searchBar: MaterialSearchView
    private lateinit var dockLayout: LinearLayout
    private lateinit var dynamicIslandManager: DynamicIslandManager
    private var installedPackages: List<String> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home_screen)

        ActivityRef.instance = this // for control center / dynamic island access

        // Setup status bar
        setupStatusBar()

        // Setup dynamic island
        val islandView = findViewById<LinearLayout>(R.id.dynamicIsland)
        val containerView = findViewById<View>(R.id.islandContainer)
        val contentView = findViewById<View>(R.id.islandContent)
        dynamicIslandManager = DynamicIslandManager(islandView, containerView, contentView, this)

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

        // App grid (RecyclerView)
        appGrid = findViewById(R.id.appGrid)
        appGrid.layoutManager = LinearLayoutManager(this)

        // Dock
        dockLayout = findViewById(R.id.dock)

        // Load installed apps
        loadInstalledApps()

        // Apply Liquid Glass to whole screen
        applyLiquidGlass(findViewById(android.R.id.content))
    }

    private fun loadInstalledApps() {
        val pm = packageManager
        val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            .filter { pm.getLaunchIntentForPackage(it.packageName) != null && (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
            .sortedBy { pm.getApplicationLabel(it).toString().lowercase(Locale.getDefault()) }
        installedPackages = apps.map { it.packageName }
        setupAppGrid(installedPackages)
        setupDock(apps.take(4)) // first 4 non-system apps for dock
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
            btn.gravity = Gravity.CENTER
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