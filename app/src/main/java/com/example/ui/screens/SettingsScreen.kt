package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AssistantLanguage
import com.example.data.preferences.UserPreferences
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaScreenHeader
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalMayaColors
import com.example.voice.TtsVoiceOption

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    availableVoices: List<TtsVoiceOption>,
    activeVoiceName: String,
    isEmergencyStopped: Boolean,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectVoice: (String) -> Unit,
    onRateChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onTestVoice: () -> Unit,
    onSaveCustomProxyUrl: (String) -> Unit,
    onResetOnboarding: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var proxyInput by remember(preferences.customProxyUrl) { mutableStateOf(preferences.customProxyUrl) }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Settings",
                subtitle = "Language, Voice, Theme & AI Core",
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
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Language Preferences
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Assistant Language", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AssistantLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = preferences.preferredLanguage == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        label = { Text(lang.displayName) }
                                    )
                                }
                            }
                        }
                    }

                    // Theme Mode
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Interface Theme", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = preferences.themeMode == mode,
                                        onClick = { onSelectTheme(mode) },
                                        label = {
                                            Text(
                                                when (mode) {
                                                    AppThemeMode.DARK -> "Dark Futuristic"
                                                    AppThemeMode.LIGHT -> "Light Glacier"
                                                    AppThemeMode.SYSTEM -> "Follow System"
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }

                    // Hindi Female Voice & TTS Tuning
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Hindi Female Voice & Speech Tuning", style = MaterialTheme.typography.titleMedium)
                            Text("Speech Rate: ${String.format("%.2fx", preferences.ttsSpeechRate)}", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = preferences.ttsSpeechRate,
                                onValueChange = onRateChange,
                                valueRange = 0.6f..1.5f
                            )
                            Text("Voice Pitch: ${String.format("%.2f", preferences.ttsPitch)}", style = MaterialTheme.typography.bodySmall)
                            Slider(
                                value = preferences.ttsPitch,
                                onValueChange = onPitchChange,
                                valueRange = 0.75f..1.35f
                            )

                            if (availableVoices.isEmpty()) {
                                Text(
                                    text = "Using system default Hindi/Indian TTS voice.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text("Detected Hindi / Indian Voices:", style = MaterialTheme.typography.labelMedium)
                                availableVoices.take(6).forEach { voice ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = (preferences.selectedTtsVoiceName.ifBlank { activeVoiceName }) == voice.name,
                                            onClick = { onSelectVoice(voice.name) }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(voice.label, style = MaterialTheme.typography.bodySmall)
                                            Text(
                                                text = voice.name,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            Button(onClick = onTestVoice, modifier = Modifier.fillMaxWidth()) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Test Selected Voice")
                            }
                        }
                    }

                    // AI Backend & Security Architecture
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = mayaColors.tealSuccess) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CloudDone, contentDescription = null, tint = mayaColors.tealSuccess)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Gemini AI Core Configuration", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "Active Engine: Firebase AI Logic (gemini-3.8-flash) protected by Firebase App Check. No API key is hardcoded in the Android APK.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = proxyInput,
                                onValueChange = { proxyInput = it },
                                modifier = Modifier.fillMaxWidth(),
                                label = { Text("Optional Self-Hosted Proxy URL (Advanced)") },
                                placeholder = { Text("https://your-backend.example.com/maya") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp)
                            )
                            OutlinedButton(
                                onClick = { onSaveCustomProxyUrl(proxyInput) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Save Proxy Preference")
                            }
                        }
                    }

                    // Onboarding Reset
                    OutlinedButton(
                        onClick = onResetOnboarding,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Replay Welcome & Onboarding")
                    }
                }
            }
        }
    }
}
