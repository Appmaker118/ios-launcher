package com.ioslauncher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Vibrator
import android.view.*;
import android.view.WindowInsets.*
import androidx.annotation.*
import com.google.android.material.appbar.MaterialToolbar
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.OnApplyWindowInsetsListener
import android.graphics.*
import android.graphics.drawable.*
import android.os.Build
import android.provider.Settings
import java.util.*

// iOS 27 Liquid Glass Effect - Base Activity with glassmorphism
class BaseActivity : Activity() {

    private var lastTapTime = 0L
    private val springConfig = SpringForceConfig()
    private val jiggleAnimator = JiggleAnimation()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Setup Liquid Glass viewport
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        // Enable insets navigation
        window.setOnApplyWindowInsetsListener { _, insets ->
            WindowInsetsCompat.systemBars(insets)
        }
    }

    fun applyLiquidGlass(view: View) {
        // iOS 27 Liquid Glass with real-time refraction
        view.setOnApplyWindowInsetsListener { _, insets ->
            val systemBars = WindowInsetsCompat.systemBars(insets)
            val insetsCompat = WindowInsetsCompat.replaceSystemBars(
                insets,
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insetsCompat
        }

        // Glass morphism background with dynamic refraction
        val paint = Paint()
        paint.isAntiAlias = true
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.alpha = 0x40 // 25% opacity for glass effect

        view.setBackground(
            LayerDrawable(
                arrayOf(
                    GradientDrawable().apply {
                        color = android.graphics.Color(0x33FFFFFF)
                        shape = GradientDrawable.RECTANGLE
                    },
                    // Refraction overlay simulation
                    PaintDrawable().apply {
                        color = android.graphics.Color(0x1AFFFFFF)
                    }
                )
            )
        )
    }

    fun triggerHapticFeedback() {
        val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    fun playSpringAnimation(view: View, from: Float, to: Float, duration: Long = 300) {
        springConfig.apply {
            spring = Spring(
                spring = SpringConfig.STIFFNESS_HIGH,
                damping = SpringConfig.DAMPING_RATIO_MEDIUM_BOUNCY,
                mass = 1f,
                initialVelocity = 0f
            )
            val animation = springAnimation(view, targetValue = to)
            animation.startValue = from
            animation.duration = duration
            animation.start()
        }
    }

    fun triggerJiggleAnimation(view: View) {
        jiggleAnimator.start(view)
    }
}

// Spring animation configuration matching iOS 27
class SpringForceConfig {
    fun SpringConfig() {
        stiffness = SpringConfig.STIFFNESS_HIGH
        dampingRatio = SpringConfig.DAMPING_RATIO_MEDIUM_BOUNCY
    }

    companion object {
        const val STIFFNESS_HIGH = SpringForce.STIFFNESS_HIGH
        const val DAMPING_RATIO_MEDIUM_BOUNCY = SpringForce.DAMPING_RATIO_MEDIUM_BOUNCY
    }
}

// Jiggle animation for icon wobble effect
class JiggleAnimation {
    fun start(view: View) {
        val originalX = view.x
        val originalY = view.y
        val shakeRange = 8f

        val shake = ObjectAnimator.ofFloat(view, "x",
            originalX, originalX + shakeRange, originalX - shakeRange, originalX + shakeRange / 2, originalX)
        shake.duration = 500
        shake.repeatCount = 3
        shake.interpolator = androidx.core.view.animation.PathInterpolatorCompat.create(0.4, 0, 0.2, 1)
        shake.start()

        // Reset after animation
        Handler(Looper.getMainLooper()).postDelayed({
            view.x = originalX
        }, 500)
    }
}

// Lock Screen Activity - iOS 27 style
class LockScreenActivity : BaseActivity() {

    private lateinit var lockView: View
    private lateinit var timeText: TextView
    private lateinit var dateText: TextView
    private var pinInput = ""
    private val maxPinLength = 6

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.lock_screen)

        // Fullscreen immersive
        window.setFlags(
            WindowManager.LayoutParams.FLAG_FULLSCREEN,
            WindowManager.LayoutParams.FLAG_FULLSCREEN
        )
        systemUiFocus()

        lockView = findViewById(R.id.lockView)
        timeText = findViewById(R.id.timeText)
        dateText = findViewById(R.id.dateText)

        // Apply Liquid Glass effect
        applyLiquidGlass(lockView)

        // Setup clock
        updateClock()

        // Touch handler for pin entry
        lockView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    // Show pin entry on swipe up
                    if (event.rawY < lockView.height / 3) {
                        startPinEntry()
                    }
                }
            }
            true
        }

        // Start clock update
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed({ updateClock(); handler.postDelayed(this, 1000) }, 1000)
    }

    private fun systemUiFocus() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )
    }

    private fun updateClock() {
        val calendar = Calendar.getInstance()
        timeText.text = String.format(Locale.getDefault(), "%02d:%02d",
            calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE))
        dateText.text = String.format(Locale.getDefault(), "%tB %te, %tY",
            calendar, calendar, calendar)
    }

    private fun startPinEntry() {
        // Animate to pin entry
        val handler = Handler(Looper.getMainLooper())
        playSpringAnimation(lockView, 0f, 1f)
        handler.postDelayed({
            // Navigate to pin verification
            val intent = Intent(this@LockScreenActivity, PinEntryActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        }, 300)
    }
}

