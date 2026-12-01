package com.stopdoomscroll.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import androidx.core.content.ContextCompat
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

    private var screenOffReceiverRegistered = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                CooldownManager.clearForegroundSession()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val settingsRepository = SettingsRepository(applicationContext)
        serviceScope.launch {
            settingsRepository.monitoredPackagesFlow.collectLatest { packages ->
                monitoredPackages = packages
            }
        }

        if (!screenOffReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                screenOffReceiver,
                IntentFilter(Intent.ACTION_SCREEN_OFF),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            screenOffReceiverRegistered = true
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            return
        }

        val targetPackage = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        // Never intercept our own UI/overlay or treat transient system windows (keyboard, volume,
        // notification shade, autofill/account sheets) as leaving the current app.
        if (targetPackage == packageName || isTransientSystemPackage(targetPackage)) {
            return
        }

        // Only trigger when transitioning into a package from another app — never on internal
        // window changes inside the same app (e.g. switching accounts in Instagram).
        val enteredNewApp = CooldownManager.recordForegroundApp(targetPackage)
        if (!enteredNewApp) {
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
        if (screenOffReceiverRegistered) {
            try {
                unregisterReceiver(screenOffReceiver)
            } catch (_: Exception) {
            }
            screenOffReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun isTransientSystemPackage(pkg: String): Boolean {
        if (pkg in IGNORED_SYSTEM_PACKAGES) return true
        return try {
            val imm = getSystemService(InputMethodManager::class.java)
            imm?.enabledInputMethodList?.any { it.packageName == pkg } == true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val TAG = "AppMonitorService"

        private val IGNORED_SYSTEM_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.samsung.android.biometrics.app.setting",
        )
    }
}
