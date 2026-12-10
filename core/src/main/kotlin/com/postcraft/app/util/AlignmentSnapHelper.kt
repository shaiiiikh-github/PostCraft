package com.postcraft.app.util

import kotlin.math.abs

data class SnapGuideState(
    val snappedX: Float? = null,
    val snappedY: Float? = null,
    val snappedRotation: Float? = null
)

data class SnapResult(
    val x: Float,
    val y: Float,
    val rotationDegrees: Float,
    val guides: SnapGuideState,
    val shouldTriggerHaptic: Boolean
)

/**
 * Pure-Kotlin alignment & angle snap calculator with hysteresis, matching Instagram Story
 * drag-to-align behavior and single-tick haptic trigger transitions.
 */
object AlignmentSnapHelper {
    val xTargets = floatArrayOf(-0.38f, 0f, 0.38f)
    val yTargets = floatArrayOf(-0.36f, 0f, 0.36f)
    val rotationTargets = floatArrayOf(-180f, -90f, 0f, 90f, 180f)

    private const val POS_ENTER_THRESHOLD = 0.022f
    private const val POS_EXIT_THRESHOLD = 0.032f
    private const val ROT_ENTER_THRESHOLD = 3.5f
    private const val ROT_EXIT_THRESHOLD = 5.5f

    fun snap(
        rawX: Float,
        rawY: Float,
        rawRotationDegrees: Float,
        previousGuides: SnapGuideState,
        checkRotation: Boolean
    ): SnapResult {
        val normRot = normalizeAngle(rawRotationDegrees)
        val (snappedX, outX) = snapAxis(
            raw = rawX,
            targets = xTargets,
            previousSnap = previousGuides.snappedX,
            enterThreshold = POS_ENTER_THRESHOLD,
            exitThreshold = POS_EXIT_THRESHOLD
        )
        val (snappedY, outY) = snapAxis(
            raw = rawY,
            targets = yTargets,
            previousSnap = previousGuides.snappedY,
            enterThreshold = POS_ENTER_THRESHOLD,
            exitThreshold = POS_EXIT_THRESHOLD
        )
        val (snappedRot, outRot) = if (checkRotation) {
            snapAxis(
                raw = normRot,
                targets = rotationTargets,
                previousSnap = previousGuides.snappedRotation,
                enterThreshold = ROT_ENTER_THRESHOLD,
                exitThreshold = ROT_EXIT_THRESHOLD
            )
        } else {
            val keepPrev = previousGuides.snappedRotation
            if (keepPrev != null && abs(normRot - keepPrev) <= ROT_EXIT_THRESHOLD) {
                keepPrev to keepPrev
            } else {
                null to normRot
            }
        }

        val newGuides = SnapGuideState(
            snappedX = snappedX,
            snappedY = snappedY,
            snappedRotation = snappedRot
        )
        val newXSnap = snappedX != null && snappedX != previousGuides.snappedX
        val newYSnap = snappedY != null && snappedY != previousGuides.snappedY
        val newRotSnap = snappedRot != null && snappedRot != previousGuides.snappedRotation

        return SnapResult(
            x = outX,
            y = outY,
            rotationDegrees = outRot,
            guides = newGuides,
            shouldTriggerHaptic = newXSnap || newYSnap || newRotSnap
        )
    }

    fun normalizeAngle(degrees: Float): Float {
        var angle = degrees % 360f
        if (angle > 180f) angle -= 360f
        if (angle < -180f) angle += 360f
        return angle
    }

    private fun snapAxis(
        raw: Float,
        targets: FloatArray,
        previousSnap: Float?,
        enterThreshold: Float,
        exitThreshold: Float
    ): Pair<Float?, Float> {
        if (previousSnap != null && abs(raw - previousSnap) <= exitThreshold) {
            return previousSnap to previousSnap
        }
        var bestTarget: Float? = null
        var bestDist = Float.MAX_VALUE
        for (target in targets) {
            val d = abs(raw - target)
            if (d <= enterThreshold && d < bestDist) {
                bestDist = d
                bestTarget = target
            }
        }
        return if (bestTarget != null) {
            bestTarget to bestTarget
        } else {
            null to raw
        }
    }
}