// Pin Entry Activity
class PinEntryActivity : BaseActivity() {

    private lateinit var pinViews: ArrayView[]
    private var enteredPin = ""
    private val correctPin = "123456" // In production, use secure storage

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.pin_entry)

        pinViews = arrayOf(
            findViewById(R.id.pin1),
            findViewById(R.id.pin2),
            findViewById(R.id.pin3),
            findViewById(R.id.pin4),
            findViewById(R.id.pin5),
            findViewById(R.id.pin6)
        )

        findViewById<MaterialToolbar>(R.id.toolbar).setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.clear -> clearPin() -> true
                else -> false
            }
        }

        setupPinButtons()
        applyLiquidGlass(findViewById(android.R.id.content))
    }

    private fun setupPinButtons() {
        val pinLayout = findViewById<LinearLayout>(R.id.pinLayout)

        pinLayout.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    playSpringAnimation(event.targetView as View, 0f, 0.95f)
                }
            }
            true
        }

        // Number buttons 0-9
        val numberButtons = intArrayOf(
            findViewById(R.id.btn0),
            findViewById(R.id.btn1),
            findViewById(R.id.btn2),
            findViewById(R.id.btn3),
            findViewById(R.id.btn4),
            findViewById(R.id.btn5),
            findViewById(R.id.btn6),
            findViewById(R.id.btn7),
            findViewById(R.id.btn8),
            findViewById(R.id.btn9)
        )

        for (i in numberButtons.indices) {
            numberButtons[i].setOnClickListener {
                addDigit(i)
            }
        }

        // Delete button
        findViewById(R.id.btnDelete).setOnClickListener { clearPin() }
    }

    private fun addDigit(digit: Int) {
        if (enteredPin.length >= maxPinLength) return

        enteredPin += digit
        updatePinDisplay()

        if (enteredPin.length == maxPinLength) {
            verifyPin()
        } else {
            triggerHapticFeedback()
        }
    }

    private fun updatePinDisplay() {
        for (i in pinViews.indices) {
            pinViews[i].text = if (i < enteredPin.length) enteredPin.substring(i, i + 1) else ""
        }
    }

    private fun clearPin() {
        enteredPin = ""
        updatePinDisplay()
        playSpringAnimation(findViewById(R.id.pinContainer), 1f, 0.95f)
        triggerHapticFeedback()
    }

    private fun verifyPin() {
        if (enteredPin == correctPin) {
            // Correct pin - go to home
            triggerHapticFeedback()
            playSpringAnimation(findViewById(R.id.pinContainer), 0f, -1f, 500)
            Handler(Looper.getMainLooper()).postDelayed({
                startHomeScreen()
                finish()
                finishAffinity()
            }, 500)
        } else {
            // Wrong pin - shake animation
            triggerJiggleAnimation(findViewById(R.id.pinContainer))
            clearPin()
            playSpringAnimation(findViewById(R.id.pinContainer), 1f, 0.9f, 200)
        }
    }

    private fun startHomeScreen() {
        val intent = Intent(this@PinEntryActivity, HomeScreenActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
        startActivity(intent)
    }
}

