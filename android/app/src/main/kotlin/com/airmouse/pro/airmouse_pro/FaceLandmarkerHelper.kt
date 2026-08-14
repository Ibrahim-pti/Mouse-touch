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
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult

/**
 * MediaPipe FaceLandmarker wrapper in LIVE_STREAM mode with face blendshapes
 * enabled to extract precise left/right eye blink and wink scores (0.0 to 1.0).
 */
class FaceLandmarkerHelper(
    private val context: Context,
    var onResult: (FaceLandmarkerResult, Int, Int) -> Unit,
    var onError: (String) -> Unit
) {
    private var landmarker: FaceLandmarker? = null

    companion object {
        private const val TAG = "FaceLandmarker"
        private const val MODEL = "face_landmarker.task"
    }

    fun setup() {
        try {
            val base = BaseOptions.builder()
                .setModelAssetPath(MODEL)
                .setDelegate(Delegate.CPU)
                .build()
            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(base)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setOutputFaceBlendshapes(true)
                .setNumFaces(1)
                .setMinFaceDetectionConfidence(0.40f)
                .setMinFacePresenceConfidence(0.40f)
                .setMinTrackingConfidence(0.40f)
                .setResultListener { result, input ->
                    onResult(result, input.width, input.height)
                }
                .setErrorListener { e -> onError(e.message ?: "FaceLandmarker error") }
                .build()
            landmarker = FaceLandmarker.createFromOptions(context, options)
            Log.i(TAG, "FaceLandmarker ready (CPU)")
        } catch (e: Exception) {
            onError("Failed to initialise FaceLandmarker: ${e.message}")
        }
    }

    private var lastTimestamp = 0L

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
