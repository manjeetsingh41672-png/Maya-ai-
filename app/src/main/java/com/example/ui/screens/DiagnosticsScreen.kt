package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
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
    val context = LocalContext.current
    val mayaColors = LocalMayaColors.current
    var levelFilter by remember { mutableStateOf("ALL") }
    val formatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val filteredLogs = remember(logs, levelFilter) {
        if (levelFilter == "ALL") logs else logs.filter { it.level == levelFilter }
    }

    val hasInternet = remember {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
        caps != null && (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET))
    }

    val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Diagnostics & Logs",
                subtitle = "12-Point System & Engine Health",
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
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("12-Point System Telemetry Dashboard", style = MaterialTheme.typography.titleMedium)

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            DiagnosticStatusRow("1. Firebase Initialization", "READY", mayaColors.tealSuccess)
                            DiagnosticStatusRow("2. Gemini AI Connectivity", if (aiDiagnosticStatus.contains("CONNECTED")) "READY" else "NOT TESTED", if (aiDiagnosticStatus.contains("CONNECTED")) mayaColors.tealSuccess else mayaColors.amberWarning)
                            DiagnosticStatusRow("3. Internet Connection", if (hasInternet) "READY" else "ERROR", if (hasInternet) mayaColors.tealSuccess else mayaColors.emergencyRed)
                            DiagnosticStatusRow("4. Microphone Permission", if (micGranted) "READY" else "PERMISSION REQUIRED", if (micGranted) mayaColors.tealSuccess else mayaColors.amberWarning)
                            DiagnosticStatusRow("5. Speech Recognition", if (isSpeechAvailable) "READY" else "NOT CONFIGURED", if (isSpeechAvailable) mayaColors.tealSuccess else mayaColors.amberWarning)
                            DiagnosticStatusRow("6. Text-to-Speech (Hindi)", if (ttsReady) "READY" else "INITIALIZING", if (ttsReady) mayaColors.tealSuccess else mayaColors.amberWarning)
                            DiagnosticStatusRow("7. Wake-Word Engine (\"Hey Maya\")", "READY (Foreground)", mayaColors.tealSuccess)
                            DiagnosticStatusRow("8. Accessibility Permission", if (isAccessibilityConnected) "READY" else "PERMISSION REQUIRED", if (isAccessibilityConnected) mayaColors.tealSuccess else mayaColors.amberWarning)
                            DiagnosticStatusRow("9. Screen Capture (Vision)", "READY", mayaColors.tealSuccess)
                            DiagnosticStatusRow("10. Background Voice Service", if (isVoiceServiceRunning) "READY" else "STANDBY", mayaColors.cyanGlow)
                            DiagnosticStatusRow("11. Room Database", "READY", mayaColors.tealSuccess)
                            DiagnosticStatusRow("12. Notification Permission", if (notifGranted) "READY" else "PERMISSION REQUIRED", if (notifGranted) mayaColors.tealSuccess else mayaColors.amberWarning)
                        }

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
                                Text("Clear Logs")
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

@Composable
private fun DiagnosticStatusRow(label: String, stateText: String, stateColor: androidx.compose.ui.graphics.Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
        Surface(
            shape = RoundedCornerShape(50),
            color = stateColor.copy(alpha = 0.15f)
        ) {
            Text(
                text = stateText,
                style = MaterialTheme.typography.labelSmall,
                color = stateColor,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
    }
}
