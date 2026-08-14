package com.airmouse.pro.airmouse_pro

import android.content.Context

/**
 * Lightweight tuning store shared between the Flutter settings UI and the
 * native tracking pipeline. Values are written from Dart via the MethodChannel
 * and read live by [HandTrackingService] on every frame.
 */
object Prefs {
    private const val FILE = "airmouse_prefs"

    const val KEY_SENSITIVITY = "sensitivity"        // cursor speed multiplier
    const val KEY_SMOOTHING = "smoothing"            // 0..1 low-pass factor
    const val KEY_PINCH = "pinch_threshold"          // click distance threshold
    const val KEY_MIRROR = "mirror"                  // flip X for front camera
    const val KEY_CURSOR_SIZE = "cursor_size"        // dp
    const val KEY_HAPTICS = "haptics"                // vibrate on action
    const val KEY_SCROLL_SPEED = "scroll_speed"      // swipe distance factor
    const val KEY_BATTERY_SAVER = "battery_saver"    // auto low-power frame throttling when idle
    const val KEY_CONTROL_MODE = "control_mode"      // 0 = Hand, 1 = Eye, 2 = Both
    const val KEY_VOICE_CONTROL = "voice_control"    // voice command assistant enabled

    const val MODE_HAND = 0
    const val MODE_EYE = 1
    const val MODE_BOTH = 2

    fun getFloat(ctx: Context, key: String, def: Float): Float =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getFloat(key, def)

    fun getBool(ctx: Context, key: String, def: Boolean): Boolean =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getBoolean(key, def)

    fun getInt(ctx: Context, key: String, def: Int): Int =
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).getInt(key, def)

    fun setFloat(ctx: Context, key: String, value: Float) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putFloat(key, value).apply()
    }

    fun setBool(ctx: Context, key: String, value: Boolean) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(key, value).apply()
    }

    fun setInt(ctx: Context, key: String, value: Int) {
        ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(key, value).apply()
    }
}
