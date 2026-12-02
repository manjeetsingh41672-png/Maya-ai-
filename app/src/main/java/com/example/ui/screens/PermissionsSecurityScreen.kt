package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.safety.CommandRouter
import com.example.ui.components.EmergencyStopButton
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaScreenHeader
import com.example.ui.theme.LocalMayaColors

@Composable
fun PermissionsSecurityScreen(
    isAccessibilityConnected: Boolean,
    sensitiveMemoryConsent: Boolean,
    isEmergencyStopped: Boolean,
    onSensitiveConsentChanged: (Boolean) -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val mayaColors = LocalMayaColors.current

    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var notifGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
    val ignoringBattery = powerManager.isIgnoringBatteryOptimizations(context.packageName)

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { micGranted = it }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { notifGranted = it }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Permissions & Security",
                subtitle = "Safety Guardrails & Emergency Control",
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
                    // Emergency Stop Master Card
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isEmergencyStopped) mayaColors.emergencyRed else mayaColors.tealSuccess
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Shield,
                                    contentDescription = null,
                                    tint = if (isEmergencyStopped) mayaColors.emergencyRed else mayaColors.tealSuccess
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isEmergencyStopped) "EMERGENCY STOP ACTIVE" else "SAFETY GUARDRAILS ARMED",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Activating Emergency STOP immediately stops assistant speech, cancels AI requests, clears pending automation, and locks all Accessibility taps & scrolls until you manually resume.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            EmergencyStopButton(
                                isEmergencyStopped = isEmergencyStopped,
                                onEmergencyStop = onEmergencyStop,
                                onResume = onResumeFromStop,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Permissions Checklist
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Android Permissions Status", style = MaterialTheme.typography.titleMedium)

                            PermissionRow(
                                name = "Microphone (RECORD_AUDIO)",
                                description = "Required for Hindi/English speech recognition & Voice Mode.",
                                granted = micGranted,
                                actionLabel = if (micGranted) "Granted" else "Grant",
                                onAction = {
                                    if (!micGranted) micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    else CommandRouter.openAppDetailsSettings(context)
                                }
                            )

                            PermissionRow(
                                name = "Notifications (POST_NOTIFICATIONS)",
                                description = "Shows visible active indicator for Foreground Voice & Screen Vision services.",
                                granted = notifGranted,
                                actionLabel = if (notifGranted) "Granted" else "Grant",
                                onAction = {
                                    if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        CommandRouter.openSupportedSettings(context, "notification")
                                    }
                                }
                            )

                            PermissionRow(
                                name = "Accessibility Service",
                                description = "Optional. Used only with consent for screen reading, approved scrolling, and approved taps.",
                                granted = isAccessibilityConnected,
                                actionLabel = if (isAccessibilityConnected) "Active" else "Enable",
                                onAction = {
                                    context.startActivity(
                                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            )

                            PermissionRow(
                                name = "Battery Optimization Exemption",
                                description = if (ignoringBattery) "Unrestricted background behavior enabled." else "Android may restrict background voice monitoring.",
                                granted = ignoringBattery,
                                actionLabel = "Settings",
                                onAction = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            )
                        }
                    }

                    // Sensitive Memory Consent
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Sensitive Memory Consent", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Allow storing personal notes flagged as sensitive in your local Room database.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = sensitiveMemoryConsent,
                                onCheckedChange = onSensitiveConsentChanged,
                                modifier = Modifier.testTag("sensitive_memory_consent_switch")
                            )
                        }
                    }

                    // Action Safety Tiers & Hard Blocks
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = mayaColors.emergencyRed.copy(alpha = 0.6f)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Block, contentDescription = null, tint = mayaColors.emergencyRed)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Strict Action Policy", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                text = "• LOW RISK (Auto after permission): Open apps, open settings, toggle flashlight, create tasks.\n" +
                                    "• MEDIUM RISK (Confirmation dialog): Read visible screen text, scroll screen.\n" +
                                    "• HIGH RISK (Explicit approval): Tap UI element by label.\n" +
                                    "• NEVER ALLOWED (Hard-blocked): Silent file deletion, silent messaging, purchases/UPI payments, installing apps, changing security/lock settings, shell commands, or Device Admin.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    name: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    val mayaColors = LocalMayaColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = if (granted) "STATUS: GRANTED / ACTIVE" else "STATUS: NOT GRANTED",
                style = MaterialTheme.typography.labelSmall,
                color = if (granted) mayaColors.tealSuccess else mayaColors.amberWarning
            )
        }
        if (granted) {
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        } else {
            Button(onClick = onAction) { Text(actionLabel) }
        }
    }
}
