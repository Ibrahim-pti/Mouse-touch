package com.airmouse.pro.airmouse_pro

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.util.Log
import android.view.accessibility.AccessibilityEvent

/**
 * The only component allowed to actually touch the screen on the user's behalf.
 * [HandTrackingService] computes WHERE and WHAT, then calls these static helpers
 * to dispatch real gestures (tap / long-press / swipe) and global actions
 * (back / home / recents) over whatever app is in the foreground.
 */
class GestureAccessibilityService : AccessibilityService() {

    companion object {
        private const val TAG = "AirMouseA11y"

        @Volatile
        var instance: GestureAccessibilityService? = null
            private set

        val isConnected: Boolean get() = instance != null

        fun tap(x: Float, y: Float) = instance?.dispatchTap(x, y)
        fun doubleTap(x: Float, y: Float) = instance?.dispatchDoubleTap(x, y)
        fun longPress(x: Float, y: Float) = instance?.dispatchLongPress(x, y)
        fun swipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long) =
            instance?.dispatchSwipe(x1, y1, x2, y2, durationMs)

        fun back() = instance?.performGlobalAction(GLOBAL_ACTION_BACK)
        fun home() = instance?.performGlobalAction(GLOBAL_ACTION_HOME)
        fun recents() = instance?.performGlobalAction(GLOBAL_ACTION_RECENTS)
        fun notifications() = instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        Log.i(TAG, "Accessibility service connected")
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        instance = null
        Log.i(TAG, "Accessibility service unbound")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* not needed */ }
    override fun onInterrupt() { /* no-op */ }

    private fun dispatchTap(x: Float, y: Float) {
        val px = clampX(x); val py = clampY(y)
        val path = Path().apply { moveTo(px, py) }
        safeDispatch(GestureDescription.StrokeDescription(path, 0, 60))
    }

    private fun dispatchDoubleTap(x: Float, y: Float) {
        val px = clampX(x); val py = clampY(y)
        // Two quick taps at the same point inside the system double-tap window
        // → registers as a "like" on TikTok / Instagram / etc.
        val first = GestureDescription.StrokeDescription(
            Path().apply { moveTo(px, py) }, 0, 50
        )
        val second = GestureDescription.StrokeDescription(
            Path().apply { moveTo(px, py) }, 150, 50
        )
        try {
            dispatchGesture(
                GestureDescription.Builder().addStroke(first).addStroke(second).build(),
                null, null
            )
        } catch (e: Exception) {
            Log.e(TAG, "dispatchDoubleTap failed", e)
        }
    }

    private fun dispatchLongPress(x: Float, y: Float) {
        val px = clampX(x); val py = clampY(y)
        val path = Path().apply { moveTo(px, py) }
        // ~650ms hold = past the standard Android long-press threshold.
        safeDispatch(GestureDescription.StrokeDescription(path, 0, 650))
    }

    private fun dispatchSwipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long) {
        val path = Path().apply {
            moveTo(clampX(x1), clampY(y1))
            lineTo(clampX(x2), clampY(y2))
        }
        safeDispatch(GestureDescription.StrokeDescription(path, 0, durationMs.coerceIn(60, 2000)))
    }

    private fun safeDispatch(stroke: GestureDescription.StrokeDescription) {
        try {
            dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
        } catch (e: Exception) {
            Log.e(TAG, "dispatchGesture failed", e)
        }
    }

    private val metrics: DisplayMetrics get() = resources.displayMetrics
    private fun clampX(x: Float) = x.coerceIn(1f, metrics.widthPixels - 2f)
    private fun clampY(y: Float) = y.coerceIn(1f, metrics.heightPixels - 2f)
}
