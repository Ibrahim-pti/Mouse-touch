package com.airmouse.pro.airmouse_pro

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.TextUtils
import androidx.annotation.NonNull
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private val channel = "com.airmouse.pro/control"

    override fun configureFlutterEngine(@NonNull flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channel)
            .setMethodCallHandler { call, result ->
                when (call.method) {
                    "status" -> result.success(statusMap())

                    "requestCamera" -> {
                        ActivityCompat.requestPermissions(
                            this,
                            arrayOf(android.Manifest.permission.CAMERA),
                            101
                        )
                        result.success(null)
                    }

                    "requestMicrophone" -> {
                        ActivityCompat.requestPermissions(
                            this,
                            arrayOf(android.Manifest.permission.RECORD_AUDIO),
                            103
                        )
                        result.success(null)
                    }

                    "requestNotifications" -> {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            ActivityCompat.requestPermissions(
                                this,
                                arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                                102
                            )
                        }
                        result.success(null)
                    }

                    "openOverlaySettings" -> {
                        startActivity(
                            Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:$packageName")
                            )
                        )
                        result.success(null)
                    }

                    "openAccessibilitySettings" -> {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        result.success(null)
                    }

                    "startTracking" -> {
                        val intent = Intent(this, HandTrackingService::class.java)
                            .setAction(HandTrackingService.ACTION_START)
                        ContextCompat.startForegroundService(this, intent)
                        result.success(true)
                    }

                    "stopTracking" -> {
                        val intent = Intent(this, HandTrackingService::class.java)
                            .setAction(HandTrackingService.ACTION_STOP)
                        startService(intent)
                        result.success(true)
                    }

                    "setPref" -> {
                        val key = call.argument<String>("key")!!
                        when (val value = call.argument<Any>("value")) {
                            is Boolean -> Prefs.setBool(this, key, value)
                            is Double -> Prefs.setFloat(this, key, value.toFloat())
                            is Int -> {
                                if (key == Prefs.KEY_CONTROL_MODE) {
                                    Prefs.setInt(this, key, value)
                                } else {
                                    Prefs.setFloat(this, key, value.toFloat())
                                }
                            }
                        }
                        result.success(true)
                    }

                    "getPrefs" -> result.success(prefsMap())

                    else -> result.notImplemented()
                }
            }
    }

    private fun statusMap(): Map<String, Any> = mapOf(
        "camera" to (ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.CAMERA
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED),
        "microphone" to (ContextCompat.checkSelfPermission(
            this, android.Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED),
        "overlay" to Settings.canDrawOverlays(this),
        "accessibility" to (GestureAccessibilityService.isConnected || isAccessibilityEnabled()),
        "notifications" to notificationsAllowed(),
        "running" to HandTrackingService.isRunning
    )

    private fun prefsMap(): Map<String, Any> = mapOf(
        Prefs.KEY_SENSITIVITY to Prefs.getFloat(this, Prefs.KEY_SENSITIVITY, 1.3f),
        Prefs.KEY_SMOOTHING to Prefs.getFloat(this, Prefs.KEY_SMOOTHING, 0.35f),
        Prefs.KEY_PINCH to Prefs.getFloat(this, Prefs.KEY_PINCH, 0.065f),
        Prefs.KEY_CURSOR_SIZE to Prefs.getFloat(this, Prefs.KEY_CURSOR_SIZE, 30f),
        Prefs.KEY_SCROLL_SPEED to Prefs.getFloat(this, Prefs.KEY_SCROLL_SPEED, 0.48f),
        Prefs.KEY_MIRROR to Prefs.getBool(this, Prefs.KEY_MIRROR, true),
        Prefs.KEY_HAPTICS to Prefs.getBool(this, Prefs.KEY_HAPTICS, true),
        Prefs.KEY_BATTERY_SAVER to Prefs.getBool(this, Prefs.KEY_BATTERY_SAVER, true),
        Prefs.KEY_CONTROL_MODE to Prefs.getInt(this, Prefs.KEY_CONTROL_MODE, Prefs.MODE_BOTH),
        Prefs.KEY_VOICE_CONTROL to Prefs.getBool(this, Prefs.KEY_VOICE_CONTROL, false)
    )

    private fun notificationsAllowed(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        else true

    private fun isAccessibilityEnabled(): Boolean {
        val expected = "$packageName/$packageName.GestureAccessibilityService"
        val enabled = try {
            Settings.Secure.getString(
                contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        } catch (e: Exception) {
            null
        } ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }
}
