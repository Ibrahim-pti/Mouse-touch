package com.airmouse.pro.airmouse_pro

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.hypot

/**
 * Pure logic that turns one hand's 21 landmarks into a discrete [Action].
 *
 * The cursor follows the INDEX FINGERTIP. The thumb is the "button bus":
 * touching it to a fingertip selects an action.
 *
 *   index fingertip → cursor
 *   thumb + index   → SCROLL_DOWN (Next Reel / TikTok)
 *   thumb + middle  → LIKE  (double-tap → likes posts on TikTok/Instagram)
 *   thumb + ring    → LONG_PRESS
 *   thumb + pinky   → SCROLL_UP (Previous Reel)
 *   open palm       → CLICK (all fingers spread)
 *   closed fist     → BACK
 *
 * Landmark indices (MediaPipe Hands):
 *   0 wrist · thumb 1-4 · index 5-8 · middle 9-12 · ring 13-16 · pinky 17-20
 */
object GestureMapper {

    enum class Action { NONE, MOVE, SCROLL_DOWN, SCROLL_UP, CLICK, LIKE, LONG_PRESS, BACK }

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

        val thumb = lm[4]
        val dIndex = dist(thumb, lm[8])
        val dMiddle = dist(thumb, lm[12])
        val dRing = dist(thumb, lm[16])
        val dPinky = dist(thumb, lm[20])

        val dists = listOf(
            Pair(Action.SCROLL_DOWN, dIndex),
            Pair(Action.LIKE, dMiddle),
            Pair(Action.LONG_PRESS, dRing),
            Pair(Action.SCROLL_UP, dPinky)
        )
        val nearestPair = dists.minByOrNull { it.second } ?: Pair(Action.NONE, 1.0f)
        val nearestDist = nearestPair.second

        // Pinch is valid when the closest fingertip to thumb is within threshold.
        // We ensure generous tolerance for LIKE (thumb+middle) even if index finger is nearby.
        val isPinch = nearestDist < pinchThreshold

        val action = when {
            isPinch -> nearestPair.first
            // Fist: all fingers closed
            extendedCount == 0 -> Action.BACK
            // Open palm: all 4 main fingers extended and no pinch
            extendedCount >= 4 -> Action.CLICK
            // Pointing or neutral hand: smooth cursor move
            else -> Action.MOVE
        }

        return Reading(action, cursorX, cursorY, nearestDist)
    }

    private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float =
        hypot((a.x() - b.x()).toDouble(), (a.y() - b.y()).toDouble()).toFloat()
}