// Home Screen Activity - Full iOS 27 experience
class HomeScreenActivity : BaseActivity() {

    private lateinit var collectionView: HorizontalPager
    private lateinit var searchBar: MaterialSearchView
    private lateinit var dock: DockView
    private var apps: List<AppItem> = []
    private var isJiggling = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.home_screen)

        // Setup status bar with iOS 27 style
        setupStatusBar()

        // Setup search bar
        searchBar = findViewById(R.id.searchBar)
        searchBar.setOnQueryTextListener(object : MaterialSearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) {
                searchApps(query)
            }

            override fun onQueryTextChange(newText: String?) {
                filterApps(newText)
            }
        })

        // Setup collection view (app grid)
        collectionView = findViewById(R.id.appGrid)
        collectionView.adapter = AppGridAdapter(this, apps) { app ->
            launchApp(app)
        }

        // Setup dock
        dock = findViewById(R.id.dock)
        dock.setupDockItems()

        // Pull to refresh animation
        collectionView.setOnPullToRefreshListener { callback ->
            loadApps()
            callback.onRefreshComplete()
        }

        // Load apps initially
        loadApps()

        // Apply Liquid Glass to main content
        applyLiquidGlass(findViewById(android.R.id.content))
    }

    private fun setupStatusBar() {
        // iOS 27 status bar with dynamic island support
        window.statusBarColor = android.graphics.Color(0x1A1A1F) // iOS midnight black

        // Add clock/date to status bar area
        val statusBarView = findViewById(R.id.statusBar)
        statusBarView.setBackgroundResource(R.drawable.status_bar_gradient)

        // Dynamic island animation for notifications
        val dynamicIsland = findViewById<View>(R.id.dynamicIsland)
        dynamicIsland.setOnClickListener {
            showNotificationSummary()
        }
    }

    private fun loadApps() {
        // Simulate app loading with spring animation
        apps = generateMockApps()
        collectionView.adapter = AppGridAdapter(this, apps) { app ->
            launchApp(app)
        }

        // Staggered spring animation for app icons
        val handler = Handler(Looper.getMainLooper())
        for (i in apps.indices) {
            handler.postDelayed({
                playSpringAnimation(collectionView, 0f, 1f, 200)
            }, i * 50)
        }
    }

    private fun searchApps(query: String?) {
        if (query.isNullOrEmpty()) {
            collectionView.adapter = AppGridAdapter(this, apps) { app ->
                launchApp(app)
            }
            return
        }

        val filtered = apps.filter { app ->
            app.name.toLowerCase().contains(query?.toLowerCase() ?: "") ||
            app.bundleId.toLowerCase().contains(query?.toLowerCase() ?: "")
        }

        collectionView.adapter = AppGridAdapter(this, filtered) { app ->
            launchApp(app)
        }
    }

    private fun filterApps(newText: String?) {
        if (newText.isNullOrEmpty()) {
            collectionView.adapter = AppGridAdapter(this, apps) { app ->
                launchApp(app)
            }
            return
        }

        val filtered = apps.filter { app ->
            app.name.toLowerCase().contains(newText?.toLowerCase() ?: "") ||
            app.bundleId.toLowerCase().contains(newText?.toLowerCase() ?: "")
        }

        collectionView.adapter = AppGridAdapter(this, filtered) { app ->
            launchApp(app)
        }
    }

    private fun launchApp(app: AppItem) {
        triggerHapticFeedback()
        playSpringAnimation(findViewById(android.R.id.content), 0f, 0.95f, 150)

        val intent = when (app.type) {
            "web" -> {
                val webIntent = Intent(Intent.ACTION_VIEW).apply {
                    setData(Uri.parse(app.url))
                }
                startActivity(webIntent)
            }
            "settings" -> {
                // Open specific setting
                val settingsIntent = Intent(Settings.ACTION_SETTINGS)
                startActivity(settingsIntent)
            }
            else -> {
                // Main app launch
                val mainIntent = Intent(this@HomeScreenActivity, MainLauncherActivity::class.java)
                mainIntent.putExtra("app_id", app.id)
                startActivity(mainIntent)
            }
        }

        // Spring back animation
        playSpringAnimation(findViewById(android.R.id.content), 0.95f, 1f, 200)
    }

    private fun showNotificationSummary() {
        // Dynamic island notification summary
        val island = findViewById<View>(R.id.dynamicIsland)
        island.visibility = View.VISIBLE
        playSpringAnimation(island, 0f, 8f, 300)

        // Auto-hide after 3 seconds
        Handler(Looper.getMainLooper()).postDelayed({
            island.visibility = View.GONE
        }, 3000)
    }

    private fun generateMockApps(): List<AppItem> {
        return listOf(
            AppItem(id: "1", name: "Messages", bundleId: "com.apple.messages", type: "native", icon: R.drawable.ic_messages),
            AppItem(id: "2", name: "Photos", bundleId: "com.apple.photos", type: "native", icon: R.drawable.ic_photos),
            AppItem(id: "3", name: "Settings", bundleId: "com.apple.settings", type: "native", icon: R.drawable.ic_settings),
            AppItem(id: "4", name: "Weather", bundleId: "com.apple.weather", type: "native", icon: R.drawable.ic_weather),
            AppItem(id: "5", name: "Clock", bundleId: "com.apple.clock", type: "native", icon: R.drawable.ic_clock),
            AppItem(id: "6", name: "Calculator", bundleId: "com.apple.calculator", type: "native", icon: R.drawable.ic_calculator),
            AppItem(id: "7", name: "Notes", bundleId: "com.apple.notes", type: "native", icon: R.drawable.ic_notes),
            AppItem(id: "8", name: "Music", bundleId: "com.apple.music", type: "native", icon: R.drawable.ic_music),
            AppItem(id: "9", name: "TV", bundleId: "com.apple.tv", type: "native", icon: R.drawable.ic_tv),
            AppItem(id: "10", name: "Files", bundleId: "com.apple.files", type: "native", icon: R.drawable.ic_files),
            AppItem(id: "11", name: "Camera", bundleId: "com.apple.camera", type: "native", icon: R.drawable.ic_camera),
            AppItem(id: "12", name: "Safari", bundleId: "com.apple.safari", type: "native", icon: R.drawable.ic_safari)
        )
    }
}

