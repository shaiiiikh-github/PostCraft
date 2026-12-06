package com.postcraft.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlignmentSnapHelperTest {

    @Test
    fun `snaps to center X and Y within threshold and triggers haptic once`() {
        val initial = AlignmentSnapHelper.snap(
            rawX = 0.015f,
            rawY = -0.01f,
            rawRotationDegrees = 0f,
            previousGuides = SnapGuideState(),
            checkRotation = false
        )
        assertEquals(0f, initial.x, 0.0001f)
        assertEquals(0f, initial.y, 0.0001f)
        assertEquals(0f, initial.guides.snappedX!!, 0.0001f)
        assertEquals(0f, initial.guides.snappedY!!, 0.0001f)
        assertTrue(initial.shouldTriggerHaptic)

        // Holding steady on the snapped guides must NOT re-trigger haptic
        val held = AlignmentSnapHelper.snap(
            rawX = 0.012f,
            rawY = -0.008f,
            rawRotationDegrees = 0f,
            previousGuides = initial.guides,
            checkRotation = false
        )
        assertFalse(held.shouldTriggerHaptic)
    }

    @Test
    fun `hysteresis keeps snap until dragging past exit threshold`() {
        val snapped = SnapGuideState(snappedX = 0f, snappedY = null)
        val insideExit = AlignmentSnapHelper.snap(
            rawX = 0.028f,
            rawY = 0.15f,
            rawRotationDegrees = 0f,
            previousGuides = snapped,
            checkRotation = false
        )
        assertEquals(0f, insideExit.x, 0.0001f)

        val outsideExit = AlignmentSnapHelper.snap(
            rawX = 0.04f,
            rawY = 0.15f,
            rawRotationDegrees = 0f,
            previousGuides = snapped,
            checkRotation = false
        )
        assertNull(outsideExit.guides.snappedX)
        assertEquals(0.04f, outsideExit.x, 0.0001f)
    }

    @Test
    fun `rotation snaps to 0 and 90 degrees with haptic transition`() {
        val snapZero = AlignmentSnapHelper.snap(
            rawX = 0.2f,
            rawY = 0.2f,
            rawRotationDegrees = 2.4f,
            previousGuides = SnapGuideState(),
            checkRotation = true
        )
        assertEquals(0f, snapZero.rotationDegrees, 0.0001f)
        assertTrue(snapZero.shouldTriggerHaptic)

        val snapNinety = AlignmentSnapHelper.snap(
            rawX = 0.2f,
            rawY = 0.2f,
            rawRotationDegrees = 88.2f,
            previousGuides = SnapGuideState(),
            checkRotation = true
        )
        assertEquals(90f, snapNinety.rotationDegrees, 0.0001f)
        assertTrue(snapNinety.shouldTriggerHaptic)
    }
}
