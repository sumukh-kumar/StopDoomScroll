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

    @Test
    fun recordForegroundAppIgnoresSameAppEventsUntilLeavingApp() {
        val instagram = "com.instagram.android"
        val launcher = "com.google.android.apps.nexuslauncher"

        // Opening Instagram for the first time is a new app entry
        assertTrue(CooldownManager.recordForegroundApp(instagram))

        // Switching accounts or opening sheets inside Instagram stays in the same app
        assertFalse(CooldownManager.recordForegroundApp(instagram))

        // Leaving to launcher and coming back triggers a new app entry
        assertTrue(CooldownManager.recordForegroundApp(launcher))
        assertTrue(CooldownManager.recordForegroundApp(instagram))
    }

    @Test
    fun closingToHomeResetsForegroundSessionSoReopenTriggersImmediately() {
        val instagram = "com.instagram.android"

        assertTrue(CooldownManager.recordForegroundApp(instagram))
        CooldownManager.markOverlayClosed(instagram, dismissedToHome = true, nowMs = 1_000L)

        assertTrue(CooldownManager.recordForegroundApp(instagram))
    }
}
