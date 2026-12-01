package com.stopdoomscroll.app.ui

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.stopdoomscroll.app.R
import com.stopdoomscroll.app.data.CooldownManager
import com.stopdoomscroll.app.data.SettingsRepository
import com.stopdoomscroll.app.data.UserSettings
import com.stopdoomscroll.app.ui.theme.AccentWhite
import com.stopdoomscroll.app.ui.theme.BorderSubtle
import com.stopdoomscroll.app.ui.theme.InkMuted
import com.stopdoomscroll.app.ui.theme.InkPrimary
import com.stopdoomscroll.app.ui.theme.InkSecondary
import com.stopdoomscroll.app.ui.theme.OledBlack
import com.stopdoomscroll.app.ui.theme.StopDoomscrollTheme
import com.stopdoomscroll.app.util.PermissionUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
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
                            .background(OledBlack)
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
        if (cooldownDurationMs > 0L) {
            CooldownManager.setCooldown(
                packageName = packageName,
                cooldownDurationMs = cooldownDurationMs,
            )
        }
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

private enum class BreathStage {
    INHALE,
    EXHALE,
    READY,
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
    val breathLevel = remember(sessionKey) { Animatable(0f) }
    val remainingFraction = remember(sessionKey) { Animatable(1f) }
    var stage by remember(sessionKey) { mutableStateOf(BreathStage.INHALE) }

    val isFinished = stage == BreathStage.READY

    // Block back dismissal during the breath; once complete, Back safely closes to Home.
    BackHandler(enabled = true) {
        if (isFinished) {
            onCloseApp()
        }
    }

