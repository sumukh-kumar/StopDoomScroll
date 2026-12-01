package com.stopdoomscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import com.stopdoomscroll.app.data.CooldownManager
import com.stopdoomscroll.app.data.SettingsRepository
import com.stopdoomscroll.app.ui.PauseOverlayActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class AppMonitorAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var monitoredPackages: Set<String> = SettingsRepository.DEFAULT_MONITORED_PACKAGES

    override fun onServiceConnected() {
        super.onServiceConnected()
        val settingsRepository = SettingsRepository(applicationContext)
        serviceScope.launch {
            settingsRepository.monitoredPackagesFlow.collectLatest { packages ->
                monitoredPackages = packages
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val targetPackage = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        // Never intercept our own UI or overlay.
        if (targetPackage == packageName) {
            return
        }

        if (targetPackage !in monitoredPackages) {
            return
        }

        val nowMs = System.currentTimeMillis()
        if (!CooldownManager.shouldIntercept(targetPackage, nowMs)) {
            return
        }

        if (!CooldownManager.tryAcquireOverlayLaunch(targetPackage, nowMs)) {
            return
        }

        val overlayIntent = Intent(this, PauseOverlayActivity::class.java).apply {
            putExtra(PauseOverlayActivity.EXTRA_TARGET_PACKAGE, targetPackage)
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
        }

        try {
            startActivity(overlayIntent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch PauseOverlayActivity for $targetPackage", e)
            CooldownManager.markOverlayClosed(targetPackage, dismissedToHome = false, nowMs = nowMs)
        }
    }

    override fun onInterrupt() {
        // No ongoing speech or feedback to interrupt.
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppMonitorService"
    }
}
