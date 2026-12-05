package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMayaColors
import kotlin.math.PI
import kotlin.math.sin

enum class AssistantStatus {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    EMERGENCY_STOPPED
}

@Composable
fun MayaBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val mayaColors = LocalMayaColors.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        mayaColors.backgroundTop,
                        mayaColors.backgroundBottom
                    )
                )
            )
            .drawBehind {
                // Subtle JARVIS-inspired HUD grid & radial halo
                val step = 44.dp.toPx()
                val gridColor = mayaColors.hudGridLine
                var x = 0f
                while (x <= size.width) {
                    drawLine(
                        color = gridColor,
                        start = Offset(x, 0f),
                        end = Offset(x, size.height),
                        strokeWidth = 1f
                    )
                    x += step
                }
                var y = 0f
                while (y <= size.height) {
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f
                    )
                    y += step
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            mayaColors.cyanGlow.copy(alpha = if (mayaColors.isDark) 0.14f else 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.25f),
                        radius = size.minDimension * 0.7f
                    ),
                    radius = size.minDimension * 0.7f,
                    center = Offset(size.width * 0.5f, size.height * 0.25f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val mayaColors = LocalMayaColors.current
    val shape = RoundedCornerShape(cornerRadius)
    val resolvedBorder = borderColor ?: mayaColors.glassBorder

    val baseModifier = modifier
        .clip(shape)
        .background(mayaColors.glassFill)
        .border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    resolvedBorder.copy(alpha = 0.8f),
                    mayaColors.blueGlow.copy(alpha = 0.22f),
                    resolvedBorder.copy(alpha = 0.5f)
                )
            ),
            shape = shape
        )
        .let { mod ->
            if (onClick != null) {
                mod
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onClick)
            } else {
                mod
            }
        }
        .padding(contentPadding)

    Box(modifier = baseModifier, content = content)
}

@Composable
fun MayaOrb(
    status: AssistantStatus,
    audioLevel: Float,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val mayaColors = LocalMayaColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "maya_orb")

    val rotationSlow by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing)
        ),
        label = "orb_rotation_slow"
    )
    val rotationFast by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing)
        ),
        label = "orb_rotation_fast"
    )
    val breathe by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )

    val animatedAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 500f),
        label = "orb_audio"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> mayaColors.cyanGlow
            AssistantStatus.LISTENING -> mayaColors.tealSuccess
            AssistantStatus.THINKING -> mayaColors.blueGlow
            AssistantStatus.SPEAKING -> mayaColors.cyanGlow
            AssistantStatus.EMERGENCY_STOPPED -> mayaColors.emergencyRed
        },
        label = "orb_primary_color"
    )

    val secondaryGlow by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> mayaColors.blueGlow
            AssistantStatus.LISTENING -> mayaColors.cyanGlow
            AssistantStatus.THINKING -> Color(0xFF7C4DFF)
            AssistantStatus.SPEAKING -> mayaColors.tealSuccess
            AssistantStatus.EMERGENCY_STOPPED -> Color(0xFFFF7A59)
        },
        label = "orb_secondary_color"
    )

    Box(
        modifier = modifier
            .size(210.dp)
            .clip(CircleShape)
            .let { mod ->
                if (onClick != null) mod.clickable(onClick = onClick) else mod
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f
            val dynamicBoost = when (status) {
                AssistantStatus.LISTENING, AssistantStatus.SPEAKING -> 1f + animatedAudio * 0.22f
                AssistantStatus.THINKING -> breathe * 1.05f
                AssistantStatus.IDLE -> breathe
                AssistantStatus.EMERGENCY_STOPPED -> 0.95f
            }

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.32f),
                        secondaryGlow.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.5f
                ),
                radius = size.minDimension * 0.5f,
                center = center
            )

            // Outer orbital ring
            rotate(degrees = rotationSlow, pivot = center) {
                val ringRadius = baseRadius * 1.24f * dynamicBoost
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            primaryGlow,
                            Color.Transparent,
                            secondaryGlow,
                            Color.Transparent,
                            primaryGlow
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = 280f,
                    useCenter = false,
                    topLeft = Offset(center.x - ringRadius, center.y - ringRadius),
                    size = Size(ringRadius * 2f, ringRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating inner telemetry ring
            rotate(degrees = if (status == AssistantStatus.THINKING) rotationFast * 2f else rotationFast, pivot = center) {
                val innerRing = baseRadius * 1.06f
                drawArc(
                    color = secondaryGlow.copy(alpha = 0.75f),
                    startAngle = 30f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRing, center.y - innerRing),
                    size = Size(innerRing * 2f, innerRing * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = primaryGlow.copy(alpha = 0.75f),
                    startAngle = 210f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(center.x - innerRing, center.y - innerRing),
                    size = Size(innerRing * 2f, innerRing * 2f),
                    style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Core glowing sphere
            val coreRadius = baseRadius * 0.82f * dynamicBoost
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.9f),
                        primaryGlow,
                        secondaryGlow.copy(alpha = 0.85f),
                        Color(0xFF041026)
                    ),
                    center = Offset(center.x - coreRadius * 0.22f, center.y - coreRadius * 0.22f),
                    radius = coreRadius * 1.15f
                ),
                radius = coreRadius,
                center = center
            )

            // Specular highlight ring
            drawCircle(
                color = primaryGlow.copy(alpha = 0.5f),
                radius = coreRadius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}

