package com.nova.ai

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView

class NovaOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var edgeLightView: FrameLayout? = null
    private var floatingBubble: TextView? = null
    private var colorAnimator: ValueAnimator? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showRgbEdgeLight()
        showFloatingBubble()
    }

    private fun showRgbEdgeLight() {
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val edgeDrawable = GradientDrawable().apply {
            setColor(Color.TRANSPARENT)
            setStroke(18, Color.CYAN)
            cornerRadius = 60f
        }

        edgeLightView = FrameLayout(this).apply {
            background = edgeDrawable
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }


        windowManager.addView(edgeLightView, params)

        // রঙিন RGB অ্যানিমেশন
        colorAnimator = ValueAnimator.ofObject(
            ArgbEvaluator(),
            Color.parseColor("#00E5FF"), // Cyan
            Color.parseColor("#FF00E5"), // Magenta
            Color.parseColor("#7C4DFF"), // Purple
            Color.parseColor("#00FF87"), // Neon Green
            Color.parseColor("#00E5FF")  // Back to Cyan
        ).apply {
            duration = 3500
            repeatCount = ValueAnimator.INFINITE
            addUpdateListener { animator ->
                val color = animator.animatedValue as Int
                edgeDrawable.setStroke(18, color)
            }
            start()
        }
    }

    private fun showFloatingBubble() {
       return
        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        floatingBubble = TextView(this).apply {
            text = "✦"
            textSize = 26f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#1F6FEB"))
                setStroke(4, Color.parseColor("#00E5FF"))
            }
            setOnClickListener {
                val intent = Intent(this@NovaOverlayService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
                startActivity(intent)
            }
        }

        val params = WindowManager.LayoutParams(
            135,
            135,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 24
            y = 100
        }

        windowManager.addView(floatingBubble, params)
    }

    override fun onDestroy() {
        super.onDestroy()
        colorAnimator?.cancel()
        edgeLightView?.let { windowManager.removeView(it) }
        floatingBubble?.let { windowManager.removeView(it) }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
