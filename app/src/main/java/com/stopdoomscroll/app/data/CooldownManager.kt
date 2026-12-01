package com.stopdoomscroll.app.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory per-package cooldown and foreground-session registry shared between
 * [com.stopdoomscroll.app.service.AppMonitorAccessibilityService],
 * [com.stopdoomscroll.app.ui.PauseOverlayActivity], and [com.stopdoomscroll.app.MainActivity].
 */
object CooldownManager {

    private const val LAUNCH_DEBOUNCE_MS = 1_500L
    private const val CLOSE_TO_HOME_SUPPRESSION_MS = 1_200L

    private val cooldownUntilByPackage = ConcurrentHashMap<String, Long>()
    private val lastOverlayEventMs = ConcurrentHashMap<String, Long>()
    private val overlayLock = Any()

    @Volatile
    private var activeOverlayPackage: String? = null

    @Volatile
    private var lastForegroundPackage: String? = null

    private val _cooldownsFlow = MutableStateFlow<Map<String, Long>>(emptyMap())
    val cooldownsFlow: StateFlow<Map<String, Long>> = _cooldownsFlow.asStateFlow()

    /**
     * Snapshot of packageName -> cooldownUntilEpochMs.
     */
    fun getCooldownMap(): Map<String, Long> = cooldownUntilByPackage.toMap()

    /**
     * Records a real foreground app transition.
     *
     * Returns true ONLY when entering [packageName] from a different app (or fresh session),
     * and false for repeated in-app window changes (such as switching accounts or opening
     * modals/sheets while remaining inside the same app).
     */
    fun recordForegroundApp(packageName: String): Boolean = synchronized(overlayLock) {
        if (lastForegroundPackage == packageName) {
            return false
        }
        lastForegroundPackage = packageName
        true
    }

    /**
     * Resets the tracked foreground session (e.g. when the screen turns off).
     */
    fun clearForegroundSession() = synchronized(overlayLock) {
        lastForegroundPackage = null
    }

    /**
     * Returns true when [nowMs] is strictly past the package's cooldown expiration.
     */
    fun shouldIntercept(
        packageName: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean {
        val cooldownUntilEpochMs = cooldownUntilByPackage[packageName] ?: 0L
        return nowMs > cooldownUntilEpochMs
    }

    /**
     * Grants a session cooldown for [packageName] starting at [nowMs].
     */
    fun setCooldown(
        packageName: String,
        cooldownDurationMs: Long,
        nowMs: Long = System.currentTimeMillis(),
    ) {
        val until = nowMs + cooldownDurationMs.coerceAtLeast(0L)
        cooldownUntilByPackage[packageName] = until
        publishSnapshot()
    }

    fun getRemainingCooldownMs(
        packageName: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Long {
        val until = cooldownUntilByPackage[packageName] ?: 0L
        return (until - nowMs).coerceAtLeast(0L)
    }

    fun clearCooldown(packageName: String) {
        cooldownUntilByPackage.remove(packageName)
        publishSnapshot()
    }

    fun clearAllCooldowns() = synchronized(overlayLock) {
        cooldownUntilByPackage.clear()
        lastForegroundPackage = null
        publishSnapshot()
    }

    /**
     * Guards against duplicate overlay launches from rapid TYPE_WINDOW_STATE_CHANGED bursts.
     */
    fun tryAcquireOverlayLaunch(
        packageName: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Boolean = synchronized(overlayLock) {
        if (activeOverlayPackage == packageName) {
            return false
        }
        val lastEvent = lastOverlayEventMs[packageName] ?: 0L
        if (nowMs - lastEvent < LAUNCH_DEBOUNCE_MS) {
            return false
        }
        lastOverlayEventMs[packageName] = nowMs
        activeOverlayPackage = packageName
        true
    }

    fun markOverlayActive(packageName: String) = synchronized(overlayLock) {
        activeOverlayPackage = packageName
    }

    fun markOverlayClosed(
        packageName: String?,
        dismissedToHome: Boolean = false,
        nowMs: Long = System.currentTimeMillis(),
    ) = synchronized(overlayLock) {
        if (packageName == null || activeOverlayPackage == packageName) {
            activeOverlayPackage = null
        }
        if (packageName != null && dismissedToHome) {
            // Reset foreground session so re-opening the app immediately triggers a pause again,
            // with a short grace period while Android animates back to the Home launcher.
            lastForegroundPackage = null
            lastOverlayEventMs[packageName] = nowMs - (LAUNCH_DEBOUNCE_MS - CLOSE_TO_HOME_SUPPRESSION_MS)
        }
    }

    internal fun resetForTesting() = synchronized(overlayLock) {
        cooldownUntilByPackage.clear()
        lastOverlayEventMs.clear()
        activeOverlayPackage = null
        lastForegroundPackage = null
        publishSnapshot()
    }

    private fun publishSnapshot() {
        _cooldownsFlow.value = cooldownUntilByPackage.toMap()
    }
}
