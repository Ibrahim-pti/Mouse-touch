package com.airmouse.pro.airmouse_pro

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.NotificationCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult
import java.util.concurrent.Executors

/**
 * The brain. Runs the camera, feeds frames to MediaPipe, smooths the cursor,
 * maps gestures to real touches and paints the overlay. Lives as a foreground
 * service so it keeps controlling other apps (TikTok, browser, …) while the
 * Flutter UI is gone. Every external call is guarded so a single bad frame can
 * never crash the whole service.
 */
class HandTrackingService : Service(), LifecycleOwner {

    companion object {
        private const val TAG = "AirMouseTracking"
        private const val CHANNEL_ID = "airmouse_tracking"
        private const val NOTIF_ID = 4711
        private const val SCROLL_INTERVAL = 360L      // ms between repeated scrolls
        private const val BACK_COOLDOWN = 1000L
        private const val LIKE_COOLDOWN = 1200L

        @Volatile var isRunning = false; private set

        const val ACTION_START = "com.airmouse.pro.START"
        const val ACTION_STOP = "com.airmouse.pro.STOP"
    }

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val main = Handler(Looper.getMainLooper())
    private val cameraExecutor = Executors.newSingleThreadExecutor()

    private lateinit var overlay: CursorOverlay
    private var helper: HandLandmarkerHelper? = null
    private var faceHelper: FaceLandmarkerHelper? = null
    private var voiceCommander: VoiceCommander? = null
    private var cameraProvider: ProcessCameraProvider? = null
    private var vibrator: Vibrator? = null

    private var screenW = 1080f
    private var screenH = 2400f

    // smoothed cursor (pixels)
    private var curX = 540f
    private var curY = 1200f
    private var hasCursor = false

    // gesture edge / timing state
    private var lastAction = GestureMapper.Action.NONE
    private var lastScroll = 0L
    private var lastBack = 0L
    private var lastLike = 0L
    private var lastClick = 0L
    private var lastSwipe = 0L
    private var lastPinchReleaseTime = 0L

    // eye wink & pause state
    private var lastEyeActionTime = 0L
    private var doubleBlinkStartTime = 0L
    private var isTrackingPaused = false
    private val eyeCooldown = 650L

    override fun onCreate() {
        super.onCreate()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        overlay = CursorOverlay(this)
        measureScreen()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        try {
            startForeground(NOTIF_ID, buildNotification())
        } catch (e: Exception) {
            Log.e(TAG, "startForeground failed", e)
            stopSelf()
            return START_NOT_STICKY
        }
        if (!isRunning) startPipeline()
        return START_STICKY
    }

    private fun startPipeline() {
        isRunning = true
        isTrackingPaused = false
        lifecycleRegistry.currentState = Lifecycle.State.STARTED

        overlay.setSizeDp(Prefs.getFloat(this, Prefs.KEY_CURSOR_SIZE, 30f))
        overlay.show()
        overlay.setAction(GestureMapper.Action.NONE)

        // Hand Tracker
        helper = HandLandmarkerHelper(
            context = this,
            onResult = { result, _, _ -> main.post { safeOnHand(result) } },
            onError = { msg -> Log.e(TAG, "MediaPipe Hands: $msg") }
        ).also { it.setup() }

        // Face & Eye Tracker
        faceHelper = FaceLandmarkerHelper(
            context = this,
            onResult = { result, _, _ -> main.post { safeOnFace(result) } },
            onError = { msg -> Log.e(TAG, "MediaPipe Face: $msg") }
        ).also { it.setup() }

        // Voice Command Assistant
        val voiceEnabled = Prefs.getBool(this, Prefs.KEY_VOICE_CONTROL, true)
        val hasMic = androidx.core.content.ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (voiceEnabled && hasMic) {
            voiceCommander = VoiceCommander(
                context = this,
                onScroll = { down -> doScroll(down = down, now = SystemClock.uptimeMillis()) },
                onLike = {
                    val tapX = curX.coerceIn(screenW * 0.15f, screenW * 0.85f)
                    val tapY = curY.coerceIn(screenH * 0.20f, screenH * 0.80f)
                    GestureAccessibilityService.doubleTap(tapX, tapY)
                    overlay.triggerLikeEffect()
                    buzz(55)
                },
                onSwipe = {
                    GestureAccessibilityService.swipeLeft(screenW, screenH)
                    buzz(35)
                },
                onPauseToggle = { paused ->
                    isTrackingPaused = paused
                    overlay.setSleeping(paused)
                    buzz(if (paused) 80L else 40L)
                },
                onFeedback = { _ ->
                    buzz(20L)
                }
            ).also { it.start() }
            Log.i(TAG, "VoiceCommander active")
        }

        startCamera()
    }

