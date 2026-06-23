package com.airmouse.pro.airmouse_pro

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.hypot

/**
 * Pure logic that turns one hand's 21 landmarks into a discrete [Action].
 *
 * The cursor follows the PALM CENTRE, so the user just moves their whole hand
 * relaxed (no need to keep the index finger pointing). The thumb is the
 * "button bus": touching it to a fingertip selects an action.
 *
 *   move whole hand → cursor
 *   thumb + index   → SCROLL_DOWN
 *   thumb + middle  → LIKE  (double-tap)
 *   thumb + ring    → LONG_PRESS
 *   thumb + pinky   → SCROLL_UP
 *   open palm       → CLICK  (all fingers spread)
 *   closed fist     → BACK
 *
 * Landmark indices (MediaPipe Hands):
 *   0 wrist · thumb 1-4 · index 5-8 · middle 9-12 · ring 13-16 · pinky 17-20
 */
object GestureMapper {

    enum class Action { NONE, MOVE, SCROLL_DOWN, SCROLL_UP, CLICK, LIKE, LONG_PRESS, BACK }

    data class Reading(
        val action: Action,
        /** Palm-centre position, normalised 0..1 in the upright image. */
        val cursorX: Float,
        val cursorY: Float,
    )

    fun analyse(lm: List<NormalizedLandmark>, pinchThreshold: Float): Reading {
        if (lm.size < 21) return Reading(Action.NONE, 0.5f, 0.5f)

        val wrist = lm[0]
        fun extended(tip: Int, pip: Int): Boolean =
            dist(wrist, lm[tip]) > dist(wrist, lm[pip]) * 1.12f

        val extendedCount = listOf(
            extended(8, 6), extended(12, 10), extended(16, 14), extended(20, 18)
        ).count { it }

        // Palm centroid: wrist + the four finger knuckles. Stable while fingers move.
        val cursorX = (lm[0].x() + lm[5].x() + lm[9].x() + lm[13].x() + lm[17].x()) / 5f
        val cursorY = (lm[0].y() + lm[5].y() + lm[9].y() + lm[13].y() + lm[17].y()) / 5f

        val thumb = lm[4]
        val dIndex = dist(thumb, lm[8])
        val dMiddle = dist(thumb, lm[12])
        val dRing = dist(thumb, lm[16])
        val dPinky = dist(thumb, lm[20])

        val dists = listOf(dIndex, dMiddle, dRing, dPinky)
        val nearest = dists.min()
        val second = dists.sorted()[1]

        // A deliberate pinch: one fingertip is clearly the closest to the thumb.
        val isPinch = nearest < pinchThreshold && second >= nearest * 1.8f

        val action = when {
            isPinch && nearest == dIndex -> Action.SCROLL_DOWN
            isPinch && nearest == dMiddle -> Action.LIKE
            isPinch && nearest == dRing -> Action.LONG_PRESS
            isPinch && nearest == dPinky -> Action.SCROLL_UP
            extendedCount == 0 -> Action.BACK
            // Open palm (all four fingers spread, no pinch) → click.
            extendedCount >= 4 -> Action.CLICK
            else -> Action.MOVE
        }

        return Reading(action, cursorX, cursorY)
    }

    private fun dist(a: NormalizedLandmark, b: NormalizedLandmark): Float =
        hypot((a.x() - b.x()).toDouble(), (a.y() - b.y()).toDouble()).toFloat()
}
