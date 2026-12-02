package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VoiceChat
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.preferences.AssistantLanguage
import com.example.ui.MayaRoutes
import com.example.ui.components.AssistantStatus
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaOrb
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalMayaColors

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
                // Top Identity Bar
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
                            text = "NEURAL CORE • ${language.displayName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaColors.cyanGlow
                        )
                    }
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("dashboard_theme_toggle")
                    ) {
                        Icon(
                            imageVector = if (themeMode == AppThemeMode.LIGHT) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = "Toggle theme",
                            tint = mayaColors.cyanGlow
                        )
                    }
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

                // Central Animated AI Orb & Waveform HUD Card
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
                        StatusPill(status = assistantStatus)

                        MayaOrb(
                            status = assistantStatus,
                            audioLevel = audioLevel,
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
                            }
                        )

                        VoiceWaveformVisualizer(
                            status = assistantStatus,
                            audioLevel = audioLevel
                        )

                        val hudText = when {
                            isEmergencyStopped -> "Automation & speech halted. Tap Resume to restore Maya."
                            partialTranscript.isNotBlank() && assistantStatus == AssistantStatus.LISTENING -> "\"$partialTranscript\""
                            !lastNotice.isNullOrBlank() -> lastNotice
                            else -> "Tap the mic to speak in Hindi, Hinglish, or English."
                        }
                        Text(
                            text = hudText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        // Primary Mic + Emergency STOP Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledIconButton(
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
                                    .size(60.dp)
                                    .testTag("dashboard_mic_button"),
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (assistantStatus == AssistantStatus.LISTENING) mayaColors.tealSuccess else MaterialTheme.colorScheme.primary,
                                    contentColor = if (assistantStatus == AssistantStatus.LISTENING) Color(0xFF021A14) else MaterialTheme.colorScheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = if (assistantStatus == AssistantStatus.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                                    contentDescription = if (assistantStatus == AssistantStatus.LISTENING) "Stop listening" else "Start voice command",
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            EmergencyStopButton(
                                isEmergencyStopped = isEmergencyStopped,
                                onEmergencyStop = onEmergencyStop,
                                onResume = onResumeFromStop,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Quick Primary Modules Row (Chat & Voice Assistant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardModuleCard(
                        title = "AI Chat",
                        subtitle = "Gemini Hindi/Hinglish",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        accent = mayaColors.cyanGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_chat_card"),
                        onClick = { onNavigate(MayaRoutes.CHAT) }
                    )
                    DashboardModuleCard(
                        title = "Voice Mode",
                        subtitle = "Hey Maya & Hindi TTS",
                        icon = Icons.Default.VoiceChat,
                        accent = mayaColors.tealSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_voice_card"),
                        onClick = { onNavigate(MayaRoutes.VOICE) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardModuleCard(
                        title = "Phone Control",
                        subtitle = "Apps & Accessibility",
                        icon = Icons.Default.PhoneAndroid,
                        accent = mayaColors.blueGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_phone_control_card"),
                        onClick = { onNavigate(MayaRoutes.PHONE_CONTROL) }
                    )
                    DashboardModuleCard(
                        title = "Screen Vision",
                        subtitle = "OCR & Screen AI",
                        icon = Icons.Default.RemoveRedEye,
                        accent = mayaColors.cyanGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_screen_vision_card"),
                        onClick = { onNavigate(MayaRoutes.SCREEN_VISION) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardModuleCard(
                        title = "Memory",
                        subtitle = "Room History & Notes",
                        icon = Icons.Default.Memory,
                        accent = mayaColors.blueGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_memory_card"),
                        onClick = { onNavigate(MayaRoutes.MEMORY) }
                    )
                    DashboardModuleCard(
                        title = "Tasks ($pendingTasksCount)",
                        subtitle = "Reminders & AI Parse",
                        icon = Icons.Default.TaskAlt,
                        accent = mayaColors.tealSuccess,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_tasks_card"),
                        onClick = { onNavigate(MayaRoutes.TASKS) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DashboardModuleCard(
                        title = "Security",
                        subtitle = "Permissions & Guardrails",
                        icon = Icons.Default.Security,
                        accent = mayaColors.amberWarning,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_security_card"),
                        onClick = { onNavigate(MayaRoutes.PERMISSIONS_SECURITY) }
                    )
                    DashboardModuleCard(
                        title = "Diagnostics",
                        subtitle = "Logs & Engine Health",
                        icon = Icons.Default.BugReport,
                        accent = mayaColors.cyanGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_diagnostics_card"),
                        onClick = { onNavigate(MayaRoutes.DIAGNOSTICS) }
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun DashboardModuleCard(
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
        borderColor = accent.copy(alpha = 0.45f),
        contentPadding = PaddingValues(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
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
    }
}