    LaunchedEffect(sessionKey, pauseDurationSeconds) {
        stage = BreathStage.INHALE
        breathLevel.snapTo(0f)
        remainingFraction.snapTo(1f)

        val totalMs = (pauseDurationSeconds * 1_000L).coerceAtLeast(1_000L)
        val inhaleMs = (totalMs * 0.48f).toInt().coerceAtLeast(350)
        val holdMs = (totalMs * 0.10f).toLong()
        val exhaleMs = (totalMs - inhaleMs - holdMs).toInt().coerceAtLeast(350)

        // Subtle top-right depleting ring runs linearly across the entire breath duration
        val ringJob = launch {
            remainingFraction.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = totalMs.toInt(),
                    easing = LinearEasing,
                ),
            )
        }

        // Smooth inhale rise
        breathLevel.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = inhaleMs,
                easing = CubicBezierEasing(0.32f, 0f, 0.22f, 1f),
            ),
        )

        // Brief calm pause at full breath
        delay(holdMs)

        // Smooth exhale recession
        stage = BreathStage.EXHALE
        breathLevel.animateTo(
            targetValue = 0f,
            animationSpec = tween(
                durationMillis = exhaleMs,
                easing = CubicBezierEasing(0.42f, 0f, 0.28f, 1f),
            ),
        )

        ringJob.join()
        stage = BreathStage.READY
    }

    // Subtle organic wave drift so the horizon feels fluid rather than mechanical
    val infiniteTransition = rememberInfiniteTransition(label = "wave_drift")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val currentBreath = breathLevel.value

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack),
    ) {
        // Full-bleed one-sec style monochrome rising/receding breath wave
        BreathWaveCanvas(
            breathLevel = currentBreath,
            wavePhase = wavePhase,
            modifier = Modifier.fillMaxSize(),
        )

        // Foreground minimal typography & actions
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp),
        ) {
            // Subtle top app indicator
            Text(
                text = appName.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                letterSpacing = 2.4.sp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            )

            // Very small depleting loading circle in the top-right corner
            androidx.compose.animation.AnimatedVisibility(
                visible = !isFinished,
                exit = fadeOut(animationSpec = tween(260)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp),
            ) {
                DepletingRingIndicator(
                    remainingFraction = remainingFraction.value,
                    modifier = Modifier.size(18.dp),
                )
            }

            // Center breathing prompt — gently floats upward with the breath
            AnimatedContent(
                targetState = stage,
                transitionSpec = {
                    fadeIn(animationSpec = tween(520)) togetherWith
                        fadeOut(animationSpec = tween(360))
                },
                label = "breath_prompt",
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 48.dp)
                    .graphicsLayer {
                        val liftPx = -28.dp.toPx() * currentBreath
                        translationY = liftPx
                        val scale = 0.96f + 0.06f * currentBreath
                        scaleX = scale
                        scaleY = scale
                    },
            ) { currentStage ->
                val text = when (currentStage) {
                    BreathStage.INHALE -> stringResource(R.string.pause_prompt_inhale)
                    BreathStage.EXHALE -> stringResource(R.string.pause_prompt_exhale)
                    BreathStage.READY -> stringResource(R.string.pause_prompt_ready, appName)
                }

                Text(
                    text = text,
                    fontSize = if (currentStage == BreathStage.READY) 24.sp else 28.sp,
                    lineHeight = if (currentStage == BreathStage.READY) 32.sp else 36.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-0.5).sp,
                    color = InkPrimary.copy(
                        alpha = if (currentStage == BreathStage.READY) 0.95f else 0.92f
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
            }

            // Bottom action buttons — stark white primary, quiet monochrome secondary
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = isFinished,
                    enter = fadeIn(animationSpec = tween(420)) +
                        slideInVertically(
                            animationSpec = tween(420),
                            initialOffsetY = { it / 4 },
                        ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = onCloseApp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = CircleShape,
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = 0.dp,
                                pressedElevation = 0.dp,
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AccentWhite,
                                contentColor = OledBlack,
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
                                .height(52.dp),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, BorderSubtle),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.Transparent,
                                contentColor = InkSecondary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.pause_continue_to_app, appName),
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        val cooldownText = if (cooldownMinutes > 0) {
                            stringResource(R.string.pause_cooldown_note, cooldownMinutes)
                        } else {
                            stringResource(R.string.pause_cooldown_none_note)
                        }

                        Text(
                            text = cooldownText,
                            style = MaterialTheme.typography.labelMedium,
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DepletingRingIndicator(
    remainingFraction: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val strokeWidth = 1.75.dp.toPx()
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        // Very subtle background ring
        drawArc(
            color = Color.White.copy(alpha = 0.12f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth),
        )

        // Draining foreground arc that slowly dies out to 0°
        val sweep = (360f * remainingFraction).coerceIn(0f, 360f)
        if (sweep > 0.5f) {
            drawArc(
                color = Color.White.copy(alpha = 0.55f),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
private fun BreathWaveCanvas(
    breathLevel: Float,
    wavePhase: Float,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (breathLevel <= 0.002f) return@Canvas

        val w = size.width
        val h = size.height

        // Horizon rises smoothly from below the bottom edge to ~76% up the screen
        val baseY = h * (1.03f - 0.80f * breathLevel)
        val primaryAmp = 22.dp.toPx() * sin(breathLevel * PI).toFloat().coerceAtLeast(0.18f)
        val secondaryAmp = 14.dp.toPx() * sin(breathLevel * PI).toFloat().coerceAtLeast(0.15f)
        val stepPx = 10f

        // Back wave layer — softer, slightly offset
        val backPath = Path().apply {
            moveTo(0f, h)
            var x = 0f
            while (x <= w + stepPx) {
                val nx = x / w
                val y = baseY - 12.dp.toPx() * breathLevel +
                    sin(nx * 2.0 * PI + wavePhase * 0.85 + 1.4).toFloat() * secondaryAmp
                lineTo(x, y)
                x += stepPx
            }
            lineTo(w, h)
            close()
        }

        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.09f * breathLevel),
                    Color.White.copy(alpha = 0.03f * breathLevel),
                    Color.Black,
                ),
                startY = (baseY - 40.dp.toPx()).coerceAtLeast(0f),
                endY = h,
            ),
        )

        // Front wave layer — cleaner silhouette with luminous monochrome crest
        val frontPath = Path()
        val crestPath = Path()
        var first = true
        var x = 0f
        while (x <= w + stepPx) {
            val nx = x / w
            val wave1 = sin(nx * 2.0 * PI + wavePhase).toFloat() * primaryAmp
            val wave2 = sin(nx * 3.4 * PI - wavePhase * 0.6).toFloat() * (primaryAmp * 0.32f)
            val y = baseY + wave1 + wave2
            if (first) {
                frontPath.moveTo(0f, h)
                frontPath.lineTo(x, y)
                crestPath.moveTo(x, y)
                first = false
            } else {
                frontPath.lineTo(x, y)
                crestPath.lineTo(x, y)
            }
            x += stepPx
        }
        frontPath.lineTo(w, h)
        frontPath.close()

        drawPath(
            path = frontPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.16f * breathLevel),
                    Color(0xFF1A1A1A).copy(alpha = 0.45f * breathLevel),
                    Color.Black,
                ),
                startY = (baseY - 24.dp.toPx()).coerceAtLeast(0f),
                endY = h,
            ),
        )

        // Crisp whisper-thin monochrome highlight along the wave crest
        drawPath(
            path = crestPath,
            color = Color.White.copy(alpha = 0.28f * breathLevel),
            style = Stroke(width = 1.25.dp.toPx()),
        )
    }
}
