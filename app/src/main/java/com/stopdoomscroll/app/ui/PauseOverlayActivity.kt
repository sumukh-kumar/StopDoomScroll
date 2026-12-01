package com.stopdoomscroll.app.ui

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopdoomscroll.app.R
import com.stopdoomscroll.app.data.CooldownManager
import com.stopdoomscroll.app.data.SettingsRepository
import com.stopdoomscroll.app.data.UserSettings
import com.stopdoomscroll.app.ui.theme.CalmBackground
import com.stopdoomscroll.app.ui.theme.CalmOnPrimary
import com.stopdoomscroll.app.ui.theme.CalmOutline
import com.stopdoomscroll.app.ui.theme.CalmPrimary
import com.stopdoomscroll.app.ui.theme.CalmSecondary
import com.stopdoomscroll.app.ui.theme.CalmTextPrimary
import com.stopdoomscroll.app.ui.theme.CalmTextSecondary
import com.stopdoomscroll.app.ui.theme.StopDoomscrollTheme
import com.stopdoomscroll.app.util.PermissionUtils
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.sin

class PauseOverlayActivity : ComponentActivity() {

    private var targetPackageState by mutableStateOf("")
    private var sessionNonce by mutableIntStateOf(0)
    private var closedExplicitly = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )

        val initialPackage = intent?.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        if (initialPackage.isBlank()) {
            finish()
            return
        }
        targetPackageState = initialPackage
        CooldownManager.markOverlayActive(initialPackage)

        val settingsRepository = SettingsRepository(applicationContext)

        setContent {
            StopDoomscrollTheme {
                val targetPackage = targetPackageState
                val appName = remember(targetPackage) {
                    PermissionUtils.getAppLabel(this@PauseOverlayActivity, targetPackage)
                }

                var settings by remember { mutableStateOf<UserSettings?>(null) }

                LaunchedEffect(targetPackage, sessionNonce) {
                    settings = settingsRepository.getSettingsOnce()
                }

                val activeSettings = settings
                if (activeSettings != null) {
                    PauseOverlayScreen(
                        appName = appName,
                        pauseDurationSeconds = activeSettings.pauseDurationSeconds,
                        cooldownMinutes = activeSettings.cooldownMinutes,
                        sessionKey = "$targetPackage:$sessionNonce",
                        onCloseApp = { closeAppToHome(targetPackage) },
                        onContinueToApp = {
                            continueToTargetApp(
                                packageName = targetPackage,
                                cooldownDurationMs = activeSettings.cooldownDurationMs,
                            )
                        },
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(CalmBackground)
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val newPackage = intent.getStringExtra(EXTRA_TARGET_PACKAGE).orEmpty()
        if (newPackage.isNotBlank()) {
            targetPackageState = newPackage
            sessionNonce += 1
            closedExplicitly = false
            CooldownManager.markOverlayActive(newPackage)
        }
    }

    override fun onDestroy() {
        if (!closedExplicitly) {
            CooldownManager.markOverlayClosed(
                packageName = targetPackageState.ifBlank { null },
                dismissedToHome = false,
            )
        }
        super.onDestroy()
    }

    private fun closeAppToHome(targetPackage: String) {
        closedExplicitly = true
        CooldownManager.markOverlayClosed(
            packageName = targetPackage,
            dismissedToHome = true,
        )
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    private fun continueToTargetApp(packageName: String, cooldownDurationMs: Long) {
        closedExplicitly = true
        CooldownManager.setCooldown(
            packageName = packageName,
            cooldownDurationMs = cooldownDurationMs,
        )
        CooldownManager.markOverlayClosed(
            packageName = packageName,
            dismissedToHome = false,
        )

        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            )
        }
        if (launchIntent != null) {
            startActivity(launchIntent)
        }
        finish()
    }

    companion object {
        const val EXTRA_TARGET_PACKAGE = "extra_target_package"
    }
}

@Composable
private fun PauseOverlayScreen(
    appName: String,
    pauseDurationSeconds: Int,
    cooldownMinutes: Int,
    sessionKey: String,
    onCloseApp: () -> Unit,
    onContinueToApp: () -> Unit,
) {
    val progressAnim = remember(sessionKey) { Animatable(0f) }
    var isCountdownFinished by remember(sessionKey) { mutableStateOf(false) }

    // Block back-button dismissal throughout the countdown; once finished, back returns Home.
    BackHandler(enabled = true) {
        if (isCountdownFinished) {
            onCloseApp()
        }
    }

    LaunchedEffect(sessionKey, pauseDurationSeconds) {
        isCountdownFinished = false
        progressAnim.snapTo(0f)
        progressAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = pauseDurationSeconds * 1_000,
                easing = LinearEasing,
            ),
        )
        isCountdownFinished = true
    }

    val progress = progressAnim.value
    val remainingSeconds = ceil((1f - progress) * pauseDurationSeconds).toInt().coerceAtLeast(0)
    val breathPhase = sin(progress * PI).toFloat().coerceIn(0f, 1f)

    val breathingPrompt = when {
        isCountdownFinished -> stringResource(R.string.pause_prompt_ready)
        progress < 0.45f -> stringResource(R.string.pause_prompt_inhale)
        progress < 0.60f -> stringResource(R.string.pause_prompt_hold)
        else -> stringResource(R.string.pause_prompt_exhale)
    }

    val backgroundBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF070B14),
            Color(0xFF0D1528),
            Color(0xFF0A1020),
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .safeDrawingPadding()
            .padding(horizontal = 28.dp, vertical = 32.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top context header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp),
            ) {
                Text(
                    text = stringResource(R.string.pause_opening_prefix, appName),
                    style = MaterialTheme.typography.labelLarge,
                    color = CalmPrimary.copy(alpha = 0.85f),
                    letterSpacing = 0.8.sp,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = breathingPrompt,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CalmTextPrimary,
                    textAlign = TextAlign.Center,
                )
            }

            // Center breathing orb & circular countdown ring
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(260.dp),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val maxRadius = size.minDimension / 2f

                    // Soft outer breathing aura
                    val auraRadius = maxRadius * (0.62f + 0.34f * breathPhase)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CalmPrimary.copy(alpha = 0.24f + 0.14f * breathPhase),
                                CalmSecondary.copy(alpha = 0.10f),
                                Color.Transparent,
                            ),
                            center = center,
                            radius = auraRadius,
                        ),
                        radius = auraRadius,
                        center = center,
                    )

                    // Inner breathing core
                    val innerRadius = maxRadius * (0.38f + 0.20f * breathPhase)
                    drawCircle(
                        color = CalmPrimary.copy(alpha = 0.16f + 0.12f * breathPhase),
                        radius = innerRadius,
                        center = center,
                    )

                    // Circular progress track & active sweep arc
                    val strokeWidth = 7.dp.toPx()
                    val ringRadius = maxRadius * 0.78f
                    val topLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                    val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

                    drawArc(
                        color = CalmOutline.copy(alpha = 0.65f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )

                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = listOf(CalmPrimary, CalmSecondary, CalmPrimary),
                            center = center,
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!isCountdownFinished) {
                        Text(
                            text = remainingSeconds.toString(),
                            fontSize = 52.sp,
                            fontWeight = FontWeight.Light,
                            color = CalmTextPrimary,
                        )
                        Text(
                            text = stringResource(R.string.pause_seconds_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = CalmTextSecondary,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.pause_done_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CalmPrimary,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.pause_done_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = CalmTextSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            // Bottom action area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(156.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                if (!isCountdownFinished) {
                    Text(
                        text = stringResource(R.string.pause_wait_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CalmTextSecondary.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(bottom = 24.dp),
                    )
                }

                AnimatedVisibility(
                    visible = isCountdownFinished,
                    enter = fadeIn(animationSpec = tween(350)) + expandVertically(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onCloseApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CalmPrimary,
                                contentColor = CalmOnPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.pause_close_app),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        OutlinedButton(
                            onClick = onContinueToApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, CalmOutline),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = CalmTextPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.pause_continue_to_app, appName),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                            )
                        }

                        Text(
                            text = stringResource(R.string.pause_cooldown_note, cooldownMinutes),
                            style = MaterialTheme.typography.labelMedium,
                            color = CalmTextSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}
