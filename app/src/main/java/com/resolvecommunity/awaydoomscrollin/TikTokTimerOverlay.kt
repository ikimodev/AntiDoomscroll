package com.resolvecommunity.awaydoomscrollin

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Rect
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView

/** Covers the expired video viewport while leaving navigation outside it tappable. */
internal class TikTokTimerOverlay(private val service: AccessibilityService) {
    private var view: TextView? = null
    private var visibleBounds: Rect? = null

    fun show(bounds: Rect): Boolean {
        if (bounds.isEmpty) {
            hide()
            return false
        }
        if (bounds == visibleBounds) return true
        val manager = service.getSystemService(WindowManager::class.java) ?: return false
        val existing = view
        val curtain = existing ?: TextView(service).apply {
            setBackgroundColor(Color.rgb(15, 21, 35))
            setTextColor(Color.WHITE)
            textSize = 18f
            text = AppText.get(R.string.short_video_timer_reached)
            gravity = Gravity.CENTER
            isClickable = true
        }
        @Suppress("RtlHardcoded")
        val params = WindowManager.LayoutParams(
            bounds.width(), bounds.height(),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.OPAQUE
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = bounds.left
            y = bounds.top
            setTitle("AntiDoomscroll TikTok timer")
        }
        return try {
            if (existing == null) manager.addView(curtain, params)
            else manager.updateViewLayout(curtain, params)
            view = curtain
            visibleBounds = Rect(bounds)
            true
        } catch (error: RuntimeException) {
            Log.w("TikTokTimerOverlay", "Could not show the timer curtain", error)
            hide()
            false
        }
    }

    fun hide() {
        val curtain = view ?: return
        view = null
        visibleBounds = null
        try {
            service.getSystemService(WindowManager::class.java)?.removeViewImmediate(curtain)
        } catch (error: IllegalArgumentException) {
            Log.d("TikTokTimerOverlay", "Timer curtain was already detached", error)
        }
    }
}
