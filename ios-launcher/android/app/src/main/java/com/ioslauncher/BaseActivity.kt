package com.ioslauncher

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Vibrator
import android.view.*
import android.view.WindowInsets.*
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowCompat
import android.graphics.*
import android.graphics.drawable.*
import android.view.animation.OvershootInterpolator
import android.animation.ObjectAnimator
import android.animation.PathInterpolatorCompat

// Base Activity with Liquid Glass effect and spring-like animations
open class BaseActivity : Activity() {

    private val springHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Setup Liquid Glass viewport
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        window.navigationBarColor = android.graphics.Color.TRANSPARENT
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)

        // Enable insets navigation
        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { _, insets ->
            insets
        }
    }

    fun applyLiquidGlass(view: View) {
        // Glass morphism background with dynamic refraction
        view.setBackground(
            LayerDrawable(
                arrayOf(
                    GradientDrawable().apply {
                        color = android.graphics.Color.parseColor("#33FFFFFF")
                        shape = GradientDrawable.RECTANGLE
                    },
                    GradientDrawable().apply {
                        color = android.graphics.Color.parseColor("#1AFFFFFF")
                        shape = GradientDrawable.RECTANGLE
                    }
                )
            )
        )
    }

    fun triggerHapticFeedback() {
        val vibrator = getSystemService(VIBRATOR_SERVICE) as Vibrator
        if (vibrator.hasVibrator()) {
            vibrator.vibrate(android.os.VibrationEffect.createOneShot(50, android.os.VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }

    // Spring-like animation using ViewPropertyAnimator
    fun playSpringAnimation(view: View, from: Float, to: Float, duration: Long = 300) {
        view.scaleX = from
        view.scaleY = from
        view.animate()
            .scaleX(to)
            .scaleY(to)
            .setDuration(duration)
            .setInterpolator(OvershootInterpolator(1.5f))
            .start()
    }

    // Jiggle/wobble animation
    fun triggerJiggleAnimation(view: View) {
        val originalX = view.x
        val shakeRange = 8f

        val shake = ObjectAnimator.ofFloat(view, "translationX",
            0f, shakeRange, -shakeRange, shakeRange / 2, 0f)
        shake.duration = 500
        shake.repeatCount = 2
        shake.interpolator = PathInterpolatorCompat.create(0.4f, 0f, 0.2f, 1f)
        shake.start()

        // Reset after animation
        springHandler.postDelayed({
            view.translationX = 0f
        }, 500)
    }
}