@Composable
fun VoiceWaveformVisualizer(
    status: AssistantStatus,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing)
        ),
        label = "wave_phase"
    )
    val smoothAudio by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0.05f, 1f),
        animationSpec = tween(durationMillis = 90),
        label = "wave_audio"
    )

    val barColor by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.LISTENING -> mayaColors.tealSuccess
            AssistantStatus.SPEAKING -> mayaColors.cyanGlow
            AssistantStatus.THINKING -> mayaColors.blueGlow
            AssistantStatus.EMERGENCY_STOPPED -> mayaColors.emergencyRed
            AssistantStatus.IDLE -> mayaColors.cyanGlow.copy(alpha = 0.55f)
        },
        label = "wave_color"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        val barCount = 24
        val spacing = size.width / (barCount * 1.6f)
        val barWidth = (size.width - spacing * (barCount - 1)) / barCount
        val midY = size.height / 2f

        for (i in 0 until barCount) {
            val normX = i.toFloat() / (barCount - 1)
            val envelope = sin(normX * PI).toFloat().coerceAtLeast(0.18f)
            val wave = when (status) {
                AssistantStatus.LISTENING, AssistantStatus.SPEAKING -> {
                    val osc = (sin(phase + i * 0.55f) + 1f) * 0.5f
                    (0.2f + smoothAudio * 0.8f * osc) * envelope
                }
                AssistantStatus.THINKING -> {
                    val osc = (sin(phase * 1.4f + i * 0.45f) + 1f) * 0.5f
                    (0.25f + 0.5f * osc) * envelope
                }
                AssistantStatus.EMERGENCY_STOPPED -> 0.12f
                AssistantStatus.IDLE -> {
                    val osc = (sin(phase * 0.6f + i * 0.35f) + 1f) * 0.5f
                    (0.12f + 0.16f * osc) * envelope
                }
            }
            val barHeight = (size.height * wave).coerceAtLeast(4.dp.toPx())
            val x = i * (barWidth + spacing)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, midY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
fun StatusPill(
    status: AssistantStatus,
    modifier: Modifier = Modifier
) {
    val mayaColors = LocalMayaColors.current
    val (label, color) = when (status) {
        AssistantStatus.IDLE -> "STANDBY READY" to mayaColors.cyanGlow
        AssistantStatus.LISTENING -> "LISTENING..." to mayaColors.tealSuccess
        AssistantStatus.THINKING -> "THINKING..." to mayaColors.blueGlow
        AssistantStatus.SPEAKING -> "SPEAKING" to mayaColors.cyanGlow
        AssistantStatus.EMERGENCY_STOPPED -> "EMERGENCY HALTED" to mayaColors.emergencyRed
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun EmergencyStopButton(
    isEmergencyStopped: Boolean,
    onEmergencyStop: () -> Unit,
    onResume: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val mayaColors = LocalMayaColors.current
    val containerColor = if (isEmergencyStopped) mayaColors.tealSuccess else mayaColors.emergencyRed
    val contentColor = if (isEmergencyStopped) Color(0xFF021A14) else Color.White

    FilledTonalButton(
        onClick = if (isEmergencyStopped) onResume else onEmergencyStop,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("emergency_stop_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = if (compact) {
            PaddingValues(horizontal = 12.dp, vertical = 8.dp)
        } else {
            PaddingValues(horizontal = 18.dp, vertical = 12.dp)
        }
    ) {
        Icon(
            imageVector = if (isEmergencyStopped) Icons.Default.PlayArrow else Icons.Default.Stop,
            contentDescription = if (isEmergencyStopped) "Resume automation" else "Emergency Stop",
            modifier = Modifier.size(if (compact) 18.dp else 20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (isEmergencyStopped) {
                if (compact) "RESUME" else "RESUME MAYA"
            } else {
                if (compact) "STOP" else "EMERGENCY STOP"
            },
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MayaScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    isEmergencyStopped: Boolean = false,
    onEmergencyStop: () -> Unit = {},
    onResume: () -> Unit = {},
    trailingContent: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingContent != null) {
            trailingContent()
            Spacer(modifier = Modifier.width(8.dp))
        }
        EmergencyStopButton(
            isEmergencyStopped = isEmergencyStopped,
            onEmergencyStop = onEmergencyStop,
            onResume = onResume,
            compact = true
        )
    }
}

@Composable
fun painterResourceSafe(id: Int): androidx.compose.ui.graphics.painter.Painter {
    return androidx.compose.ui.res.painterResource(id = id)
}

