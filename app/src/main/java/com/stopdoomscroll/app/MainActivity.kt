package com.stopdoomscroll.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stopdoomscroll.app.data.CooldownManager
import com.stopdoomscroll.app.data.SettingsRepository
import com.stopdoomscroll.app.data.UserSettings
import com.stopdoomscroll.app.ui.theme.CalmBackground
import com.stopdoomscroll.app.ui.theme.CalmOutline
import com.stopdoomscroll.app.ui.theme.CalmPrimary
import com.stopdoomscroll.app.ui.theme.CalmSuccess
import com.stopdoomscroll.app.ui.theme.CalmSurface
import com.stopdoomscroll.app.ui.theme.CalmSurfaceVariant
import com.stopdoomscroll.app.ui.theme.CalmTextPrimary
import com.stopdoomscroll.app.ui.theme.CalmTextSecondary
import com.stopdoomscroll.app.ui.theme.CalmWarning
import com.stopdoomscroll.app.ui.theme.StopDoomscrollTheme
import com.stopdoomscroll.app.util.AppEntry
import com.stopdoomscroll.app.util.InstalledAppsLoader
import com.stopdoomscroll.app.util.PermissionUtils
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val settingsRepository = SettingsRepository(applicationContext)

        setContent {
            StopDoomscrollTheme {
                MainConfigurationScreen(settingsRepository = settingsRepository)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainConfigurationScreen(
    settingsRepository: SettingsRepository,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
        initialValue = UserSettings()
    )
    val cooldowns by CooldownManager.cooldownsFlow.collectAsStateWithLifecycle()

    var isAccessibilityEnabled by remember {
        mutableStateOf(PermissionUtils.isAccessibilityServiceEnabled(context))
    }
    var isOverlayEnabled by remember {
        mutableStateOf(PermissionUtils.canDrawOverlays(context))
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isAccessibilityEnabled = PermissionUtils.isAccessibilityServiceEnabled(context)
        isOverlayEnabled = PermissionUtils.canDrawOverlays(context)
    }

    var installedApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    var isLoadingApps by remember { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var showAddPackageDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isLoadingApps = true
        installedApps = InstalledAppsLoader.loadLaunchableApps(context)
        isLoadingApps = false
    }

    val combinedApps = remember(installedApps, settings.monitoredPackages, searchQuery) {
        val installedPkgSet = installedApps.mapTo(HashSet()) { it.packageName }
        val uninstalledMonitored = settings.monitoredPackages
            .filter { it !in installedPkgSet }
            .map { InstalledAppsLoader.fallbackEntryForUninstalled(it) }

        val allApps = installedApps + uninstalledMonitored
        val query = searchQuery.trim().lowercase()

        val filtered = if (query.isEmpty()) {
            allApps
        } else {
            allApps.filter { app ->
                app.label.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
            }
        }

        filtered.sortedWith(
            compareByDescending<AppEntry> { it.packageName in settings.monitoredPackages }
                .thenByDescending { it.isInstalled }
                .thenBy { it.label.lowercase() }
        )
    }

    val nowMs = System.currentTimeMillis()
    val hasActiveCooldowns = cooldowns.values.any { it > nowMs }

    Scaffold(
        containerColor = CalmBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = CalmTextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.main_subtitle),
                            style = MaterialTheme.typography.labelMedium,
                            color = CalmTextSecondary,
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showAddPackageDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.main_add_package_cd),
                            tint = CalmPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CalmBackground,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "section_permissions") {
                SectionHeader(title = stringResource(R.string.main_permissions_header))
            }

            item(key = "card_accessibility") {
                PermissionStatusCard(
                    icon = Icons.Rounded.AccessibilityNew,
                    title = stringResource(R.string.perm_accessibility_title),
                    description = stringResource(R.string.perm_accessibility_desc),
                    isGranted = isAccessibilityEnabled,
                    actionLabel = if (isAccessibilityEnabled) {
                        stringResource(R.string.perm_action_manage)
                    } else {
                        stringResource(R.string.perm_action_enable)
                    },
                    onActionClick = { PermissionUtils.openAccessibilitySettings(context) },
                )
            }

            item(key = "card_overlay") {
                PermissionStatusCard(
                    icon = Icons.Rounded.Layers,
                    title = stringResource(R.string.perm_overlay_title),
                    description = stringResource(R.string.perm_overlay_desc),
                    isGranted = isOverlayEnabled,
                    actionLabel = if (isOverlayEnabled) {
                        stringResource(R.string.perm_action_manage)
                    } else {
                        stringResource(R.string.perm_action_enable)
                    },
                    onActionClick = { PermissionUtils.openOverlayPermissionSettings(context) },
                )
            }

            item(key = "section_timing") {
                Spacer(modifier = Modifier.height(4.dp))
                SectionHeader(title = stringResource(R.string.main_timing_header))
            }

            item(key = "card_timing") {
                TimingSettingsCard(
                    pauseDurationSeconds = settings.pauseDurationSeconds,
                    cooldownMinutes = settings.cooldownMinutes,
                    hasActiveCooldowns = hasActiveCooldowns,
                    onPauseDurationChange = { seconds ->
                        coroutineScope.launch {
                            settingsRepository.setPauseDurationSeconds(seconds)
                        }
                    },
                    onCooldownMinutesChange = { minutes ->
                        coroutineScope.launch {
                            settingsRepository.setCooldownMinutes(minutes)
                        }
                    },
                    onResetCooldowns = { CooldownManager.clearAllCooldowns() },
                )
            }

            item(key = "section_apps") {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SectionHeader(
                        title = stringResource(
                            R.string.main_apps_header,
                            settings.monitoredPackages.size,
                        )
                    )
                    TextButton(onClick = { showAddPackageDialog = true }) {
                        Text(
                            text = stringResource(R.string.main_add_custom),
                            color = CalmPrimary,
                        )
                    }
                }
            }

            item(key = "search_bar") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(
                            text = stringResource(R.string.main_search_placeholder),
                            color = CalmTextSecondary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = CalmTextSecondary,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.main_clear_search_cd),
                                    tint = CalmTextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
            }

            if (isLoadingApps) {
                item(key = "loading_apps") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = CalmPrimary)
                    }
                }
            } else if (combinedApps.isEmpty()) {
                item(key = "empty_apps") {
                    Text(
                        text = stringResource(R.string.main_no_matching_apps),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CalmTextSecondary,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            } else {
                items(
                    items = combinedApps,
                    key = { it.packageName },
                ) { app ->
                    val isEnabled = app.packageName in settings.monitoredPackages
                    val remainingCooldownMs = CooldownManager.getRemainingCooldownMs(
                        packageName = app.packageName,
                        nowMs = nowMs,
                    )
                    AppToggleRow(
                        app = app,
                        isEnabled = isEnabled,
                        remainingCooldownMs = remainingCooldownMs,
                        onToggle = { enabled ->
                            coroutineScope.launch {
                                settingsRepository.setPackageEnabled(app.packageName, enabled)
                            }
                        },
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAddPackageDialog) {
        AddPackageDialog(
            onDismiss = { showAddPackageDialog = false },
            onAdd = { packageName ->
                coroutineScope.launch {
                    settingsRepository.addPackage(packageName)
                }
                showAddPackageDialog = false
            },
        )
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = CalmTextPrimary,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun PermissionStatusCard(
    icon: ImageVector,
    title: String,
    description: String,
    isGranted: Boolean,
    actionLabel: String,
    onActionClick: () -> Unit,
) {
    val badgeColor = if (isGranted) CalmSuccess else CalmWarning
    val badgeIcon = if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber
    val badgeText = if (isGranted) {
        stringResource(R.string.perm_status_active)
    } else {
        stringResource(R.string.perm_status_required)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CalmSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CalmSurfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = CalmPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CalmTextPrimary,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeColor.copy(alpha = 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeColor,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = badgeColor,
                        )
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = CalmTextSecondary,
            )

            FilledTonalButton(
                onClick = onActionClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
private fun TimingSettingsCard(
    pauseDurationSeconds: Int,
    cooldownMinutes: Int,
    hasActiveCooldowns: Boolean,
    onPauseDurationChange: (Int) -> Unit,
    onCooldownMinutesChange: (Int) -> Unit,
    onResetCooldowns: () -> Unit,
) {
    var pauseSliderValue by remember(pauseDurationSeconds) {
        mutableFloatStateOf(pauseDurationSeconds.toFloat())
    }
    var cooldownSliderValue by remember(cooldownMinutes) {
        mutableFloatStateOf(cooldownMinutes.toFloat())
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CalmSurface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Pause duration control (3-15s)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.setting_pause_duration),
                    style = MaterialTheme.typography.titleMedium,
                    color = CalmTextPrimary,
                )
                Text(
                    text = stringResource(R.string.setting_seconds_value, pauseSliderValue.roundToInt()),
                    style = MaterialTheme.typography.titleMedium,
                    color = CalmPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Slider(
                value = pauseSliderValue,
                onValueChange = { pauseSliderValue = it },
                onValueChangeFinished = { onPauseDurationChange(pauseSliderValue.roundToInt()) },
                valueRange = SettingsRepository.MIN_PAUSE_DURATION_SECONDS.toFloat()..
                    SettingsRepository.MAX_PAUSE_DURATION_SECONDS.toFloat(),
                steps = SettingsRepository.MAX_PAUSE_DURATION_SECONDS -
                    SettingsRepository.MIN_PAUSE_DURATION_SECONDS - 1,
                colors = SliderDefaults.colors(
                    thumbColor = CalmPrimary,
                    activeTrackColor = CalmPrimary,
                    inactiveTrackColor = CalmOutline,
                ),
            )

            HorizontalDivider(color = CalmOutline.copy(alpha = 0.5f))

            // Session cooldown control (1-60m)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.setting_session_cooldown),
                    style = MaterialTheme.typography.titleMedium,
                    color = CalmTextPrimary,
                )
                Text(
                    text = stringResource(R.string.setting_minutes_value, cooldownSliderValue.roundToInt()),
                    style = MaterialTheme.typography.titleMedium,
                    color = CalmPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Slider(
                value = cooldownSliderValue,
                onValueChange = { cooldownSliderValue = it },
                onValueChangeFinished = { onCooldownMinutesChange(cooldownSliderValue.roundToInt()) },
                valueRange = SettingsRepository.MIN_COOLDOWN_MINUTES.toFloat()..
                    SettingsRepository.MAX_COOLDOWN_MINUTES.toFloat(),
                colors = SliderDefaults.colors(
                    thumbColor = CalmPrimary,
                    activeTrackColor = CalmPrimary,
                    inactiveTrackColor = CalmOutline,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 10, 15, 30).forEach { preset ->
                    FilterChip(
                        selected = cooldownMinutes == preset,
                        onClick = {
                            cooldownSliderValue = preset.toFloat()
                            onCooldownMinutesChange(preset)
                        },
                        label = { Text(text = "${preset}m") },
                    )
                }
            }

            if (hasActiveCooldowns) {
                HorizontalDivider(color = CalmOutline.copy(alpha = 0.5f))
                TextButton(
                    onClick = onResetCooldowns,
                    modifier = Modifier.align(Alignment.End),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = CalmPrimary,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.setting_reset_cooldowns),
                        color = CalmPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppToggleRow(
    app: AppEntry,
    isEnabled: Boolean,
    remainingCooldownMs: Long,
    onToggle: (Boolean) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isEnabled) CalmSurfaceVariant else CalmSurface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CalmOutline.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Android,
                        contentDescription = null,
                        tint = CalmTextSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = CalmTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!app.isInstalled) {
                        Text(
                            text = stringResource(R.string.app_not_installed_tag),
                            style = MaterialTheme.typography.labelMedium,
                            color = CalmTextSecondary,
                        )
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelMedium,
                    color = CalmTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (remainingCooldownMs > 0L) {
                    val remainingMin = ceil(remainingCooldownMs / 60_000.0).toInt().coerceAtLeast(1)
                    Text(
                        text = stringResource(R.string.app_cooldown_active, remainingMin),
                        style = MaterialTheme.typography.labelMedium,
                        color = CalmSuccess,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Switch(
                checked = isEnabled,
                onCheckedChange = onToggle,
            )
        }
    }
}

@Composable
private fun AddPackageDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var packageInput by rememberSaveable { mutableStateOf("") }
    val trimmed = packageInput.trim()
    val isValid = trimmed.contains('.') && !trimmed.contains(' ') && trimmed.length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalmSurface,
        title = {
            Text(
                text = stringResource(R.string.dialog_add_package_title),
                color = CalmTextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.dialog_add_package_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = CalmTextSecondary,
                )
                OutlinedTextField(
                    value = packageInput,
                    onValueChange = { packageInput = it },
                    singleLine = true,
                    placeholder = { Text("com.example.app") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(trimmed) },
                enabled = isValid,
            ) {
                Text(text = stringResource(R.string.dialog_add_confirm), color = CalmPrimary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_cancel), color = CalmTextSecondary)
            }
        },
    )
}
