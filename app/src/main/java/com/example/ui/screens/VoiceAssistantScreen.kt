package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.AssistantStatus
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaOrb
import com.example.ui.components.MayaScreenHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.LocalMayaColors
import com.example.viewmodel.VoiceSessionState

@Composable
fun VoiceAssistantScreen(
    assistantStatus: AssistantStatus,
    audioLevel: Float,
    partialTranscript: String,
    voiceSession: VoiceSessionState,
    isSpeaking: Boolean,
    ttsStatusMessage: String,
    activeVoiceName: String,
    wakePhraseEnabled: Boolean,
    isVoiceServiceRunning: Boolean,
    isSpeechAvailable: Boolean,
    isEmergencyStopped: Boolean,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onToggleContinuousMode: (Boolean) -> Unit,
    onToggleWakeMonitor: (Boolean) -> Unit,
    onStopSpeaking: () -> Unit,
    onTestHindiVoice: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val mayaColors = LocalMayaColors.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) onStartListening()
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onToggleWakeMonitor(true)
    }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Voice Assistant",
                subtitle = "Hindi Female TTS & Speech Core",
                onBack = onBack,
                isEmergencyStopped = isEmergencyStopped,
                onEmergencyStop = onEmergencyStop,
                onResume = onResumeFromStop
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 660.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                                        onStopListening()
                                    } else if (hasMicPermission) {
                                        onStartListening()
                                    } else {
                                        micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            )

                            VoiceWaveformVisualizer(
                                status = assistantStatus,
                                audioLevel = audioLevel
                            )

                            if (!isSpeechAvailable) {
                                Text(
                                    text = "On-device SpeechRecognizer service is unavailable on this device/emulator. Use AI Chat or install Google Speech Services.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = mayaColors.amberWarning
                                )
                            }

                            Text(
                                text = when {
                                    partialTranscript.isNotBlank() && assistantStatus == AssistantStatus.LISTENING -> "\"$partialTranscript\""
                                    !voiceSession.statusNotice.isNullOrBlank() -> voiceSession.statusNotice
                                    else -> "Tap the microphone to talk to Maya in Hindi, Hinglish, or English."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledIconButton(
                                    onClick = {
                                        if (assistantStatus == AssistantStatus.LISTENING) {
                                            onStopListening()
                                        } else if (hasMicPermission) {
                                            onStartListening()
                                        } else {
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    enabled = !isEmergencyStopped,
                                    modifier = Modifier
                                        .size(64.dp)
                                        .testTag("voice_ptt_button"),
                                    shape = CircleShape,
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = if (assistantStatus == AssistantStatus.LISTENING) mayaColors.tealSuccess else MaterialTheme.colorScheme.primary,
                                        contentColor = if (assistantStatus == AssistantStatus.LISTENING) Color(0xFF021A14) else MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (assistantStatus == AssistantStatus.LISTENING) Icons.Default.Stop else Icons.Default.Mic,
                                        contentDescription = "Push to talk",
                                        modifier = Modifier.size(30.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = { if (isSpeaking) onStopSpeaking() else onTestHindiVoice() },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("voice_tts_toggle_button")
                                ) {
                                    Icon(
                                        imageVector = if (isSpeaking) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isSpeaking) "Mute Speech" else "Test Hindi Voice")
                                }
                            }
                        }
                    }

                    // Transcript & Reply Card
                    if (voiceSession.lastTranscript.isNotBlank() || voiceSession.lastSpokenReply.isNotBlank()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (voiceSession.lastTranscript.isNotBlank()) {
                                    Text(
                                        text = "LAST HEARD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mayaColors.tealSuccess
                                    )
                                    Text(
                                        text = voiceSession.lastTranscript,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                if (voiceSession.lastSpokenReply.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "MAYA RESPONSE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mayaColors.cyanGlow
                                    )
                                    Text(
                                        text = voiceSession.lastSpokenReply,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                            }
                        }
                    }

                    // Conversation Mode + TTS Status
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Voice Conversation Loop",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Automatically re-opens mic after Maya finishes speaking.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = voiceSession.continuousConversation,
                                    onCheckedChange = { enabled ->
                                        if (enabled && !hasMicPermission) {
                                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            onToggleContinuousMode(enabled)
                                            if (enabled) onStartListening()
                                        }
                                    },
                                    enabled = !isEmergencyStopped,
                                    modifier = Modifier.testTag("voice_continuous_switch")
                                )
                            }

                            Text(
                                text = "TTS Engine: $ttsStatusMessage" +
                                    if (activeVoiceName.isNotBlank()) "\nActive Voice: $activeVoiceName" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Wake Phrase "Hey Maya" Architecture & Honest Disclosure
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = mayaColors.amberWarning.copy(alpha = 0.55f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = mayaColors.amberWarning
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "\"Hey Maya\" Foreground Voice Service",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (isVoiceServiceRunning) "Foreground service active (notification visible)" else "Foreground service standby",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isVoiceServiceRunning) mayaColors.tealSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = wakePhraseEnabled && isVoiceServiceRunning,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            if (!hasMicPermission) {
                                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onToggleWakeMonitor(true)
                                            }
                                        } else {
                                            onToggleWakeMonitor(false)
                                        }
                                    },
                                    enabled = !isEmergencyStopped,
                                    modifier = Modifier.testTag("voice_foreground_service_switch")
                                )
                            }

                            Text(
                                text = "Honest Architecture Note: Android 14+ restricts silent background microphone access. True always-on hardware \"Hey Maya\" hotword detection while the screen is off requires OEM/DSP integration or a dedicated offline wake-word SDK (e.g. Porcupine). Enabling this toggle runs a compliant Android 14 microphone foreground service with a persistent notification and Emergency STOP button.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { context.startActivity(intent) }
                                        .onFailure {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Default.BatteryAlert, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Review Battery Optimization Settings")
                            }
                        }
                    }
                }
            }
        }
    }
}
