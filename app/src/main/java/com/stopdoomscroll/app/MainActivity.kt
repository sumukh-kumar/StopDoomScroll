package com.stopdoomscroll.app

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stopdoomscroll.app.data.CooldownManager
import com.stopdoomscroll.app.data.SettingsRepository
import com.stopdoomscroll.app.data.UserSettings
import com.stopdoomscroll.app.ui.theme.AccentWhite
import com.stopdoomscroll.app.ui.theme.BorderHairline
import com.stopdoomscroll.app.ui.theme.BorderSubtle
import com.stopdoomscroll.app.ui.theme.InkMuted
import com.stopdoomscroll.app.ui.theme.InkPrimary
import com.stopdoomscroll.app.ui.theme.InkSecondary
import com.stopdoomscroll.app.ui.theme.OledBlack
import com.stopdoomscroll.app.ui.theme.StatusActive
import com.stopdoomscroll.app.ui.theme.StatusInactive
import com.stopdoomscroll.app.ui.theme.StopDoomscrollTheme
import com.stopdoomscroll.app.ui.theme.SurfaceElevated
import com.stopdoomscroll.app.ui.theme.SurfaceSubtle
import com.stopdoomscroll.app.util.AppEntry
import com.stopdoomscroll.app.util.InstalledAppsLoader
import com.stopdoomscroll.app.util.PermissionUtils
import kotlinx.coroutines.delay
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
                MainRootScreen(settingsRepository = settingsRepository)
            }
        }
    }
}

private enum class BottomTab {
    HOME,
    GUIDE,
}