// App Item data class
data class AppItem(
    val id: String,
    val name: String,
    val bundleId: String,
    val type: String,
    @DrawableRes val icon: Int
)

// App Grid Adapter
class AppGridAdapter(
    context: Context,
    private val apps: List<AppItem>,
    private val onAppClick: (AppItem) -> Unit
) : RecyclerView.Adapter<AppGridAdapter.AppViewHolder>() {

    class AppViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.appIcon)
        val name: TextView = view.findViewById(R.id.appName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AppViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.app_grid_item, parent, false)
        return AppViewHolder(view)
    }

    override fun getItemCount(): Int = apps.size

    override fun onBindViewHolder(holder: AppViewHolder, position: Int) {
        val app = apps[position]
        holder.icon.setImageResource(app.icon)
        holder.name.text = app.name

        // Spring on bind
        holder.itemView.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    playSpringAnimation(holder.itemView, 1f, 0.95f)
                }
            }
            true
        }

        holder.itemView.setOnClickListener {
            onAppClick(app)
        }
    }
}

// Dock View
class DockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : LinearLayout(context, attrs, defStyle) {

    private var dockItems: List<DockItem> = []

    fun setupDockItems() {
        dockItems = listOf(
            DockItem(id: "1", appName: "Photos", icon: R.drawable.ic_dock_photos),
            DockItem(id: "2", appName: "Messages", icon: R.drawable.ic_dock_messages),
            DockItem(id: "3", appName: "Settings", icon: R.drawable.ic_dock_settings),
            DockItem(id: "4", appName: "Music", icon: R.drawable.ic_dock_music)
        )

        val layoutParams = LinearLayout.LayoutParams(
            0,
            LayoutParams.MATCH_PARENT,
            1f
        )

        removeAllViews()
        for ((index, item) in dockItems.withIndex()) {
            val btn = Button(context).apply {
                text = item.appName
                setCompoundDrawablesWithIntrinsicBounds(item.icon, 0, 0, 0)
                textColor = android.graphics.Color(0xFFFFFFFF)
                textSize = 14f
                gravity = Gravity.CENTER
                layoutParams.width = 0
                layoutParams.gravity = Gravity.CENTER_HORIZONTAL
                setBackgroundResource(R.drawable.dock_button_bg)
                setPadding(24, 8, 24, 8)
            }
            addView(btn, layoutParams)
        }
    }

