package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.data.local.DiagnosticLogEntity
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaScreenHeader
import com.example.ui.theme.LocalMayaColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsScreen(
    logs: List<DiagnosticLogEntity>,
    aiDiagnosticStatus: String,
    isTestingAi: Boolean,
    ttsReady: Boolean,
    isSpeechAvailable: Boolean,
    isAccessibilityConnected: Boolean,
    isVoiceServiceRunning: Boolean,
    isEmergencyStopped: Boolean,
    onTestGemini: () -> Unit,
    onClearLogs: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    var levelFilter by remember { mutableStateOf("ALL") }
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val filteredLogs = remember(logs, levelFilter) {
        if (levelFilter == "ALL") logs else logs.filter { it.level == levelFilter }
    }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Diagnostics & Logs",
                subtitle = "System Telemetry & Engine Health",
                onBack = onBack,
                isEmergencyStopped = isEmergencyStopped,
                onEmergencyStop = onEmergencyStop,
                onResume = onResumeFromStop
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 700.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Engine & Service Health", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "• Gemini Core: $aiDiagnosticStatus\n" +
                                "• Hindi TTS Engine: ${if (ttsReady) "READY" else "INITIALIZING"}\n" +
                                "• SpeechRecognizer: ${if (isSpeechAvailable) "AVAILABLE" else "UNAVAILABLE"}\n" +
                                "• AccessibilityService: ${if (isAccessibilityConnected) "CONNECTED" else "DISCONNECTED"}\n" +
                                "• Foreground Voice Service: ${if (isVoiceServiceRunning) "ACTIVE" else "STANDBY"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onTestGemini,
                                enabled = !isTestingAi,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("diagnostics_test_gemini_button")
                            ) {
                                if (isTestingAi) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Icon(Icons.Default.NetworkCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Test Gemini Core")
                            }
                            OutlinedButton(onClick = onClearLogs) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear")
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL", "INFO", "WARN", "ERROR").forEach { lvl ->
                        FilterChip(
                            selected = levelFilter == lvl,
                            onClick = { levelFilter = lvl },
                            label = { Text(lvl, style = MaterialTheme.typography.bodySmall) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredLogs.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "No diagnostic logs recorded for this filter.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(filteredLogs, key = { it.id }) { log ->
                            val color = when (log.level) {
                                "ERROR" -> mayaColors.emergencyRed
                                "WARN" -> mayaColors.amberWarning
                                else -> mayaColors.cyanGlow
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                borderColor = color.copy(alpha = 0.4f),
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "[${formatter.format(Date(log.timestamp))}] ${log.level} • ${log.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = color
                                    )
                                    Text(
                                        text = log.message,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
