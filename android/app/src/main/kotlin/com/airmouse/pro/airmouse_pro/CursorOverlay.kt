package com.airmouse.pro.airmouse_pro

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import kotlin.math.max

/**
 * A small always-on-top view that visualises the virtual cursor and its current
 * state (idle / click / scroll / like / back). It never intercepts touches — the
 * window is flagged NOT_TOUCHABLE so the gesture beneath it still reaches the app.
 */
class CursorOverlay(private val context: Context) {

    private val windowManager =
        context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

    private var cursorView: CursorView? = null
    private var params: WindowManager.LayoutParams? = null
    private var added = false

    private val density = context.resources.displayMetrics.density
    private var radiusPx = 18f * density

    fun setSizeDp(dp: Float) {
        radiusPx = max(10f, dp) * density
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
        val pad = radiusPx * 1.5f
        lp.x = (x - pad).toInt()
        lp.y = (y - pad).toInt()
        try {
            windowManager.updateViewLayout(view, lp)
        } catch (_: Exception) {
        }
    }

    fun setAction(action: GestureMapper.Action) {
        cursorView?.setAction(action)
    }

    fun setSleeping(sleeping: Boolean) {
        cursorView?.setSleeping(sleeping)
    }

    fun triggerLikeEffect() {
        cursorView?.triggerLikeEffect()
    }

    fun triggerClickEffect() {
        cursorView?.triggerClickEffect()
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

    private class CursorView(context: Context) : View(context) {
        var radius = 18f
        private var currentAction = GestureMapper.Action.NONE
        private var isSleeping = false
        private var likeAnimProgress = 0f
        private var clickAnimProgress = 0f

        private val brandColor = Color.parseColor("#635BFF")
        private val likeColor = Color.parseColor("#FF2D55")
        private val scrollColor = Color.parseColor("#00E676")
        private val sleepColor = Color.parseColor("#64748B") // Muted sleep color

        private val core = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val glow = Paint(Paint.ANTI_ALIAS_FLAG)
        private val pulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            val size = (radius * 3.0f).toInt()
            setMeasuredDimension(size, size)
        }

        fun setAction(action: GestureMapper.Action) {
            if (currentAction != action) {
                currentAction = action
                invalidate()
            }
        }

        fun setSleeping(sleeping: Boolean) {
            if (isSleeping != sleeping) {
                isSleeping = sleeping
                invalidate()
            }
        }

        fun triggerLikeEffect() {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 400
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    likeAnimProgress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        fun triggerClickEffect() {
            ValueAnimator.ofFloat(0f, 1f).apply {
                duration = 250
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    clickAnimProgress = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

        override fun onDraw(canvas: Canvas) {
            val cx = width / 2f
            val cy = height / 2f

            if (isSleeping) {
                // Dormant battery-saver mode: subtle translucent breathing indicator
                glow.color = sleepColor
                glow.alpha = 25
                canvas.drawCircle(cx, cy, radius * 0.75f, glow)

                core.color = sleepColor
                core.alpha = 120
                canvas.drawCircle(cx, cy, radius * 0.30f, core)

                ring.color = Color.WHITE
                ring.alpha = 100
                ring.strokeWidth = radius * 0.08f
                canvas.drawCircle(cx, cy, radius * 0.55f, ring)
                return
            }

            val activeColor = when (currentAction) {
                GestureMapper.Action.LIKE -> likeColor
                GestureMapper.Action.SCROLL_DOWN, GestureMapper.Action.SCROLL_UP -> scrollColor
                GestureMapper.Action.CLICK -> brandColor
                else -> brandColor
            }

            // Outer soft glow
            glow.color = activeColor
            glow.alpha = if (currentAction != GestureMapper.Action.NONE && currentAction != GestureMapper.Action.MOVE) 110 else 45
            canvas.drawCircle(cx, cy, radius * 0.95f, glow)

            // Like ripple wave (when user liked in TikTok / Instagram)
            if (likeAnimProgress in 0.01f..0.99f) {
                pulsePaint.color = likeColor
                pulsePaint.alpha = ((1f - likeAnimProgress) * 255).toInt()
                pulsePaint.strokeWidth = radius * 0.15f
                canvas.drawCircle(cx, cy, radius * (0.8f + likeAnimProgress * 0.6f), pulsePaint)
            }

            // Click ripple
            if (clickAnimProgress in 0.01f..0.99f) {
                pulsePaint.color = brandColor
                pulsePaint.alpha = ((1f - clickAnimProgress) * 200).toInt()
                pulsePaint.strokeWidth = radius * 0.12f
                canvas.drawCircle(cx, cy, radius * (0.6f + clickAnimProgress * 0.5f), pulsePaint)
            }

            // Inner Core Dot
            core.color = activeColor
            core.alpha = 240
            val isActionActive = currentAction != GestureMapper.Action.NONE && currentAction != GestureMapper.Action.MOVE
            canvas.drawCircle(cx, cy, radius * (if (isActionActive) 0.55f else 0.38f), core)

            // White Ring
            ring.color = Color.WHITE
            ring.alpha = 240
            ring.strokeWidth = radius * 0.12f
            canvas.drawCircle(cx, cy, radius * 0.68f, ring)
        }
    }
}