    private fun startCamera() {
        val future = ProcessCameraProvider.getInstance(this)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider

                // A modest analysis resolution keeps memory + latency low.
                val resolution = ResolutionSelector.Builder()
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            Size(480, 640),
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                        )
                    )
                    .build()

                val analysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolution)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .build()

                analysis.setAnalyzer(cameraExecutor, ::analyzeFrame)

                provider.unbindAll()
                provider.bindToLifecycle(
                    this, CameraSelector.DEFAULT_FRONT_CAMERA, analysis
                )
                Log.i(TAG, "Camera bound")
            } catch (e: Exception) {
                Log.e(TAG, "Camera bind failed", e)
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(this))
    }

    // battery saver & idle management
    private var lastHandDetectedTime = SystemClock.uptimeMillis()
    private var isInPowerSaveMode = false
    private var lastPowerSaveFrameTime = 0L
    private var lastProcessTime = 0L
    private val minFrameInterval = 28L // Target smooth ~35 FPS to prevent UI thread drops
    private val powerSaveIdleTimeout = 15000L // 15 seconds idle
    private val powerSaveFrameInterval = 250L // 4 FPS low-power scanning

    private fun analyzeFrame(image: ImageProxy) {
        try {
            val now = SystemClock.uptimeMillis()
            val batterySaverEnabled = Prefs.getBool(this, Prefs.KEY_BATTERY_SAVER, true)

            // When idle for >15s, throttle frame analysis to 4 FPS to reduce CPU heat and save battery!
            if (batterySaverEnabled && isInPowerSaveMode) {
                if (now - lastPowerSaveFrameTime < powerSaveFrameInterval) {
                    image.close()
                    return
                }
                lastPowerSaveFrameTime = now
            } else {
                // Prevent camera pipeline from overloading CPU
                if (now - lastProcessTime < minFrameInterval) {
                    image.close()
                    return
                }
                lastProcessTime = now
            }

            val rotation = image.imageInfo.rotationDegrees
            val mirror = Prefs.getBool(this, Prefs.KEY_MIRROR, true)
            val raw = image.toBitmap()
            val matrix = Matrix().apply {
                postRotate(rotation.toFloat())
                if (mirror) postScale(-1f, 1f)
            }
            val upright =
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)

            val mode = Prefs.getInt(this, Prefs.KEY_CONTROL_MODE, Prefs.MODE_BOTH)
            if (mode == Prefs.MODE_HAND || mode == Prefs.MODE_BOTH) {
                helper?.detect(upright)
            }
            if (mode == Prefs.MODE_EYE || mode == Prefs.MODE_BOTH) {
                faceHelper?.detect(upright)
            }
        } catch (e: Exception) {
            Log.e(TAG, "analyze failed", e)
        } finally {
            try { image.close() } catch (_: Exception) {}
        }
    }

    // ---------------------------------------------------------------- face & eye tracking

    private fun safeOnFace(result: com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult) {
        try {
            onFace(result)
        } catch (e: Exception) {
            Log.e(TAG, "onFace failed", e)
        }
    }

    private fun onFace(result: com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult) {
        val blendshapesOpt = result.faceBlendshapes()
        if (!blendshapesOpt.isPresent) return
        val shapeList = blendshapesOpt.get()
        if (shapeList.isEmpty()) return

        var blinkLeft = 0f
        var blinkRight = 0f
        var squintLeft = 0f
        var squintRight = 0f

        for (item in shapeList) {
            if (item is com.google.mediapipe.tasks.components.containers.Category) {
                when (item.categoryName()) {
                    "eyeBlinkLeft" -> blinkLeft = item.score()
                    "eyeBlinkRight" -> blinkRight = item.score()
                    "eyeSquintLeft" -> squintLeft = item.score()
                    "eyeSquintRight" -> squintRight = item.score()
                }
            } else if (item is com.google.mediapipe.tasks.components.containers.Classifications) {
                for (c in item.categories()) {
                    when (c.categoryName()) {
                        "eyeBlinkLeft" -> blinkLeft = c.score()
                        "eyeBlinkRight" -> blinkRight = c.score()
                        "eyeSquintLeft" -> squintLeft = c.score()
                        "eyeSquintRight" -> squintRight = c.score()
                    }
                }
            }
        }

        val mirror = Prefs.getBool(this, Prefs.KEY_MIRROR, true)
        val rawLeftScore = blinkLeft + squintLeft * 0.30f
        val rawRightScore = blinkRight + squintRight * 0.30f

        // In a selfie mirror reflection, the user's real left eye corresponds to the right side of the mirror
        val userLeftEye = if (mirror) rawRightScore else rawLeftScore
        val userRightEye = if (mirror) rawLeftScore else rawRightScore

        val now = SystemClock.uptimeMillis()

        // Keep alive for battery saver
        lastHandDetectedTime = now
        if (isInPowerSaveMode) {
            isInPowerSaveMode = false
            overlay.setSleeping(false)
        }

        // Both eyes closed & held for > 1.2s -> Toggle Pause / Resume
        if (blinkLeft > 0.65f && blinkRight > 0.65f) {
            if (doubleBlinkStartTime == 0L) {
                doubleBlinkStartTime = now
            } else if (now - doubleBlinkStartTime > 1200L && now - lastEyeActionTime > 1500L) {
                isTrackingPaused = !isTrackingPaused
                overlay.setSleeping(isTrackingPaused)
                buzz(if (isTrackingPaused) 80L else 40L)
                lastEyeActionTime = now
                doubleBlinkStartTime = 0L
                Log.i(TAG, "Tracking paused toggled: $isTrackingPaused")
            }
            return
        } else {
            doubleBlinkStartTime = 0L
        }

        if (isTrackingPaused) return
        if (now - lastEyeActionTime < 450L) return

        val eyeDiff = userLeftEye - userRightEye

        // User closed / winked LEFT eye -> Scroll DOWN (Next video in TikTok/Reels ⬇️)
        if (userLeftEye > 0.38f && eyeDiff > 0.16f) {
            val speed = Prefs.getFloat(this, Prefs.KEY_SCROLL_SPEED, 0.48f)
            val cx = screenW / 2f
            val amount = (screenH * speed).coerceIn(screenH * 0.30f, screenH * 0.70f)
            val startY = screenH * 0.72f
            val endY = (startY - amount).coerceAtLeast(screenH * 0.15f)
            GestureAccessibilityService.swipe(cx, startY, cx, endY, 190)

            lastEyeActionTime = now
            buzz(28L)
            Log.i(TAG, "User LEFT eye closed -> Scrolled Down (L=$userLeftEye, R=$userRightEye)")
        }
        // User closed / winked RIGHT eye -> Scroll UP (Previous video ⬆️)
        else if (userRightEye > 0.38f && -eyeDiff > 0.16f) {
            val speed = Prefs.getFloat(this, Prefs.KEY_SCROLL_SPEED, 0.48f)
            val cx = screenW / 2f
            val amount = (screenH * speed).coerceIn(screenH * 0.30f, screenH * 0.70f)
            val startY = screenH * 0.28f
            val endY = (startY + amount).coerceAtMost(screenH * 0.85f)
            GestureAccessibilityService.swipe(cx, startY, cx, endY, 190)

            lastEyeActionTime = now
            buzz(28L)
            Log.i(TAG, "User RIGHT eye closed -> Scrolled Up (L=$userLeftEye, R=$userRightEye)")
        }
    }

    // ---------------------------------------------------------------- hand gestures

    private fun safeOnHand(result: HandLandmarkerResult) {
        try {
            onHand(result)
        } catch (e: Exception) {
            Log.e(TAG, "onHand failed", e)
        }
    }

    private fun isPinchAction(action: GestureMapper.Action): Boolean =
        action == GestureMapper.Action.SCROLL_DOWN ||
            action == GestureMapper.Action.SCROLL_UP ||
            action == GestureMapper.Action.LIKE ||
            action == GestureMapper.Action.SWIPE_LEFT ||
            action == GestureMapper.Action.SWIPE_RIGHT ||
            action == GestureMapper.Action.LONG_PRESS

    private fun onHand(result: HandLandmarkerResult) {
        val now = SystemClock.uptimeMillis()

        if (result.landmarks().isEmpty()) {
            lastAction = GestureMapper.Action.NONE
            hasCursor = false
            overlay.setAction(GestureMapper.Action.NONE)

            val batterySaverEnabled = Prefs.getBool(this, Prefs.KEY_BATTERY_SAVER, true)
            if (batterySaverEnabled && !isInPowerSaveMode && now - lastHandDetectedTime > powerSaveIdleTimeout) {
                isInPowerSaveMode = true
                overlay.setSleeping(true)
                Log.i(TAG, "Battery Saver: Activated (idle for 15s)")
            }
            return
        }

        // Hand is detected: update timestamp and wake up from power save immediately!
        lastHandDetectedTime = now
        if (isInPowerSaveMode) {
            isInPowerSaveMode = false
            overlay.setSleeping(false)
            Log.i(TAG, "Battery Saver: Hand detected, restored to 100% full speed")
        }

        if (isTrackingPaused) return

        val pinchThreshold = Prefs.getFloat(this, Prefs.KEY_PINCH, 0.065f)
        val r = GestureMapper.analyse(result.landmarks()[0], pinchThreshold)
        moveCursor(r.cursorX, r.cursorY)

        // Detect when user releases a pinch (e.g. after liking or scrolling).
        // Opening fingers back up often looks like an open palm (CLICK) or fist (BACK)
        // for a few frames. We enforce a 380ms cool-down to eliminate accidental clicks!
        if (isPinchAction(lastAction) && !isPinchAction(r.action)) {
            lastPinchReleaseTime = now
        }
        val isPostPinchCooldown = now - lastPinchReleaseTime < 380L

        var effectiveAction = r.action
        if (isPostPinchCooldown && (effectiveAction == GestureMapper.Action.CLICK || effectiveAction == GestureMapper.Action.BACK)) {
            effectiveAction = GestureMapper.Action.MOVE
        }

        when (effectiveAction) {
            GestureMapper.Action.SCROLL_DOWN -> doScroll(down = true, now = now)
            GestureMapper.Action.SCROLL_UP -> doScroll(down = false, now = now)
            GestureMapper.Action.LIKE -> {
                if (lastAction != GestureMapper.Action.LIKE && now - lastLike >= 700L) {
                    val tapX = curX.coerceIn(screenW * 0.15f, screenW * 0.85f)
                    val tapY = curY.coerceIn(screenH * 0.20f, screenH * 0.80f)
                    GestureAccessibilityService.doubleTap(tapX, tapY)
                    overlay.triggerLikeEffect()
                    lastLike = now
                    buzz(55)
                }
            }
            GestureMapper.Action.SWIPE_LEFT -> {
                if (lastAction != GestureMapper.Action.SWIPE_LEFT && now - lastSwipe >= 600L) {
                    GestureAccessibilityService.swipeLeft(screenW, screenH)
                    lastSwipe = now
                    buzz(35)
                }
            }
            GestureMapper.Action.SWIPE_RIGHT -> {
                if (lastAction != GestureMapper.Action.SWIPE_RIGHT && now - lastSwipe >= 600L) {
                    GestureAccessibilityService.swipeRight(screenW, screenH)
                    lastSwipe = now
                    buzz(35)
                }
            }
            GestureMapper.Action.LONG_PRESS -> {
                if (lastAction != GestureMapper.Action.LONG_PRESS) {
                    GestureAccessibilityService.longPress(curX, curY)
                    buzz(45)
                }
            }
            GestureMapper.Action.CLICK -> {
                if (lastAction != GestureMapper.Action.CLICK && now - lastClick >= 600L) {
                    GestureAccessibilityService.tap(curX, curY)
                    overlay.triggerClickEffect()
                    lastClick = now
                    buzz(25)
                }
            }
            GestureMapper.Action.BACK -> {
                if (lastAction != GestureMapper.Action.BACK && now - lastBack >= BACK_COOLDOWN) {
                    GestureAccessibilityService.back()
                    lastBack = now
                    buzz(35)
                }
            }
            else -> {}
        }

        overlay.setAction(effectiveAction)
        lastAction = effectiveAction
    }

    /** Hold the pinch to keep scrolling: fires a swipe every [SCROLL_INTERVAL]. */
    private fun doScroll(down: Boolean, now: Long) {
        val current =
            if (down) GestureMapper.Action.SCROLL_DOWN else GestureMapper.Action.SCROLL_UP
        val first = lastAction != current
        if (!first && now - lastScroll < SCROLL_INTERVAL) return

        val speed = Prefs.getFloat(this, Prefs.KEY_SCROLL_SPEED, 0.48f)
        val cx = screenW / 2f
        val amount = (screenH * speed).coerceIn(screenH * 0.30f, screenH * 0.70f)
        if (down) {
            // Next Reel / TikTok video: snappy upward fling
            val startY = screenH * 0.72f
            val endY = (startY - amount).coerceAtLeast(screenH * 0.15f)
            GestureAccessibilityService.swipe(cx, startY, cx, endY, 190)
        } else {
            // Previous Reel / video: snappy downward fling
            val startY = screenH * 0.28f
            val endY = (startY + amount).coerceAtMost(screenH * 0.85f)
            GestureAccessibilityService.swipe(cx, startY, cx, endY, 190)
        }
        lastScroll = now
        buzz(12)
    }

    private fun moveCursor(nx: Float, ny: Float) {
        val sensitivity = Prefs.getFloat(this, Prefs.KEY_SENSITIVITY, 1.3f)
        val smoothing = Prefs.getFloat(this, Prefs.KEY_SMOOTHING, 0.35f)

        val ex = (0.5f + (nx - 0.5f) * sensitivity).coerceIn(0f, 1f)
        val ey = (0.5f + (ny - 0.5f) * sensitivity).coerceIn(0f, 1f)
        val targetX = ex * screenW
        val targetY = ey * screenH

        if (!hasCursor) {
            curX = targetX
            curY = targetY
            hasCursor = true
        } else {
            val dx = targetX - curX
            val dy = targetY - curY
            val dist = kotlin.math.hypot(dx.toDouble(), dy.toDouble()).toFloat()

            // Micro-jitter deadzone: ignore tremors under 2px
            if (dist < 2.0f) {
                overlay.moveTo(curX, curY)
                return
            }

            // Adaptive smoothing: ultra-smooth when steady, low-latency when moving fast
            val dynamicFactor = if (dist > 50f) {
                (smoothing * 1.4f).coerceAtMost(0.85f)
            } else {
                (smoothing * (dist / 50f).coerceIn(0.45f, 1.0f)).coerceIn(0.08f, 0.75f)
            }

            curX += dx * dynamicFactor
            curY += dy * dynamicFactor
        }
        overlay.moveTo(curX, curY)
    }

    private fun buzz(ms: Long) {
        if (!Prefs.getBool(this, Prefs.KEY_HAPTICS, true)) return
        val v = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION") v.vibrate(ms)
            }
        } catch (_: Exception) {}
    }

    // ---------------------------------------------------------------- lifecycle

    private fun measureScreen() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val wm = getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager
                val b = wm.currentWindowMetrics.bounds
                screenW = b.width().toFloat()
                screenH = b.height().toFloat()
            } else {
                val dm = resources.displayMetrics
                screenW = dm.widthPixels.toFloat()
                screenH = dm.heightPixels.toFloat()
            }
        } catch (e: Exception) {
            Log.e(TAG, "measureScreen failed", e)
        }
    }

    private fun stopEverything() {
        isRunning = false
        try { cameraProvider?.unbindAll() } catch (_: Exception) {}
        helper?.close(); helper = null
        faceHelper?.close(); faceHelper = null
        voiceCommander?.stop(); voiceCommander = null
        if (::overlay.isInitialized) overlay.hide()
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isRunning = false
        try { cameraProvider?.unbindAll() } catch (_: Exception) {}
        helper?.close(); helper = null
        faceHelper?.close(); faceHelper = null
        voiceCommander?.stop(); voiceCommander = null
        if (::overlay.isInitialized) overlay.hide()
        cameraExecutor.shutdown()
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun buildNotification(): Notification {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = getSystemService(NotificationManager::class.java)
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                mgr.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        getString(R.string.notif_channel_name),
                        NotificationManager.IMPORTANCE_LOW
                    )
                )
            }
        }
        val openIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .build()
    }
}