    data class DockItem(
        val id: String,
        val appName: String,
        @DrawableRes val icon: Int
    )
}

// Main Launcher Activity
class MainLauncherActivity : BaseActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Check if launching from app click
        val appId = intent.getStringExtra("app_id")

        if (appId != null) {
            // Launch specific app
            val intent = Intent(this@MainLauncherActivity, HomeScreenActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            startActivity(intent)
            finish()
        } else {
            // Default to home screen
            val intent = Intent(this@MainLauncherActivity, HomeScreenActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }
    }
}

// Material Search View - simplified
class MaterialSearchView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyle: Int = 0
) : FrameLayout(context, attrs, defStyle) {

    private var onQueryTextListener: OnQueryTextListener? = null
    private var editText: EditText? = null

    @JvmField
    var text: String = ""

    init {
        inflate(context, R.layout.material_search_view, this)

        editText = findViewById(R.id.searchEditText)
        if (editText != null) {
            editText.setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_ENTER && event.action == KeyEvent.ACTION_UP) {
                    onQueryTextListener?.onQueryTextSubmit(text)
                    true
                } else false
            }

            editText.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: CharSequence?) {}
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(c: CharSequence?, start: Int, before: Int, count: Int) {
                    onQueryTextListener?.onQueryTextChange(s?.toString() ?: "")
                }
            })
        }

        findViewById(R.id.closeBtn).setOnClickListener {
            editText?.setText("")
            editText?.setVisibility(View.GONE)
            findViewById(R.id.clearBtn).setVisibility(View.GONE)
        }
    }

    interface OnQueryTextListener {
        fun onQueryTextSubmit(query: String?): Boolean
        fun onQueryTextChange(newText: String?): Unit
    }

    fun setOnQueryTextListener(listener: OnQueryTextListener?) {
        this.onQueryTextListener = listener
    }

    fun startSearch() {
        if (editText != null) {
            editText.isEnabled = true
            editText.isFocusable = true
            editText.isFocusableInTouchMode = true
            editText.requestFocus()
            // Show soft keyboard
            val inputMethodManager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.showSoftInput(editText, InputMethodManager.SHOW_FORCED)
        }
    }

    fun stopSearch() {
        if (editText != null) {
            editText.isEnabled = false
            editText.isFocusable = false
            editText.isFocusableInTouchMode = false
            val inputMethodManager = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            inputMethodManager.hideSoftInputFromWindow(editText.windowToken, 0)
        }
    }
}

// Material Search View XML layout
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content">

    <EditText
        android:id="@+id/searchEditText"
        android:layout_width="match_parent"
        android:layout_height="40dp"
        android:hint="Search..."
        android:background="@drawable/search_bg"
        android:paddingStart="16dp"
        android:paddingEnd="16dp"
        android:textColor="@android:color/white"
        android:textColorHint="@android:color/darker_gray"
        android:inputType="textAutoComplete"
        android:maxLines="1"
        android:singleLine="true"/>

    <ImageView
        android:id="@+id/closeBtn"
        android:layout_width="32dp"
        android:layout_height="32dp"
        android:layout_gravity="end|top"
        android:layout_margin="8dp"
        android:src="@drawable/ic_close"
        android:contentDescription="Close search"/>

    <ImageView
        android:id="@+id/clearBtn"
        android:layout_width="32dp"
        android:layout_height="32dp"
        android:layout_gravity="end|top"
        android:layout_margin="8dp"
        android:src="@drawable/ic_close"
        android:visibility="gone"
        android:contentDescription="Clear search"/>

</FrameLayout>