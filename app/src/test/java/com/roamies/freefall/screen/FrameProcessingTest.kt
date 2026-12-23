package com.roamies.freefall.screen

import com.roamies.freefall.feature.screen.FrameDimensions
import com.roamies.freefall.feature.screen.FrameGuard
import com.roamies.freefall.feature.screen.FrameGuardDecision
import com.roamies.freefall.feature.screen.FrameGuardState
import com.roamies.freefall.feature.screen.FrameRing
import com.roamies.freefall.feature.screen.fitSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Ports verified properties from Freefall's `test_demo_coordinates.py`,
 * `test_frame_receive.py`, and `test_frames_held.py`.
 */
class FrameProcessingTest {

    @Test
    fun fitSizePreservesAspectRatioWithinLongEdge() {
        assertEquals(FrameDimensions(1280, 720), fitSize(1920, 1080, 1280))
        assertEquals(FrameDimensions(576, 1280), fitSize(1080, 2400, 1280))
        assertEquals(FrameDimensions(640, 480), fitSize(640, 480, 1280))
        assertEquals(FrameDimensions(0, 0), fitSize(0, 100, 1280))
    }

    @Test
    fun frameRingDeduplicatesHeartbeatsAndEnforcesCapacity() {
        val ring = FrameRing(maxFrames = 2, maxTotalBytes = 200)
        val same = ByteArray(50) { 7 }
        val diff = ByteArray(50) { 9 }

        val f1 = ring.push(1, 10L, 100, 100, same)!!
        val f2 = ring.push(2, 20L, 100, 100, same)!!
        assertTrue(f1.changed)
        assertFalse(f2.changed)
        assertEquals(50, ring.currentBytes)

        // Duplicate sequence number rejected
        assertNull(ring.push(2, 30L, 100, 100, diff))

        val f3 = ring.push(3, 40L, 100, 100, diff)
        assertNotNull(f3)
        assertTrue(f3!!.changed)
        assertEquals(2, ring.size)

        ring.clear()
        assertEquals(0, ring.size)
        assertEquals(0, ring.currentBytes)
    }

    @Test
    fun frameGuardHoldsWithoutConsentOrOnProtectedScreens() {
        assertTrue(FrameGuard.evaluate(FrameGuardState(userConsentActive = false)) is FrameGuardDecision.Hold)
        assertTrue(
            FrameGuard.evaluate(
                FrameGuardState(userConsentActive = true, isPasswordFieldFocused = true)
            ) is FrameGuardDecision.Hold
        )
        assertTrue(
            FrameGuard.evaluate(
                FrameGuardState(userConsentActive = true, isSecureWindowFlagged = true)
            ) is FrameGuardDecision.Hold
        )
        assertTrue(
            FrameGuard.evaluate(
                FrameGuardState(userConsentActive = true, activePackage = "com.x8bit.bitwarden")
            ) is FrameGuardDecision.Hold
        )
        assertEquals(
            FrameGuardDecision.Allow,
            FrameGuard.evaluate(FrameGuardState(userConsentActive = true, activePackage = "com.example.docs"))
        )
    }
}
