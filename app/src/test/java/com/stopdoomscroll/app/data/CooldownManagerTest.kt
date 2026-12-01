package com.stopdoomscroll.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class CooldownManagerTest {

    @Before
    fun setUp() {
        CooldownManager.resetForTesting()
    }

    @Test
    fun shouldInterceptReturnsTrueWhenNoCooldownSet() {
        assertTrue(CooldownManager.shouldIntercept("com.instagram.android", nowMs = 1_000L))
    }

    @Test
    fun shouldInterceptReturnsFalseDuringActiveCooldownAndTrueAfterExpiry() {
        val pkg = "com.instagram.android"
        val start = 10_000L
        val duration = 600_000L // 10 minutes

        CooldownManager.setCooldown(pkg, duration, nowMs = start)

        assertFalse(CooldownManager.shouldIntercept(pkg, nowMs = start + 1_000L))
        assertFalse(CooldownManager.shouldIntercept(pkg, nowMs = start + duration))
        assertTrue(CooldownManager.shouldIntercept(pkg, nowMs = start + duration + 1L))
    }

    @Test
    fun overlayLaunchDebouncePreventsRapidDuplicateTriggers() {
        val pkg = "com.google.android.youtube"
        assertTrue(CooldownManager.tryAcquireOverlayLaunch(pkg, nowMs = 5_000L))
        assertFalse(CooldownManager.tryAcquireOverlayLaunch(pkg, nowMs = 5_200L))

        CooldownManager.markOverlayClosed(pkg, dismissedToHome = false, nowMs = 5_300L)
        assertFalse(CooldownManager.tryAcquireOverlayLaunch(pkg, nowMs = 5_400L))
        assertTrue(CooldownManager.tryAcquireOverlayLaunch(pkg, nowMs = 6_600L))
    }
}
