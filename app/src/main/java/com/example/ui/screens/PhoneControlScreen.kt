package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.safety.InstalledAppInfo
import com.example.safety.PendingAutomationAction
import com.example.ui.components.GlassCard
import com.example.ui.components.MayaBackground
import com.example.ui.components.MayaScreenHeader
import com.example.ui.theme.LocalMayaColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PhoneControlScreen(
    installedApps: List<InstalledAppInfo>,
    automationStatus: String,
    flashlightOn: Boolean,
    isAccessibilityConnected: Boolean,
    screenReaderText: List<String>,
    pendingAction: PendingAutomationAction?,
    isEmergencyStopped: Boolean,
    onRunCommand: (String) -> Unit,
    onLaunchApp: (InstalledAppInfo) -> Unit,
    onOpenSettings: (String) -> Unit,
    onToggleFlashlight: () -> Unit,
    onRequestAccessibilityAction: (String, String) -> Unit,
    onConfirmPending: () -> Unit,
    onDismissPending: () -> Unit,
    onRefreshApps: () -> Unit,
    onEmergencyStop: () -> Unit,
    onResumeFromStop: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val mayaColors = LocalMayaColors.current
    var commandInput by remember { mutableStateOf("") }
    var tapTargetInput by remember { mutableStateOf("") }
    var showAccessibilityConsentDialog by remember { mutableStateOf(false) }

    if (pendingAction != null) {
        AlertDialog(
            onDismissRequest = onDismissPending,
            title = { Text("Approve Automation Action") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = pendingAction.riskLevel.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaColors.amberWarning
                    )
                    Text(pendingAction.title, style = MaterialTheme.typography.titleMedium)
                    Text(pendingAction.description, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = onConfirmPending, modifier = Modifier.testTag("confirm_automation_button")) {
                    Text("Approve & Run")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPending) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showAccessibilityConsentDialog) {
        AlertDialog(
            onDismissRequest = { showAccessibilityConsentDialog = false },
            title = { Text("Maya Accessibility Consent") },
            text = {
                Text(
                    "Maya AI uses Android AccessibilityService ONLY when you trigger an action to read visible screen labels, scroll, or tap a button you confirm. It never bypasses lock screens, permission prompts, or runs silent actions. You can revoke it anytime in Android Settings."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccessibilityConsentDialog = false
                        context.startActivity(
                            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                ) {
                    Text("Open Accessibility Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAccessibilityConsentDialog = false }) {
                    Text("Not Now")
                }
            }
        )
    }

    MayaBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            MayaScreenHeader(
                title = "Phone Control",
                subtitle = "Validated Command Router & Automation",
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
                    // Status Card
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isEmergencyStopped) mayaColors.emergencyRed else mayaColors.cyanGlow
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "COMMAND ROUTER STATUS",
                                style = MaterialTheme.typography.labelSmall,
                                color = mayaColors.cyanGlow
                            )
                            Text(
                                text = automationStatus,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    // Natural Language Command Input
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Execute Voice / Text Command", style = MaterialTheme.typography.titleMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = commandInput,
                                    onValueChange = { commandInput = it },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("command_router_input"),
                                    placeholder = { Text("e.g. \"WiFi settings kholo\" or \"Flashlight on\"") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                IconButton(
                                    onClick = {
                                        val cmd = commandInput
                                        commandInput = ""
                                        onRunCommand(cmd)
                                    },
                                    enabled = commandInput.isNotBlank() && !isEmergencyStopped,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("command_router_send")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Run command")
                                }
                            }
                        }
                    }

                    // Official Android API Quick Controls
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Supported Device Controls (Official APIs)", style = MaterialTheme.typography.titleMedium)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = onToggleFlashlight,
                                    enabled = !isEmergencyStopped,
                                    modifier = Modifier.testTag("control_flashlight_button")
                                ) {
                                    Icon(
                                        if (flashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (flashlightOn) "Flashlight ON" else "Flashlight OFF")
                                }
                                AssistChip(
                                    onClick = { onOpenSettings("wifi") },
                                    label = { Text("Wi-Fi Settings") },
                                    leadingIcon = { Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                AssistChip(
                                    onClick = { onOpenSettings("bluetooth") },
                                    label = { Text("Bluetooth") },
                                    leadingIcon = { Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                AssistChip(
                                    onClick = { onOpenSettings("display") },
                                    label = { Text("Display") },
                                    leadingIcon = { Icon(Icons.Default.Brightness6, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                AssistChip(
                                    onClick = { onOpenSettings("settings") },
                                    label = { Text("All Settings") },
                                    leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }

                    // AccessibilityService Card
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isAccessibilityConnected) mayaColors.tealSuccess else mayaColors.amberWarning
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.AccessibilityNew,
                                    contentDescription = null,
                                    tint = if (isAccessibilityConnected) mayaColors.tealSuccess else mayaColors.amberWarning
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Accessibility Automation", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = if (isAccessibilityConnected) "Connected (User-Consented)" else "Not enabled in Android Settings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isAccessibilityConnected) mayaColors.tealSuccess else mayaColors.amberWarning
                                    )
                                }
                                OutlinedButton(onClick = { showAccessibilityConsentDialog = true }) {
                                    Text(if (isAccessibilityConnected) "Manage" else "Enable")
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onRequestAccessibilityAction("READ_SCREEN", "") },
                                    enabled = !isEmergencyStopped
                                ) {
                                    Text("Read Screen Text")
                                }
                                OutlinedButton(
                                    onClick = { onRequestAccessibilityAction("SCROLL_DOWN", "down") },
                                    enabled = !isEmergencyStopped
                                ) {
                                    Text("Scroll Down")
                                }
                                OutlinedButton(
                                    onClick = { onRequestAccessibilityAction("SCROLL_UP", "up") },
                                    enabled = !isEmergencyStopped
                                ) {
                                    Text("Scroll Up")
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = tapTargetInput,
                                    onValueChange = { tapTargetInput = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Button/text label to tap") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                Button(
                                    onClick = { onRequestAccessibilityAction("TAP_ELEMENT", tapTargetInput) },
                                    enabled = tapTargetInput.isNotBlank() && !isEmergencyStopped
                                ) {
                                    Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Tap")
                                }
                            }

                            if (screenReaderText.isNotEmpty()) {
                                Text(
                                    text = "Last Visible Text (${screenReaderText.size} nodes): " + screenReaderText.take(8).joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Installed Launcher Apps
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Apps, contentDescription = null, tint = mayaColors.cyanGlow)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Installed Apps (${installedApps.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onRefreshApps) { Text("Refresh") }
                            }

                            if (installedApps.isEmpty()) {
                                Text(
                                    text = "No external launcher apps discovered.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    installedApps.take(18).forEach { app ->
                                        AssistChip(
                                            onClick = { onLaunchApp(app) },
                                            enabled = !isEmergencyStopped,
                                            label = {
                                                Text(
                                                    text = app.label,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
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
}
