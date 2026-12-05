package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.preferences.AssistantLanguage
import com.example.ui.MayaRoutes
import com.example.ui.components.AssistantStatus
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.components.painterResourceSafe
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalMayaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    assistantStatus: AssistantStatus,
    audioLevel: Float,
    language: AssistantLanguage,
    themeMode: AppThemeMode,
    isEmergencyStopped: Boolean,
    partialTranscript: String,
    lastNotice: String?,
    pendingTasksCount: Int,
    onToggleTheme: () -> Unit,
    onMicClick: () -> Unit,
    onStopMic: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    val mayaColors = LocalMayaColors.current
    val dateFormat = remember { SimpleDateFormat("EEE, d MMM • hh:mm a", Locale.getDefault()) }
    val currentTimeStr = dateFormat.format(Date())

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onMicClick()
    }

    MayaBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Top Identity Bar matching reference
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MAYA AI",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Your Personal AI Assistant",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Online Badge
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = mayaColors.tealSuccess.copy(alpha = 0.15f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(mayaColors.tealSuccess)
                            )
                            Column {
                                Text(
                                    text = "Online",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaColors.tealSuccess,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Ready to Help",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = { onNavigate(MayaRoutes.SETTINGS) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                // AI Avatar & Hindi Greeting Speech Bubble Card matching reference
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = mayaColors.cyanGlow.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(88.dp)
                                .clip(CircleShape)
                                .background(mayaColors.cyanGlow.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResourceSafe(R.drawable.img_maya_avatar_1796449193854),
                                contentDescription = "Maya Holographic Avatar",
                                modifier = Modifier
                                    .size(82.dp)
                                    .clip(CircleShape)
                            )
                        }

                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(18.dp),
                            color = mayaColors.backgroundTop.copy(alpha = 0.85f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, mayaColors.cyanGlow.copy(alpha = 0.4f))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "नमस्ते! 🙏",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = mayaColors.cyanGlow,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "मैं हूँ MAYA... आपका AI साथी!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Waveform Visualizer & Large Tap to Talk Button Card matching reference
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (isEmergencyStopped) mayaColors.emergencyRed else mayaColors.cyanGlow,
                    contentPadding = PaddingValues(18.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VoiceWaveformVisualizer(
                            status = assistantStatus,
                            audioLevel = audioLevel
                        )

                        val subtitleText = when {
                            isEmergencyStopped -> "Automation & speech halted. Resume to talk."
                            partialTranscript.isNotBlank() && assistantStatus == AssistantStatus.LISTENING -> "\"$partialTranscript\""
                            !lastNotice.isNullOrBlank() -> lastNotice
                            else -> "या कहें: Hey Maya"
                        }

                        FilledTonalButton(
                            onClick = {
                                if (assistantStatus == AssistantStatus.LISTENING) {
                                    onStopMic()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) onMicClick() else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            enabled = !isEmergencyStopped,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("dashboard_tap_to_talk_button"),
                            shape = RoundedCornerShape(28.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (assistantStatus == AssistantStatus.LISTENING) mayaColors.tealSuccess else MaterialTheme.colorScheme.primary,
                                contentColor = if (assistantStatus == AssistantStatus.LISTENING) Color(0xFF021A14) else MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = if (assistantStatus == AssistantStatus.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = if (assistantStatus == AssistantStatus.LISTENING) "Listening... (Tap to Stop)" else "Tap to Talk",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = subtitleText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (assistantStatus == AssistantStatus.LISTENING) Color(0xFF021A14).copy(alpha = 0.8f) else MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }

                // 6 Grid Feature Cards
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardFeatureCard(
                            title = "AI CHAT",
                            subtitle = "Chat with Gemini",
                            icon = Icons.AutoMirrored.Filled.Chat,
                            accent = mayaColors.cyanGlow,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(MayaRoutes.CHAT) }
                        )
                        DashboardFeatureCard(
                            title = "PHONE CONTROL",
                            subtitle = "Call, Apps, More",
                            icon = Icons.Default.PhoneAndroid,
                            accent = mayaColors.tealSuccess,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(MayaRoutes.PHONE_CONTROL) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardFeatureCard(
                            title = "SCREEN VISION",
                            subtitle = "See & Understand",
                            icon = Icons.Default.RemoveRedEye,
                            accent = mayaColors.cyanGlow,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(MayaRoutes.SCREEN_VISION) }
                        )
                        DashboardFeatureCard(
                            title = "TASKS & REMINDERS",
                            subtitle = "Plan Your Day ($pendingTasksCount)",
                            icon = Icons.Default.TaskAlt,
                            accent = mayaColors.tealSuccess,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(MayaRoutes.TASKS) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardFeatureCard(
                            title = "MEMORY & HISTORY",
                            subtitle = "Remember Always",
                            icon = Icons.Default.Memory,
                            accent = Color(0xFFB388FF),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(MayaRoutes.MEMORY) }
                        )
                        DashboardFeatureCard(
                            title = "PERMISSIONS & SECURITY",
                            subtitle = "Your Privacy First",
                            icon = Icons.Default.Security,
                            accent = mayaColors.tealSuccess,
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate(MayaRoutes.PERMISSIONS_SECURITY) }
                        )
                    }
                }

                // Today's Briefing Panel matching reference
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⭐ Today's Briefing",
                                style = MaterialTheme.typography.titleMedium,
                                color = mayaColors.amberWarning,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { onNavigate(MayaRoutes.TASKS) }) {
                                Text("View All", color = mayaColors.cyanGlow)
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = mayaColors.cyanGlow)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.WbSunny, contentDescription = null, tint = mayaColors.amberWarning)
                                Column {
                                    Text("28°C", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Sunny", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = mayaColors.cyanGlow)
                                Column {
                                    Text(currentTimeStr.take(12), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text(currentTimeStr.drop(13), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.BatteryFull, contentDescription = null, tint = mayaColors.tealSuccess)
                                Column {
                                    Text("100%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Battery", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Red Emergency STOP Control matching reference
                EmergencyStopButton(
                    isEmergencyStopped = isEmergencyStopped,
                    onEmergencyStop = onEmergencyStop,
                    onResume = onResumeFromStop,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun DashboardFeatureCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(
        modifier = modifier,
        onClick = onClick,
        borderColor = accent.copy(alpha = 0.5f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = accent.copy(alpha = 0.8f)
            )
        }
    }
}
