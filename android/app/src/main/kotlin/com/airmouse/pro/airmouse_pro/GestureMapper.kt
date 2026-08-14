package com.airmouse.pro.airmouse_pro

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.hypot
import kotlin.math.min

/**
 * Pure logic that turns one hand's 21 landmarks into a discrete [Action].
 *
 * Hand-scale invariant: all pinch distances are normalized relative to palm size
 * (distance from wrist to middle finger base), ensuring rock-solid detection at
 * any distance from the camera.
 *
 *   index fingertip → cursor
 *   thumb + index   → SCROLL_DOWN (Next Reel / TikTok video)
 *   thumb + middle  → LIKE ❤️ (double-tap → likes posts on TikTok/Instagram)
 *   thumb + ring    → LONG_PRESS
 *   thumb + pinky   → SCROLL_UP (Previous Reel / video)
 *   open palm       → CLICK
 *   closed fist     → BACK
 *
 * Landmark indices (MediaPipe Hands):
 *   0 wrist · thumb 1-4 · index 5-8 · middle 9-12 · ring 13-16 · pinky 17-20
 */
object GestureMapper {

    enum class Action { NONE, MOVE, SCROLL_DOWN, SCROLL_UP, CLICK, LIKE, LONG_PRESS, SWIPE_LEFT, SWIPE_RIGHT, BACK }

    data class Reading(
        val action: Action,
        /** Index-fingertip position, normalised 0..1 in the upright image. */
        val cursorX: Float,
        val cursorY: Float,
        val pinchDistance: Float = 1.0f
    )

    fun analyse(lm: List<NormalizedLandmark>, pinchThreshold: Float): Reading {
        if (lm.size < 21) return Reading(Action.NONE, 0.5f, 0.5f)

        val wrist = lm[0]
        val middleMcp = lm[9]
        // Palm size reference (wrist to middle MCP) makes detection invariant to camera distance
        val palmSize = dist(wrist, middleMcp).coerceIn(0.12f, 0.60f)

        // Scale the pinch threshold with the hand size (default factor ~0.38 of palm size)
        val sensitivityFactor = (pinchThreshold / 0.065f).coerceIn(0.6f, 2.0f)
        val effectiveThreshold = palmSize * 0.38f * sensitivityFactor

        fun extended(tip: Int, pip: Int): Boolean =
            dist(wrist, lm[tip]) > dist(wrist, lm[pip]) * 1.10f

        val isIndexExtended = extended(8, 6)
        val isMiddleExtended = extended(12, 10)
        val isRingExtended = extended(16, 14)
        val isPinkyExtended = extended(20, 18)

        val extendedCount = listOf(
            isIndexExtended, isMiddleExtended, isRingExtended, isPinkyExtended
        ).count { it }

        // Cursor position is driven by index fingertip
        val cursorX = lm[8].x()
        val cursorY = lm[8].y()

        val thumbTip = lm[4]
        val thumbIp = lm[3]

        // Multi-point proximity checks (finger tip OR upper joint touching thumb tip OR thumb joint)
        val dIndex = min(dist(thumbTip, lm[8]), dist(thumbTip, lm[7]))
        val dMiddle = minOf(
            dist(thumbTip, lm[12]),
            dist(thumbTip, lm[11]),
            dist(thumbIp, lm[12])
        )
        val dRing = min(dist(thumbTip, lm[16]), dist(thumbTip, lm[15]))
        val dPinky = min(dist(thumbTip, lm[20]), dist(thumbTip, lm[19]))

        // Check specifically for LIKE: thumb contacting middle finger
        val isMiddlePinch = dMiddle < effectiveThreshold && dMiddle < dRing && dMiddle < dPinky &&
            (dMiddle <= dIndex * 1.20f || !isMiddleExtended)

        // Check for Index Pinch (Scroll Down)
        val isIndexPinch = dIndex < effectiveThreshold && dIndex < dRing && dIndex < dPinky && !isMiddlePinch

        // Check for Pinky Pinch (Scroll Up)
        val isPinkyPinch = dPinky < effectiveThreshold && dPinky < dIndex && dPinky < dMiddle

        // Check for Ring Pinch (Horizontal Swipe Left / Next Photo)
        val isRingPinch = dRing < effectiveThreshold && dRing < dIndex && dRing < dPinky && !isMiddlePinch

        val action = when {
            isMiddlePinch -> Action.LIKE
            isIndexPinch -> Action.SCROLL_DOWN
            isPinkyPinch -> Action.SCROLL_UP
            isRingPinch -> Action.SWIPE_LEFT
            // Closed fist
            extendedCount == 0 -> Action.BACK
            // Open palm (all fingers spread out, no pinch)
            extendedCount >= 4 -> Action.CLICK
            // Default smooth pointer movement
            else -> Action.MOVE
        }

        val nearestDist = minOf(dIndex, dMiddle, dRing, dPinky)
        return Reading(action, cursorX, cursorY, nearestDist)
    }

    private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float =
        hypot((a.x() - b.x()).toDouble(), (a.y() - b.y()).toDouble()).toFloat()
}


