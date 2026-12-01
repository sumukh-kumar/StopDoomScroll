package com.stopdoomscroll.app.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?,
    val isInstalled: Boolean,
)

object InstalledAppsLoader {

    private val KNOWN_LABELS = mapOf(
        "com.instagram.android" to "Instagram",
        "com.google.android.youtube" to "YouTube",
        "com.reddit.frontpage" to "Reddit",
        "com.zhiliaoapp.musically" to "TikTok",
    )

    suspend fun loadLaunchableApps(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPackage = context.packageName
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        val byPackage = LinkedHashMap<String, AppEntry>()

        for (info in resolveInfos) {
            val pkg = info.activityInfo?.packageName ?: continue
            if (pkg == selfPackage || byPackage.containsKey(pkg)) continue

            val label = try {
                info.loadLabel(pm).toString().ifBlank { pkg }
            } catch (_: Exception) {
                pkg
            }

            val icon = try {
                info.loadIcon(pm).toBitmap(width = 96, height = 96).asImageBitmap()
            } catch (_: Exception) {
                null
            }

            byPackage[pkg] = AppEntry(
                packageName = pkg,
                label = label,
                icon = icon,
                isInstalled = true,
            )
        }

        byPackage.values.sortedBy { it.label.lowercase() }
    }

    fun fallbackEntryForUninstalled(packageName: String): AppEntry {
        val label = KNOWN_LABELS[packageName] ?: packageName.substringAfterLast('.')
            .replaceFirstChar { it.uppercase() }
            .ifBlank { packageName }
        return AppEntry(
            packageName = packageName,
            label = label,
            icon = null,
            isInstalled = false,
        )
    }
}
