package com.example.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DiagnosticsScreen
import com.example.ui.screens.MemoryScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionsSecurityScreen
import com.example.ui.screens.PhoneControlScreen
import com.example.ui.screens.ScreenVisionScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.AppThemeMode
import com.example.viewmodel.MayaViewModel

@Composable
fun MayaAppNavigation(viewModel: MayaViewModel) {
    val navController = rememberNavController()
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val assistantStatus by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val micRmsLevel by viewModel.micRmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val isEmergencyStopped by viewModel.isEmergencyStopped.collectAsStateWithLifecycle()
    val voiceSession by viewModel.voiceSession.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val ttsReady by viewModel.ttsReady.collectAsStateWithLifecycle()
    val availableTtsVoices by viewModel.availableTtsVoices.collectAsStateWithLifecycle()
    val activeTtsVoiceName by viewModel.activeTtsVoiceName.collectAsStateWithLifecycle()
    val ttsStatusMessage by viewModel.ttsStatusMessage.collectAsStateWithLifecycle()
    val isVoiceServiceRunning by viewModel.isVoiceServiceRunning.collectAsStateWithLifecycle()
    val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
    val automationStatus by viewModel.automationStatus.collectAsStateWithLifecycle()
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val isAccessibilityConnected by viewModel.isAccessibilityConnected.collectAsStateWithLifecycle()
    val screenReaderText by viewModel.screenReaderText.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val isCaptureActive by viewModel.isCaptureActive.collectAsStateWithLifecycle()
    val capturedBitmap by viewModel.capturedBitmap.collectAsStateWithLifecycle()
    val captureError by viewModel.captureError.collectAsStateWithLifecycle()
    val visionUiState by viewModel.visionUiState.collectAsStateWithLifecycle()
    val historySearchQuery by viewModel.historySearchQuery.collectAsStateWithLifecycle()
    val searchableMessages by viewModel.searchableMessages.collectAsStateWithLifecycle()
    val searchableMemories by viewModel.searchableMemories.collectAsStateWithLifecycle()
    val tasks by viewModel.tasks.collectAsStateWithLifecycle()
    val diagnosticLogs by viewModel.diagnosticLogs.collectAsStateWithLifecycle()
    val aiDiagnosticStatus by viewModel.aiDiagnosticStatus.collectAsStateWithLifecycle()
    val isTestingAi by viewModel.isTestingAi.collectAsStateWithLifecycle()

    LaunchedEffect(preferences.onboardingCompleted) {
        if (preferences.onboardingCompleted && navController.currentDestination?.route == MayaRoutes.ONBOARDING) {
            navController.navigate(MayaRoutes.DASHBOARD) {
                popUpTo(MayaRoutes.ONBOARDING) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = if (preferences.onboardingCompleted) MayaRoutes.DASHBOARD else MayaRoutes.ONBOARDING
    ) {
        composable(MayaRoutes.ONBOARDING) {
            OnboardingScreen(
                selectedLanguage = preferences.preferredLanguage,
                onSelectLanguage = viewModel::setLanguage,
                onTestHindiVoice = viewModel::testHindiVoice,
                onContinue = {
                    viewModel.completeOnboarding()
                    navController.navigate(MayaRoutes.DASHBOARD) {
                        popUpTo(MayaRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(MayaRoutes.DASHBOARD) {
            DashboardScreen(
                assistantStatus = assistantStatus,
                audioLevel = micRmsLevel,
                language = preferences.preferredLanguage,
                themeMode = preferences.themeMode,
                isEmergencyStopped = isEmergencyStopped,
                partialTranscript = partialTranscript,
                lastNotice = voiceSession.statusNotice,
                pendingTasksCount = tasks.count { !it.isCompleted },
                onToggleTheme = {
                    val next = if (preferences.themeMode == AppThemeMode.LIGHT) AppThemeMode.DARK else AppThemeMode.LIGHT
                    viewModel.setThemeMode(next)
                },
                onMicClick = { viewModel.startVoiceCapture() },
                onStopMic = viewModel::stopVoiceCapture,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onNavigate = { route -> navController.navigate(route) }
            )
        }

        composable(MayaRoutes.CHAT) {
            ChatScreen(
                messages = chatMessages,
                streamState = chatStreamState,
                selectedLanguage = preferences.preferredLanguage,
                isEmergencyStopped = isEmergencyStopped,
                onSelectLanguage = viewModel::setLanguage,
                onSendMessage = { text, bmp -> viewModel.sendChatMessage(text, bmp) },
                onSpeakText = { text -> viewModel.speakText(text) },
                onSaveToMemory = { text ->
                    viewModel.addMemory(
                        title = "Saved Chat Insight",
                        content = text.take(280),
                        category = "Chat",
                        isSensitive = false
                    )
                },
                onClearError = viewModel::clearChatError,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.VOICE) {
            VoiceAssistantScreen(
                assistantStatus = assistantStatus,
                audioLevel = micRmsLevel,
                partialTranscript = partialTranscript,
                voiceSession = voiceSession,
                isSpeaking = isSpeaking,
                ttsStatusMessage = ttsStatusMessage,
                activeVoiceName = activeTtsVoiceName,
                wakePhraseEnabled = preferences.wakePhraseMonitorEnabled,
                isVoiceServiceRunning = isVoiceServiceRunning,
                isSpeechAvailable = viewModel.isSpeechRecognizerAvailable(),
                isEmergencyStopped = isEmergencyStopped,
                onStartListening = { viewModel.startVoiceCapture() },
                onStopListening = viewModel::stopVoiceCapture,
                onToggleContinuousMode = viewModel::toggleContinuousVoiceMode,
                onToggleWakeMonitor = viewModel::toggleWakePhraseMonitor,
                onStopSpeaking = viewModel::stopSpeaking,
                onTestHindiVoice = viewModel::testHindiVoice,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.PHONE_CONTROL) {
            PhoneControlScreen(
                installedApps = installedApps,
                automationStatus = automationStatus,
                flashlightOn = flashlightOn,
                isAccessibilityConnected = isAccessibilityConnected || viewModel.isAccessibilityEnabledInSystem(),
                screenReaderText = screenReaderText,
                pendingAction = pendingAction,
                isEmergencyStopped = isEmergencyStopped,
                onRunCommand = viewModel::runManualCommand,
                onLaunchApp = viewModel::launchInstalledApp,
                onOpenSettings = viewModel::openSystemSettings,
                onToggleFlashlight = viewModel::toggleFlashlight,
                onRequestAccessibilityAction = viewModel::requestAccessibilityAction,
                onConfirmPending = viewModel::confirmPendingAction,
                onDismissPending = viewModel::dismissPendingAction,
                onRefreshApps = viewModel::refreshInstalledApps,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.SCREEN_VISION) {
            ScreenVisionScreen(
                isCaptureActive = isCaptureActive,
                capturedBitmap = capturedBitmap,
                captureError = captureError,
                visionUiState = visionUiState,
                isEmergencyStopped = isEmergencyStopped,
                onAnalyzeBitmap = viewModel::analyzeScreenVision,
                onClearVision = viewModel::clearScreenVision,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.MEMORY) {
            MemoryScreen(
                searchQuery = historySearchQuery,
                messages = searchableMessages,
                memories = searchableMemories,
                sensitiveMemoryConsent = preferences.sensitiveMemoryConsent,
                isEmergencyStopped = isEmergencyStopped,
                onSearchChange = viewModel::updateHistorySearch,
                onAddMemory = viewModel::addMemory,
                onDeleteMemory = viewModel::deleteMemory,
                onDeleteMessage = viewModel::deleteMessage,
                onClearHistory = viewModel::clearAllChatHistory,
                onClearMemories = viewModel::clearAllMemories,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.TASKS) {
            TasksScreen(
                tasks = tasks,
                isEmergencyStopped = isEmergencyStopped,
                onAddTask = viewModel::addTask,
                onSmartTaskWithAi = viewModel::createSmartTaskWithAi,
                onToggleCompleted = viewModel::toggleTaskCompleted,
                onDeleteTask = viewModel::deleteTask,
                onClearCompleted = viewModel::clearCompletedTasks,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.PERMISSIONS_SECURITY) {
            PermissionsSecurityScreen(
                isAccessibilityConnected = isAccessibilityConnected || viewModel.isAccessibilityEnabledInSystem(),
                sensitiveMemoryConsent = preferences.sensitiveMemoryConsent,
                isEmergencyStopped = isEmergencyStopped,
                onSensitiveConsentChanged = viewModel::setSensitiveMemoryConsent,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.SETTINGS) {
            SettingsScreen(
                preferences = preferences,
                availableVoices = availableTtsVoices,
                activeVoiceName = activeTtsVoiceName,
                isEmergencyStopped = isEmergencyStopped,
                onSelectLanguage = viewModel::setLanguage,
                onSelectTheme = viewModel::setThemeMode,
                onSelectVoice = viewModel::selectTtsVoice,
                onRateChange = viewModel::setTtsSpeechRate,
                onPitchChange = viewModel::setTtsPitch,
                onTestVoice = viewModel::testHindiVoice,
                onSaveCustomProxyUrl = viewModel::setCustomProxyUrl,
                onResetOnboarding = {
                    viewModel.resetOnboarding()
                    navController.navigate(MayaRoutes.ONBOARDING) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }

        composable(MayaRoutes.DIAGNOSTICS) {
            DiagnosticsScreen(
                logs = diagnosticLogs,
                aiDiagnosticStatus = aiDiagnosticStatus,
                isTestingAi = isTestingAi,
                ttsReady = ttsReady,
                isSpeechAvailable = viewModel.isSpeechRecognizerAvailable(),
                isAccessibilityConnected = isAccessibilityConnected || viewModel.isAccessibilityEnabledInSystem(),
                isVoiceServiceRunning = isVoiceServiceRunning,
                isEmergencyStopped = isEmergencyStopped,
                onTestGemini = viewModel::testGeminiConnection,
                onClearLogs = viewModel::clearDiagnosticLogs,
                onEmergencyStop = viewModel::triggerEmergencyStop,
                onResumeFromStop = viewModel::resumeFromEmergencyStop,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
