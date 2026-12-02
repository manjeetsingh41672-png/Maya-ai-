package com.example.safety

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ActionRiskLevel(val label: String) {
    LOW("Low Risk • Auto-Allowed"),
    MEDIUM("Medium Risk • Confirmation Required"),
    HIGH("High Risk • Explicit Approval Required"),
    PROHIBITED("Prohibited • Permanently Blocked")
}

data class PendingAutomationAction(
    val id: String,
    val title: String,
    val description: String,
    val riskLevel: ActionRiskLevel,
    val actionType: String,
    val target: String
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String
)

data class CommandExecutionOutcome(
    val executed: Boolean,
    val requiresConfirmation: Boolean = false,
    val pendingAction: PendingAutomationAction? = null,
    val statusMessage: String
)

object SafetyController {
    private val _isEmergencyStopped = MutableStateFlow(false)
    val isEmergencyStopped: StateFlow<Boolean> = _isEmergencyStopped.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingAutomationAction?>(null)
    val pendingAction: StateFlow<PendingAutomationAction?> = _pendingAction.asStateFlow()

    private val _lastStopTimestamp = MutableStateFlow<Long?>(null)
    val lastStopTimestamp: StateFlow<Long?> = _lastStopTimestamp.asStateFlow()

    fun triggerEmergencyStop() {
        _isEmergencyStopped.value = true
        _pendingAction.value = null
        _lastStopTimestamp.value = System.currentTimeMillis()
    }

    fun resumeAutomation() {
        _isEmergencyStopped.value = false
    }

    fun requestConfirmation(action: PendingAutomationAction) {
        if (_isEmergencyStopped.value) return
        _pendingAction.value = action
    }

    fun clearPendingAction() {
        _pendingAction.value = null
    }
}

object CommandRouter {

    private val prohibitedKeywords = listOf(
        "delete file", "wipe", "format", "rm -rf", "shell", "su ", "root",
        "install apk", "uninstall", "pay ", "upi", "transfer money", "purchase",
        "send sms", "send whatsapp", "send message silently", "change pin",
        "disable lock", "device admin", "adb "
    )

    fun isProhibitedCommand(rawText: String): Boolean {
        val lower = rawText.lowercase()
        return prohibitedKeywords.any { lower.contains(it) }
    }

    fun getInstalledLauncherApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = info.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
                InstalledAppInfo(label = label, packageName = pkg)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    fun openAppByName(context: Context, appQuery: String): CommandExecutionOutcome {
        if (SafetyController.isEmergencyStopped.value) {
            return CommandExecutionOutcome(false, statusMessage = "Blocked: Emergency STOP is active. Resume Maya first.")
        }
        val apps = getInstalledLauncherApps(context)
        val q = appQuery.trim().lowercase()
        val match = apps.firstOrNull { it.label.lowercase() == q }
            ?: apps.firstOrNull { it.label.lowercase().contains(q) }
            ?: apps.firstOrNull { it.packageName.lowercase().contains(q) }
            ?: return CommandExecutionOutcome(false, statusMessage = "No installed app matched \"$appQuery\".")

        val launchIntent = context.packageManager.getLaunchIntentForPackage(match.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return CommandExecutionOutcome(false, statusMessage = "${match.label} cannot be launched directly.")

        context.startActivity(launchIntent)
        return CommandExecutionOutcome(true, statusMessage = "Opened ${match.label}.")
    }

    fun openSupportedSettings(context: Context, target: String): CommandExecutionOutcome {
        if (SafetyController.isEmergencyStopped.value) {
            return CommandExecutionOutcome(false, statusMessage = "Blocked: Emergency STOP is active.")
        }
        val q = target.lowercase()
        val action = when {
            q.contains("wifi") || q.contains("wi-fi") -> Settings.ACTION_WIFI_SETTINGS
            q.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS
            q.contains("display") || q.contains("brightness") -> Settings.ACTION_DISPLAY_SETTINGS
            q.contains("sound") || q.contains("volume") -> Settings.ACTION_SOUND_SETTINGS
            q.contains("battery") -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            q.contains("accessibility") -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            q.contains("notification") -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply {
            if (action == Settings.ACTION_APP_NOTIFICATION_SETTINGS) {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            CommandExecutionOutcome(true, statusMessage = "Opened system settings ($target).")
        }.getOrElse {
            val fallback = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
            CommandExecutionOutcome(true, statusMessage = "Opened main Android Settings.")
        }
    }

    fun setFlashlight(context: Context, enabled: Boolean): CommandExecutionOutcome {
        if (SafetyController.isEmergencyStopped.value) {
            return CommandExecutionOutcome(false, statusMessage = "Blocked: Emergency STOP is active.")
        }
        return runCatching {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val torchCameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return CommandExecutionOutcome(false, statusMessage = "No flashlight hardware found on this device.")
            cm.setTorchMode(torchCameraId, enabled)
            CommandExecutionOutcome(
                executed = true,
                statusMessage = if (enabled) "Flashlight turned ON." else "Flashlight turned OFF."
            )
        }.getOrElse { e ->
            CommandExecutionOutcome(false, statusMessage = "Flashlight unavailable: ${e.localizedMessage}")
        }
    }

    fun openAppDetailsSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
