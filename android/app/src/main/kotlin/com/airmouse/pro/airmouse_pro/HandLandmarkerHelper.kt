package com.airmouse.pro.airmouse_pro

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarkerResult

/**
 * Thin wrapper around MediaPipe's HandLandmarker in LIVE_STREAM mode.
 * Frames are pushed in with [detect]; results arrive asynchronously on the
 * MediaPipe worker thread via [onResult].
 */
class HandLandmarkerHelper(
    private val context: Context,
    var onResult: (HandLandmarkerResult, Int, Int) -> Unit,
    var onError: (String) -> Unit
) {
    private var landmarker: HandLandmarker? = null

    companion object {
        private const val TAG = "HandLandmarker"
        private const val MODEL = "hand_landmarker.task"
    }

    // The GPU delegate triggers uncatchable native crashes on many Android GPU
    // drivers, so we run on CPU — stable everywhere and still real-time with the
    // float16 model.
    fun setup() = setupCpu()

    private fun setupCpu() {
        try {
            val base = BaseOptions.builder()
                .setModelAssetPath(MODEL)
                .setDelegate(Delegate.CPU)
                .build()
            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setNumHands(1)
                .setMinHandDetectionConfidence(0.40f)
                .setMinHandPresenceConfidence(0.40f)
                .setMinTrackingConfidence(0.40f)
                .setResultListener { result, input ->
                    onResult(result, input.width, input.height)
                }
                .setErrorListener { e -> onError(e.message ?: "unknown MediaPipe error") }
                .build()
            landmarker = HandLandmarker.createFromOptions(context, options)
            Log.i(TAG, "HandLandmarker ready (CPU)")
        } catch (e: Exception) {
            onError("Failed to initialise HandLandmarker: ${e.message}")
        }
    }

    private var lastTimestamp = 0L

    /** Push one already-upright, already-mirrored RGBA bitmap into the graph. */
    fun detect(bitmap: Bitmap) {
        val lm = landmarker ?: return
        var now = SystemClock.uptimeMillis()
        if (now <= lastTimestamp) {
            now = lastTimestamp + 1L
        }
        lastTimestamp = now
        val mpImage: MPImage = BitmapImageBuilder(bitmap).build()
        try {
            lm.detectAsync(mpImage, now)
        } catch (e: Exception) {
            Log.e(TAG, "detectAsync failed", e)
        }
    }

    fun close() {
        landmarker?.close()
        landmarker = null
    }
}
