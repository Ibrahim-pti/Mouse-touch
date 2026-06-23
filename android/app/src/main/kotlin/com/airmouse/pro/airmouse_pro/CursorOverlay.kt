package com.airmouse.pro.airmouse_pro

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.max

/**
 * A small always-on-top view that visualises the virtual cursor and its current
 * state (idle / click / scroll / action). It never intercepts touches — the
 * window is flagged NOT_TOUCHABLE so the gesture beneath it still reaches the app.
 */
class CursorOverlay(private val context: Context) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var cursorView: CursorView? = null
    private var params: WindowManager.LayoutParams? = null
    private var added = false

    private val density = context.resources.displayMetrics.density
    private var radiusPx = 16f * density

    fun setSizeDp(dp: Float) {
        radiusPx = max(8f, dp) * density
        cursorView?.radius = radiusPx
    }

    fun show() {
        if (added) return
        val view = CursorView(context).also { it.radius = radiusPx }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
        try {
            windowManager.addView(view, lp)
            cursorView = view
            params = lp
            added = true
        } catch (e: Exception) {
            android.util.Log.e("AirMouseOverlay", "addView failed", e)
        }
    }

    /** Moves the cursor centre to the given screen pixel coordinates. */
    fun moveTo(x: Float, y: Float) {
        val view = cursorView ?: return
        val lp = params ?: return
        val half = (radiusPx * 2).toInt()
        lp.x = (x - radiusPx).toInt()
        lp.y = (y - radiusPx).toInt()
        try {
            windowManager.updateViewLayout(view, lp)
        } catch (_: Exception) {
        }
    }

    /** true while a gesture (click/scroll/back) is firing — cursor fills in. */
    fun setActive(active: Boolean) {
        cursorView?.let {
            if (it.active != active) {
                it.active = active
                it.invalidate()
            }
        }
    }

    fun hide() {
        val view = cursorView ?: return
        try {
            windowManager.removeView(view)
        } catch (_: Exception) {
        }
        cursorView = null
        added = false
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE

    /** A clean single-colour pointer: soft outer halo, white ring, solid core.
     *  When [active] it fills in to confirm the gesture. */
    private class CursorView(context: Context) : View(context) {
        var radius = 16f
        var active = false

        private val brand = Color.parseColor("#635BFF")  // single modern indigo

        private val core = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val glow = Paint(Paint.ANTI_ALIAS_FLAG)

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val size = (radius * 2).toInt()
            setMeasuredDimension(size, size)
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f

            glow.color = brand
            glow.alpha = if (active) 90 else 45
            canvas.drawCircle(cx, cy, radius * 0.95f, glow)

            core.color = brand
            core.alpha = 235
            canvas.drawCircle(cx, cy, radius * (if (active) 0.6f else 0.4f), core)

            ring.color = Color.WHITE
            ring.alpha = 235
            ring.strokeWidth = radius * 0.12f
            canvas.drawCircle(cx, cy, radius * 0.7f, ring)
        }
    }
}
