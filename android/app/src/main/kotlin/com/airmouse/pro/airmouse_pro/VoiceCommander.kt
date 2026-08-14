package com.airmouse.pro.airmouse_pro

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log

/**
 * Intelligent Voice Assistant that listens for Kurdish and English voice commands
 * to control scrolling, likes, screenshots, navigation, and opening apps (TikTok,
 * Instagram, YouTube, WhatsApp, etc.).
 */
class VoiceCommander(
    private val context: Context,
    private val onScroll: (Boolean) -> Unit,
    private val onLike: () -> Unit,
    private val onSwipe: () -> Unit,
    private val onPauseToggle: (Boolean) -> Unit,
    private val onFeedback: (String) -> Unit
) {
    companion object {
        private const val TAG = "AirMouseVoice"
    }

    private var recognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isListening = false
    private var isDestroyed = false
    private var recognitionIntent: Intent? = null

    fun start() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Log.w(TAG, "SpeechRecognizer not available on this device")
            return
        }
        isDestroyed = false
        handler.post {
            setupRecognizer()
            startListeningInternal()
        }
    }

    fun stop() {
        isDestroyed = true
        isListening = false
        handler.removeCallbacksAndMessages(null)
        handler.post {
            try {
                recognizer?.stopListening()
                recognizer?.cancel()
                recognizer?.destroy()
            } catch (_: Exception) {}
            recognizer = null
        }
    }

    private fun setupRecognizer() {
        if (isDestroyed) return
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        isListening = true
                    }

                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}

                    override fun onEndOfSpeech() {
                        isListening = false
                    }

                    override fun onError(error: Int) {
                        isListening = false
                        val delay = when (error) {
                            SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> 700L
                            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> 1500L
                            else -> 1200L
                        }
                        scheduleRestart(delay)
                    }

                    override fun onResults(results: Bundle?) {
                        isListening = false
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            for (text in matches) {
                                if (processCommand(text.lowercase().trim())) break
                            }
                        }
                        scheduleRestart(600L)
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            for (text in matches) {
                                if (processCommand(text.lowercase().trim())) {
                                    try { recognizer?.stopListening() } catch (_: Exception) {}
                                    break
                                }
                            }
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            recognitionIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 2)
            }
        } catch (e: Exception) {
            Log.e(TAG, "setupRecognizer error", e)
        }
    }

    private fun startListeningInternal() {
        if (isDestroyed) return
        val rec = recognizer ?: return
        val intent = recognitionIntent ?: return
        try {
            if (!isListening) {
                rec.startListening(intent)
            }
        } catch (e: Exception) {
            Log.w(TAG, "startListening failed, recreating recognizer", e)
            setupRecognizer()
            scheduleRestart(1000L)
        }
    }

    private fun scheduleRestart(delayMs: Long) {
        if (isDestroyed) return
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            if (!isDestroyed && !isListening) {
                startListeningInternal()
            }
        }, delayMs)
    }

    private fun processCommand(cmd: String): Boolean {
        Log.i(TAG, "Heard voice command: $cmd")

        // 1. App Launching Commands
        when {
            cmd.contains("تیکتۆک") || cmd.contains("تکتۆک") || cmd.contains("tiktok") -> {
                launchApp("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
                onFeedback("تیکتۆک")
                return true
            }
            cmd.contains("ئینستاگرام") || cmd.contains("ئینستا") || cmd.contains("instagram") || cmd.contains("insta") -> {
                launchApp("com.instagram.android")
                onFeedback("ئینستاگرام")
                return true
            }
            cmd.contains("یوتیوب") || cmd.contains("youtube") -> {
                launchApp("com.google.android.youtube")
                onFeedback("یوتیوب")
                return true
            }
            cmd.contains("واتسئاپ") || cmd.contains("واتساب") || cmd.contains("whatsapp") -> {
                launchApp("com.whatsapp")
                onFeedback("واتسئاپ")
                return true
            }
            cmd.contains("فەیسبووک") || cmd.contains("فەیس") || cmd.contains("facebook") -> {
                launchApp("com.facebook.katana")
                onFeedback("فەیسبووک")
                return true
            }
            cmd.contains("تێلیگرام") || cmd.contains("telegram") -> {
                launchApp("org.telegram.messenger")
                onFeedback("تێلیگرام")
                return true
            }
            cmd.contains("کامێرا") || cmd.contains("camera") -> {
                launchCamera()
                onFeedback("کامێرا")
                return true
            }
        }

        // 2. Gesture Actions (TikTok / Reels / Social Media)
        when {
            cmd.contains("خوارەوە") || cmd.contains("دواتر") || cmd.contains("خوارێ") || cmd.contains("next") || cmd.contains("down") -> {
                onScroll(true)
                onFeedback("خوارەوە ⬇️")
                return true
            }
            cmd.contains("سەرەوە") || cmd.contains("پێشتر") || cmd.contains("سەرێ") || cmd.contains("previous") || cmd.contains("up") -> {
                onScroll(false)
                onFeedback("سەرەوە ⬆️")
                return true
            }
            cmd.contains("لایک") || cmd.contains("دڵ") || cmd.contains("like") || cmd.contains("heart") -> {
                onLike()
                onFeedback("لایک ❤️")
                return true
            }
            cmd.contains("سویپ") || cmd.contains("swipe") || cmd.contains("وێنە") -> {
                onSwipe()
                onFeedback("سویپ ↔️")
                return true
            }
        }

        // 3. System Navigation & Control
        when {
            cmd.contains("سەرەکی") || cmd.contains("ماڵەوە") || cmd.contains("home") -> {
                GestureAccessibilityService.home()
                onFeedback("سەرەکی 🏠")
                return true
            }
            cmd.contains("گەڕانەوە") || cmd.contains("دواوە") || cmd.contains("back") -> {
                GestureAccessibilityService.back()
                onFeedback("گەڕانەوە 🔙")
                return true
            }
            cmd.contains("ئاگاداری") || cmd.contains("notifications") -> {
                GestureAccessibilityService.notifications()
                onFeedback("ئاگادارییەکان 🔔")
                return true
            }
            cmd.contains("ڕەسم") || cmd.contains("وێنەی شاشە") || cmd.contains("screenshot") -> {
                GestureAccessibilityService.screenshot()
                onFeedback("وێنەی شاشە 📸")
                return true
            }
            cmd.contains("بوەستە") || cmd.contains("ڕاگرتن") || cmd.contains("pause") || cmd.contains("stop") -> {
                onPauseToggle(true)
                onFeedback("ڕاگیرا ⏸️")
                return true
            }
            cmd.contains("بەردەوام") || cmd.contains("دەستپێبکە") || cmd.contains("resume") || cmd.contains("start") -> {
                onPauseToggle(false)
                onFeedback("دەستیپێکردەوە ▶️")
                return true
            }
        }

        return false
    }

    private fun launchApp(vararg packageNames: String) {
        val pm = context.packageManager
        for (pkg in packageNames) {
            val intent = pm.getLaunchIntentForPackage(pkg)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                return
            }
        }
    }

    private fun launchCamera() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {}
    }
}
