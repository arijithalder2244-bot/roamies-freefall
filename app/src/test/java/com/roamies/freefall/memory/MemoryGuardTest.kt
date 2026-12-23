package com.roamies.freefall.memory

import com.roamies.freefall.feature.memory.MemoryContentGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryGuardTest {

    @Test
    fun detectsAndBlocksSecretCredentials() {
        assertTrue(MemoryContentGuard.looksLikeSecret("my key is sk-abcdefghijklmnop12345"))
        assertTrue(MemoryContentGuard.looksLikeSecret("AIzaSyAbCdEfGhIjKlMnOpQrStUv"))
        assertTrue(MemoryContentGuard.looksLikeSecret("password=supersecret"))
        assertTrue(MemoryContentGuard.looksLikeSecret("Authorization: Bearer abcdef1234567890"))
    }

    @Test
    fun allowsNormalUserFacts() {
        assertFalse(MemoryContentGuard.looksLikeSecret("Prefer concise bullet summaries."))
        assertFalse(MemoryContentGuard.looksLikeSecret("Working on Roamies Freefall Android app."))
    }
}