@Composable
private fun MainRootScreen(
    settingsRepository: SettingsRepository,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val settings by settingsRepository.settingsFlow.collectAsStateWithLifecycle(
        initialValue = UserSettings()
    )
    val cooldowns by CooldownManager.cooldownsFlow.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(BottomTab.HOME) }
    var isSearchOpen by rememberSaveable { mutableStateOf(false) }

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
    var showAddAppDialog by rememberSaveable { mutableStateOf(false) }
    var showEditBreathDialog by rememberSaveable { mutableStateOf(false) }
    var showEditCooldownDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isLoadingApps = true
        installedApps = InstalledAppsLoader.loadLaunchableApps(context)
        isLoadingApps = false
    }

    val allApps = remember(installedApps, settings.monitoredPackages) {
        val installedPkgSet = installedApps.mapTo(HashSet()) { it.packageName }
        val uninstalledMonitored = settings.monitoredPackages
            .filter { it !in installedPkgSet }
            .map { InstalledAppsLoader.fallbackEntryForUninstalled(it) }
        installedApps + uninstalledMonitored
    }

    val searchResults = remember(allApps, settings.monitoredPackages, searchQuery) {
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

    val hasMissingRequiredPermission = !isAccessibilityEnabled

    // Clear query after exit animation completes so results don't jump mid-fade
    LaunchedEffect(isSearchOpen) {
        if (!isSearchOpen && searchQuery.isNotEmpty()) {
            delay(240)
            searchQuery = ""
        }
    }

    val smoothEaseOut = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val backdropScale by animateFloatAsState(
        targetValue = if (isSearchOpen) 0.96f else 1f,
        animationSpec = tween(durationMillis = 280, easing = smoothEaseOut),
        label = "backdrop_scale",
    )
    val backdropAlpha by animateFloatAsState(
        targetValue = if (isSearchOpen) 0.3f else 1f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "backdrop_alpha",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack),
    ) {
        Scaffold(
            containerColor = OledBlack,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = backdropScale
                    scaleY = backdropScale
                    alpha = backdropAlpha
                },
            bottomBar = {
                MinimalBottomBar(
                    selectedTab = selectedTab,
                    showGuideBadge = hasMissingRequiredPermission,
                    onSelectTab = { selectedTab = it },
                )
            },
        ) { innerPadding ->
            when (selectedTab) {
                BottomTab.HOME -> {
                    HomeTabContent(
                        settings = settings,
                        cooldowns = cooldowns,
                        onAddAppClick = { showAddAppDialog = true },
                        onOpenSearchClick = { isSearchOpen = true },
                        onEditBreathClick = { showEditBreathDialog = true },
                        onEditCooldownClick = { showEditCooldownDialog = true },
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
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .statusBarsPadding(),
                    )
                }

                BottomTab.GUIDE -> {
                    GuideTabContent(
                        isAccessibilityEnabled = isAccessibilityEnabled,
                        isOverlayEnabled = isOverlayEnabled,
                        onOpenAccessibilitySettings = {
                            PermissionUtils.openAccessibilitySettings(context)
                        },
                        onOpenOverlaySettings = {
                            PermissionUtils.openOverlayPermissionSettings(context)
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .statusBarsPadding(),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = isSearchOpen,
            enter = fadeIn(
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            ) + slideInVertically(
                animationSpec = tween(durationMillis = 300, easing = smoothEaseOut),
                initialOffsetY = { it / 14 },
            ) + scaleIn(
                animationSpec = tween(durationMillis = 280, easing = smoothEaseOut),
                initialScale = 0.97f,
            ),
            exit = fadeOut(
                animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
            ) + slideOutVertically(
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                targetOffsetY = { it / 16 },
            ) + scaleOut(
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                targetScale = 0.98f,
            ),
        ) {
            FullScreenAppSearch(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                apps = searchResults,
                monitoredPackages = settings.monitoredPackages,
                cooldowns = cooldowns,
                isLoadingApps = isLoadingApps,
                onToggleApp = { packageName, enabled ->
                    coroutineScope.launch {
                        settingsRepository.setPackageEnabled(packageName, enabled)
                    }
                },
                onClose = { isSearchOpen = false },
            )
        }
    }

    if (showAddAppDialog) {
        AddAppDialog(
            onDismiss = { showAddAppDialog = false },
            onAdd = { packageName ->
                coroutineScope.launch {
                    settingsRepository.addPackage(packageName)
                }
                showAddAppDialog = false
            },
        )
    }

    if (showEditBreathDialog) {
        CustomNumberDialog(
            title = stringResource(R.string.dialog_breath_title),
            description = stringResource(R.string.dialog_breath_desc),
            suffix = stringResource(R.string.dialog_breath_suffix),
            initialValue = settings.pauseDurationSeconds,
            minValue = SettingsRepository.ABSOLUTE_MIN_PAUSE_SECONDS,
            maxValue = SettingsRepository.ABSOLUTE_MAX_PAUSE_SECONDS,
            onDismiss = { showEditBreathDialog = false },
            onSave = { value ->
                coroutineScope.launch {
                    settingsRepository.setPauseDurationSeconds(value)
                }
                showEditBreathDialog = false
            },
        )
    }

    if (showEditCooldownDialog) {
        CustomNumberDialog(
            title = stringResource(R.string.dialog_cooldown_title),
            description = stringResource(R.string.dialog_cooldown_desc),
            suffix = stringResource(R.string.dialog_cooldown_suffix),
            initialValue = settings.cooldownMinutes,
            minValue = SettingsRepository.ABSOLUTE_MIN_COOLDOWN_MINUTES,
            maxValue = SettingsRepository.ABSOLUTE_MAX_COOLDOWN_MINUTES,
            onDismiss = { showEditCooldownDialog = false },
            onSave = { value ->
                coroutineScope.launch {
                    settingsRepository.setCooldownMinutes(value)
                }
                showEditCooldownDialog = false
            },
        )
    }
}

@Composable
private fun FullScreenAppSearch(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    apps: List<AppEntry>,
    monitoredPackages: Set<String>,
    cooldowns: Map<String, Long>,
    isLoadingApps: Boolean,
    onToggleApp: (String, Boolean) -> Unit,
    onClose: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val closeSearch: () -> Unit = {
        focusManager.clearFocus()
        onClose()
    }

    BackHandler(onBack = closeSearch)

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(170)
        focusRequester.requestFocus()
    }

    val nowMs = System.currentTimeMillis()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        // Full-screen search top bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = closeSearch) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.main_back_cd),
                    tint = InkPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester),
                placeholder = {
                    Text(
                        text = stringResource(R.string.main_search_placeholder),
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkMuted,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.main_clear_search_cd),
                                tint = InkSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceElevated,
                    unfocusedContainerColor = SurfaceElevated,
                    focusedBorderColor = BorderSubtle,
                    unfocusedBorderColor = BorderHairline,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                    cursorColor = AccentWhite,
                ),
            )

            Spacer(modifier = Modifier.width(8.dp))
        }

        HorizontalDivider(color = BorderHairline, thickness = 0.75.dp)

        if (isLoadingApps) {
            Box(
                modifier = Modifier
                    .fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = AccentWhite,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            ) {
                item(key = "search_count") {
                    val countLabel = if (searchQuery.isBlank()) {
                        stringResource(R.string.search_all_apps_count, apps.size)
                    } else {
                        stringResource(R.string.search_results_count, apps.size)
                    }
                    SectionLabel(text = countLabel)
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (apps.isEmpty()) {
                    item(key = "search_empty") {
                        Text(
                            text = stringResource(R.string.main_no_matching_apps),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                            modifier = Modifier.padding(vertical = 24.dp),
                        )
                    }
                } else {
                    itemsIndexed(
                        items = apps,
                        key = { _, app -> app.packageName },
                    ) { index, app ->
                        val isEnabled = app.packageName in monitoredPackages
                        val remainingCooldownMs = CooldownManager.getRemainingCooldownMs(
                            packageName = app.packageName,
                            nowMs = nowMs,
                        )
                        AppToggleRow(
                            app = app,
                            isEnabled = isEnabled,
                            remainingCooldownMs = remainingCooldownMs,
                            onToggle = { enabled -> onToggleApp(app.packageName, enabled) },
                        )
                        if (index < apps.lastIndex) {
                            HorizontalDivider(
                                color = Color(0xFF141414),
                                thickness = 0.75.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MinimalBottomBar(
    selectedTab: BottomTab,
    showGuideBadge: Boolean,
    onSelectTab: (BottomTab) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(OledBlack)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(color = BorderHairline, thickness = 0.75.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BottomBarItem(
                icon = Icons.Rounded.Tune,
                label = stringResource(R.string.nav_home),
                selected = selectedTab == BottomTab.HOME,
                showAlertDot = false,
                onClick = { onSelectTab(BottomTab.HOME) },
                modifier = Modifier.weight(1f),
            )
            BottomBarItem(
                icon = Icons.Rounded.Info,
                label = stringResource(R.string.nav_guide),
                selected = selectedTab == BottomTab.GUIDE,
                showAlertDot = showGuideBadge,
                onClick = { onSelectTab(BottomTab.GUIDE) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun BottomBarItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    showAlertDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tint = if (selected) AccentWhite else InkMuted
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(21.dp),
            )
            if (showAlertDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(StatusInactive),
                )
            }
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = tint,
        )
    }
}

@Composable
private fun HomeTabContent(
    settings: UserSettings,
    cooldowns: Map<String, Long>,
    onAddAppClick: () -> Unit,
    onOpenSearchClick: () -> Unit,
    onEditBreathClick: () -> Unit,
    onEditCooldownClick: () -> Unit,
    onPauseDurationChange: (Int) -> Unit,
    onCooldownMinutesChange: (Int) -> Unit,
    onResetCooldowns: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val nowMs = System.currentTimeMillis()
    val hasActiveCooldowns = cooldowns.values.any { it > nowMs }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        // 1. Minimal header: StopDoomscroll +
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.6).sp,
                    color = InkPrimary,
                )

                Surface(
                    onClick = onAddAppClick,
                    shape = CircleShape,
                    color = SurfaceElevated,
                    border = BorderStroke(1.dp, BorderHairline),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.main_add_app_cd),
                            tint = InkPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        // 2. Search apps bar (opens full-screen search)
        item(key = "search_trigger") {
            Surface(
                onClick = onOpenSearchClick,
                shape = RoundedCornerShape(12.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.main_search_placeholder),
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkMuted,
                        )
                    }

                    if (settings.monitoredPackages.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                R.string.home_active_count,
                                settings.monitoredPackages.size,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 3. Timing block (Breath duration + Cooldown)
        item(key = "timing_label") {
            SectionLabel(text = stringResource(R.string.main_timing_header))
            Spacer(modifier = Modifier.height(10.dp))
        }

        item(key = "timing_block") {
            TimingBlock(
                pauseDurationSeconds = settings.pauseDurationSeconds,
                cooldownMinutes = settings.cooldownMinutes,
                hasActiveCooldowns = hasActiveCooldowns,
                onPauseDurationChange = onPauseDurationChange,
                onCooldownMinutesChange = onCooldownMinutesChange,
                onEditBreathClick = onEditBreathClick,
                onEditCooldownClick = onEditCooldownClick,
                onResetCooldowns = onResetCooldowns,
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GuideTabContent(
    isAccessibilityEnabled: Boolean,
    isOverlayEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val guideItems = listOf(
        R.string.guide_breath_title to R.string.guide_breath_desc,
        R.string.guide_cooldown_title to R.string.guide_cooldown_desc,
        R.string.guide_apps_title to R.string.guide_apps_desc,
        R.string.guide_accessibility_title to R.string.guide_accessibility_desc,
        R.string.guide_overlay_title to R.string.guide_overlay_desc,
        R.string.guide_privacy_title to R.string.guide_privacy_desc,
    )

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
    ) {
        item(key = "guide_header") {
            Text(
                text = stringResource(R.string.guide_title),
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.6).sp,
                color = InkPrimary,
                modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
            )
        }

        item(key = "guide_permissions_label") {
            SectionLabel(text = stringResource(R.string.main_permissions_header))
            Spacer(modifier = Modifier.height(10.dp))
        }

        item(key = "guide_permissions_block") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    PermissionRow(
                        title = stringResource(R.string.perm_accessibility_title),
                        subtitle = stringResource(R.string.perm_accessibility_desc),
                        isGranted = isAccessibilityEnabled,
                        onClick = onOpenAccessibilitySettings,
                    )
                    HorizontalDivider(
                        color = BorderHairline,
                        thickness = 0.75.dp,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                    PermissionRow(
                        title = stringResource(R.string.perm_overlay_title),
                        subtitle = stringResource(R.string.perm_overlay_desc),
                        isGranted = isOverlayEnabled,
                        isOptional = true,
                        onClick = onOpenOverlaySettings,
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        item(key = "guide_info_label") {
            SectionLabel(text = stringResource(R.string.guide_how_it_works_header))
            Spacer(modifier = Modifier.height(10.dp))
        }

        item(key = "guide_info_block") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, BorderHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    guideItems.forEachIndexed { index, (titleRes, descRes) ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = InkPrimary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(descRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                lineHeight = 19.sp,
                            )
                        }
                        if (index < guideItems.lastIndex) {
                            HorizontalDivider(
                                color = BorderHairline,
                                thickness = 0.75.dp,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "guide_bottom_spacer") {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = InkMuted,
        letterSpacing = 1.4.sp,
    )
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    isGranted: Boolean,
    onClick: () -> Unit,
    isOptional: Boolean = false,
) {
    val dotColor = when {
        isGranted -> StatusActive
        isOptional -> InkMuted
        else -> StatusInactive
    }
    val statusText = when {
        isGranted -> stringResource(R.string.perm_status_active)
        isOptional -> stringResource(R.string.perm_status_optional)
        else -> stringResource(R.string.perm_status_required)
    }
    val statusTextColor = when {
        isGranted -> InkSecondary
        isOptional -> InkMuted
        else -> StatusInactive
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium,
                color = statusTextColor,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun EditableValuePill(
    text: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = SurfaceSubtle,
        border = BorderStroke(1.dp, BorderSubtle),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = AccentWhite,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = stringResource(R.string.setting_edit_value_cd),
                tint = InkMuted,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

@Composable
private fun TimingBlock(
    pauseDurationSeconds: Int,
    cooldownMinutes: Int,
    hasActiveCooldowns: Boolean,
    onPauseDurationChange: (Int) -> Unit,
    onCooldownMinutesChange: (Int) -> Unit,
    onEditBreathClick: () -> Unit,
    onEditCooldownClick: () -> Unit,
    onResetCooldowns: () -> Unit,
) {
    var displayedPauseSeconds by remember(pauseDurationSeconds) {
        mutableIntStateOf(pauseDurationSeconds)
    }
    var displayedCooldownMinutes by remember(cooldownMinutes) {
        mutableIntStateOf(cooldownMinutes)
    }

    val sliderColors = SliderDefaults.colors(
        thumbColor = AccentWhite,
        activeTrackColor = AccentWhite,
        inactiveTrackColor = BorderSubtle,
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
    )

    val pauseSliderMin = SettingsRepository.MIN_PAUSE_DURATION_SECONDS.toFloat()
    val pauseSliderMax = SettingsRepository.MAX_PAUSE_DURATION_SECONDS.toFloat()
    val cooldownSliderMin = SettingsRepository.MIN_COOLDOWN_MINUTES.toFloat()
    val cooldownSliderMax = SettingsRepository.MAX_COOLDOWN_MINUTES.toFloat()

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, BorderHairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
        ) {
            // Breath duration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.setting_pause_duration),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
                EditableValuePill(
                    text = stringResource(R.string.setting_seconds_value, displayedPauseSeconds),
                    onClick = onEditBreathClick,
                )
            }

            Slider(
                value = displayedPauseSeconds.toFloat().coerceIn(pauseSliderMin, pauseSliderMax),
                onValueChange = { displayedPauseSeconds = it.roundToInt() },
                onValueChangeFinished = { onPauseDurationChange(displayedPauseSeconds) },
                valueRange = pauseSliderMin..pauseSliderMax,
                steps = SettingsRepository.MAX_PAUSE_DURATION_SECONDS -
                    SettingsRepository.MIN_PAUSE_DURATION_SECONDS - 1,
                colors = sliderColors,
            )

            HorizontalDivider(
                color = BorderHairline,
                thickness = 0.75.dp,
                modifier = Modifier.padding(vertical = 8.dp),
            )

            // Cooldown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.setting_session_cooldown),
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
                EditableValuePill(
                    text = stringResource(R.string.setting_minutes_value, displayedCooldownMinutes),
                    onClick = onEditCooldownClick,
                )
            }

            Slider(
                value = displayedCooldownMinutes.toFloat()
                    .coerceIn(cooldownSliderMin, cooldownSliderMax),
                onValueChange = { displayedCooldownMinutes = it.roundToInt() },
                onValueChangeFinished = { onCooldownMinutesChange(displayedCooldownMinutes) },
                valueRange = cooldownSliderMin..cooldownSliderMax,
                colors = sliderColors,
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 10, 15, 30).forEach { preset ->
                    val selected = cooldownMinutes == preset
                    Surface(
                        onClick = {
                            displayedCooldownMinutes = preset
                            onCooldownMinutesChange(preset)
                        },
                        shape = CircleShape,
                        color = if (selected) AccentWhite else SurfaceSubtle,
                        border = if (selected) null else BorderStroke(1.dp, BorderHairline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${preset}m",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) OledBlack else InkSecondary,
                            )
                        }
                    }
                }
            }

            if (hasActiveCooldowns) {
                HorizontalDivider(
                    color = BorderHairline,
                    thickness = 0.75.dp,
                    modifier = Modifier.padding(top = 14.dp, bottom = 10.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onResetCooldowns)
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = InkSecondary,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.setting_reset_cooldowns),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkSecondary,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle(!isEnabled) }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(SurfaceSubtle)
                    .border(1.dp, BorderHairline, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Android,
                    contentDescription = null,
                    tint = InkMuted,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEnabled) InkPrimary else Color(0xFFD0D0D0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!app.isInstalled) {
                    Text(
                        text = stringResource(R.string.app_not_installed_tag),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (remainingCooldownMs > 0L) {
                    val remainingMin = ceil(remainingCooldownMs / 60_000.0).toInt().coerceAtLeast(1)
                    Text(
                        text = "• " + stringResource(R.string.app_cooldown_active, remainingMin),
                        style = MaterialTheme.typography.labelMedium,
                        color = StatusActive,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = isEnabled,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OledBlack,
                checkedTrackColor = AccentWhite,
                checkedBorderColor = AccentWhite,
                uncheckedThumbColor = Color(0xFF737373),
                uncheckedTrackColor = SurfaceSubtle,
                uncheckedBorderColor = BorderSubtle,
            ),
        )
    }
}

@Composable
private fun CustomNumberDialog(
    title: String,
    description: String,
    suffix: String,
    initialValue: Int,
    minValue: Int,
    maxValue: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var inputText by rememberSaveable { mutableStateOf(initialValue.toString()) }
    val parsed = inputText.trim().toIntOrNull()
    val isValid = parsed != null && parsed in minValue..maxValue

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E0E0E),
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { updated ->
                        if (updated.all { it.isDigit() } && updated.length <= 4) {
                            inputText = updated
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    suffix = {
                        Text(
                            text = suffix,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkMuted,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OledBlack,
                        unfocusedContainerColor = OledBlack,
                        focusedBorderColor = BorderSubtle,
                        unfocusedBorderColor = BorderHairline,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        cursorColor = AccentWhite,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (parsed != null) onSave(parsed) },
                enabled = isValid,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentWhite,
                    contentColor = OledBlack,
                    disabledContainerColor = SurfaceSubtle,
                    disabledContentColor = InkMuted,
                ),
            ) {
                Text(text = stringResource(R.string.dialog_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_cancel), color = InkSecondary)
            }
        },
    )
}

@Composable
private fun AddAppDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var packageInput by rememberSaveable { mutableStateOf("") }
    val trimmed = packageInput.trim()
    val isValid = trimmed.contains('.') && !trimmed.contains(' ') && trimmed.length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E0E0E),
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = stringResource(R.string.dialog_add_app_title),
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.dialog_add_app_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
                OutlinedTextField(
                    value = packageInput,
                    onValueChange = { packageInput = it },
                    singleLine = true,
                    placeholder = {
                        Text("com.example.app", color = InkMuted)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = OledBlack,
                        unfocusedContainerColor = OledBlack,
                        focusedBorderColor = BorderSubtle,
                        unfocusedBorderColor = BorderHairline,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                        cursorColor = AccentWhite,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(trimmed) },
                enabled = isValid,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentWhite,
                    contentColor = OledBlack,
                    disabledContainerColor = SurfaceSubtle,
                    disabledContentColor = InkMuted,
                ),
            ) {
                Text(text = stringResource(R.string.dialog_add_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.dialog_cancel), color = InkSecondary)
            }
        },
    )
}
