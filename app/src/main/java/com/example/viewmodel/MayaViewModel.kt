package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.MayaAiRepository
import com.example.ai.ParsedScreenVisionResult
import com.example.data.local.ChatMessageEntity
import com.example.data.local.DiagnosticLogEntity
import com.example.data.local.MayaDatabase
import com.example.data.local.MayaRepository
import com.example.data.local.MemoryNoteEntity
import com.example.data.local.TaskEntity
import com.example.data.local.TaskPriority
import com.example.data.preferences.AssistantLanguage
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.safety.ActionRiskLevel
import com.example.safety.CommandExecutionOutcome
import com.example.safety.CommandRouter
import com.example.safety.InstalledAppInfo
import com.example.safety.PendingAutomationAction
import com.example.safety.SafetyController
import com.example.service.MayaAccessibilityService
import com.example.service.MayaScreenCaptureService
import com.example.service.MayaVoiceService
import com.example.ui.components.AssistantStatus
import com.example.ui.theme.AppThemeMode
import com.example.voice.MayaSpeechRecognizerManager
import com.example.voice.MayaTtsManager
import com.example.voice.TtsVoiceOption
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data object Loading : ChatStreamState
    data class Streaming(val partialText: String) : ChatStreamState
    data class Error(val message: String) : ChatStreamState
}

sealed interface VisionUiState {
    data object Idle : VisionUiState
    data object Analyzing : VisionUiState
    data class Success(val result: ParsedScreenVisionResult) : VisionUiState
    data class Error(val message: String) : VisionUiState
}

data class VoiceSessionState(
    val continuousConversation: Boolean = false,
    val lastTranscript: String = "",
    val lastSpokenReply: String = "",
    val statusNotice: String? = null
)

class MayaViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        private const val TAG = "MayaViewModel"
    }

    private val appContext = application.applicationContext
    private val prefsRepo = UserPreferencesRepository(appContext)
    private val roomRepo = MayaRepository(MayaDatabase.getInstance(appContext))
    private val aiRepo = MayaAiRepository()
    private val ttsManager = MayaTtsManager(appContext)
    private val speechManager = MayaSpeechRecognizerManager(appContext)

    private var activeAiJob: Job? = null

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        UserPreferences()
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = roomRepo.chatMessages.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _historySearchQuery = MutableStateFlow("")
    val historySearchQuery: StateFlow<String> = _historySearchQuery.asStateFlow()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val searchableMessages: StateFlow<List<ChatMessageEntity>> = _historySearchQuery
        .flatMapLatest { q -> roomRepo.searchMessages(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val searchableMemories: StateFlow<List<MemoryNoteEntity>> = _historySearchQuery
        .flatMapLatest { q -> roomRepo.searchMemories(q) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = roomRepo.tasks.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    val diagnosticLogs: StateFlow<List<DiagnosticLogEntity>> = roomRepo.diagnosticLogs.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        emptyList()
    )

    private val _chatStreamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val chatStreamState: StateFlow<ChatStreamState> = _chatStreamState.asStateFlow()

    private val _visionUiState = MutableStateFlow<VisionUiState>(VisionUiState.Idle)
    val visionUiState: StateFlow<VisionUiState> = _visionUiState.asStateFlow()

    private val _voiceSession = MutableStateFlow(VoiceSessionState())
    val voiceSession: StateFlow<VoiceSessionState> = _voiceSession.asStateFlow()

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _automationStatus = MutableStateFlow("Automation ready within approved safety boundaries.")
    val automationStatus: StateFlow<String> = _automationStatus.asStateFlow()

    private val _screenReaderText = MutableStateFlow<List<String>>(emptyList())
    val screenReaderText: StateFlow<List<String>> = _screenReaderText.asStateFlow()

    private val _aiDiagnosticStatus = MutableStateFlow("Tap \"Test Gemini Core\" to verify live Firebase AI Logic + App Check.")
    val aiDiagnosticStatus: StateFlow<String> = _aiDiagnosticStatus.asStateFlow()

    private val _isTestingAi = MutableStateFlow(false)
    val isTestingAi: StateFlow<Boolean> = _isTestingAi.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    val isEmergencyStopped: StateFlow<Boolean> = SafetyController.isEmergencyStopped
    val pendingAction: StateFlow<PendingAutomationAction?> = SafetyController.pendingAction

    val isListening: StateFlow<Boolean> = speechManager.isListening
    val micRmsLevel: StateFlow<Float> = speechManager.rmsNormalized
    val partialTranscript: StateFlow<String> = speechManager.partialTranscript
    val isSpeaking: StateFlow<Boolean> = ttsManager.isSpeaking
    val ttsReady: StateFlow<Boolean> = ttsManager.isReady
    val availableTtsVoices: StateFlow<List<TtsVoiceOption>> = ttsManager.availableVoices
    val activeTtsVoiceName: StateFlow<String> = ttsManager.activeVoiceName
    val ttsStatusMessage: StateFlow<String> = ttsManager.statusMessage
    val isVoiceServiceRunning: StateFlow<Boolean> = MayaVoiceService.isRunning
    val isCaptureActive: StateFlow<Boolean> = MayaScreenCaptureService.isCaptureActive
    val capturedBitmap: StateFlow<Bitmap?> = MayaScreenCaptureService.capturedBitmap
    val captureError: StateFlow<String?> = MayaScreenCaptureService.captureError
    val isAccessibilityConnected: StateFlow<Boolean> = MayaAccessibilityService.isConnected

    val assistantStatus: StateFlow<AssistantStatus> = combine(
        isEmergencyStopped,
        isListening,
        _chatStreamState,
        isSpeaking
    ) { stopped, listening, chatState, speaking ->
        when {
            stopped -> AssistantStatus.EMERGENCY_STOPPED
            listening -> AssistantStatus.LISTENING
            chatState is ChatStreamState.Loading || chatState is ChatStreamState.Streaming -> AssistantStatus.THINKING
            speaking -> AssistantStatus.SPEAKING
            else -> AssistantStatus.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AssistantStatus.IDLE)

    init {
        refreshInstalledApps()
        viewModelScope.launch {
            roomRepo.log("INFO", "SYSTEM", "Maya AI Core initialized")
            val prefs = prefsRepo.preferencesFlow.first()
            if (prefs.selectedTtsVoiceName.isNotBlank()) {
                ttsManager.selectVoiceByName(prefs.selectedTtsVoiceName)
            }
        }
    }

    fun refreshInstalledApps() {
        _installedApps.value = CommandRouter.getInstalledLauncherApps(appContext)
    }

    fun isSpeechRecognizerAvailable(): Boolean = speechManager.isRecognitionAvailable

    fun isAccessibilityEnabledInSystem(): Boolean =
        MayaAccessibilityService.isServiceEnabledInSettings(appContext)

    fun triggerEmergencyStop() {
        SafetyController.triggerEmergencyStop()
        activeAiJob?.cancel()
        activeAiJob = null
        ttsManager.stop()
        speechManager.stopListening()
        _voiceSession.value = _voiceSession.value.copy(
            continuousConversation = false,
            statusNotice = "EMERGENCY STOP activated: Speech, voice loop, and pending automation halted."
        )
        _chatStreamState.value = ChatStreamState.Idle
        _automationStatus.value = "EMERGENCY STOP ACTIVE — All automation disabled until you resume."
        if (MayaVoiceService.isRunning.value) {
            MayaVoiceService.stop(appContext)
        }
        viewModelScope.launch {
            roomRepo.log("WARN", "SAFETY", "Emergency STOP triggered by user")
        }
    }

    fun resumeFromEmergencyStop() {
        SafetyController.resumeAutomation()
        _automationStatus.value = "Maya automation & voice controls resumed."
        _voiceSession.value = _voiceSession.value.copy(
            statusNotice = "Maya resumed and ready."
        )
        viewModelScope.launch {
            roomRepo.log("INFO", "SAFETY", "User resumed Maya from Emergency STOP")
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
            roomRepo.log("INFO", "SYSTEM", "Onboarding completed")
        }
    }

    fun resetOnboarding() {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(false)
        }
    }

    fun setLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            prefsRepo.setPreferredLanguage(language)
            roomRepo.log("INFO", "SETTINGS", "Language set to ${language.displayName}")
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun selectTtsVoice(voiceName: String) {
        ttsManager.selectVoiceByName(voiceName)
        viewModelScope.launch {
            prefsRepo.setSelectedTtsVoice(voiceName)
        }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch { prefsRepo.setTtsSpeechRate(rate) }
    }

    fun setTtsPitch(pitch: Float) {
        viewModelScope.launch { prefsRepo.setTtsPitch(pitch) }
    }

    fun setSensitiveMemoryConsent(consented: Boolean) {
        viewModelScope.launch {
            prefsRepo.setSensitiveMemoryConsent(consented)
            roomRepo.log("INFO", "SAFETY", "Sensitive memory consent set to $consented")
        }
    }

    fun setCustomProxyUrl(url: String) {
        viewModelScope.launch {
            prefsRepo.setCustomProxyUrl(url)
        }
    }

    fun toggleWakePhraseMonitor(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWakePhraseMonitorEnabled(enabled)
            if (enabled && !isEmergencyStopped.value) {
                MayaVoiceService.start(appContext)
                roomRepo.log("INFO", "VOICE", "Foreground Voice Monitor service started")
            } else {
                MayaVoiceService.stop(appContext)
                roomRepo.log("INFO", "VOICE", "Foreground Voice Monitor service stopped")
            }
        }
    }

    fun speakText(text: String, onDone: (() -> Unit)? = null) {
        if (isEmergencyStopped.value) {
            _voiceSession.value = _voiceSession.value.copy(
                statusNotice = "Speech blocked while Emergency STOP is active."
            )
            return
        }
        val prefs = preferences.value
        if (prefs.selectedTtsVoiceName.isNotBlank()) {
            ttsManager.selectVoiceByName(prefs.selectedTtsVoiceName)
        }
        ttsManager.speak(
            text = text,
            speechRate = prefs.ttsSpeechRate,
            pitch = prefs.ttsPitch,
            onDone = onDone
        )
    }

    fun stopSpeaking() {
        ttsManager.stop()
    }

    fun testHindiVoice() {
        val sample = when (preferences.value.preferredLanguage) {
            AssistantLanguage.HINDI -> "नमस्ते! मैं माया एआई हूँ, आपकी स्मार्ट हिंदी असिस्टेंट। बताइए आज मैं आपकी क्या मदद कर सकती हूँ?"
            AssistantLanguage.HINGLISH -> "Namaste! Main Maya AI hoon, aapki smart assistant. Bataiye aaj main aapki kya help kar sakti hoon?"
            AssistantLanguage.ENGLISH -> "Hello! I am Maya AI, your personal assistant. How can I help you today?"
        }
        speakText(sample)
    }

    fun sendChatMessage(prompt: String, attachedImage: Bitmap? = null, speakReply: Boolean = false) {
        val trimmed = prompt.trim()
        if (trimmed.isEmpty() && attachedImage == null) return
        val userVisibleText = if (attachedImage != null && trimmed.isEmpty()) "Analyze this attached image." else trimmed

        activeAiJob?.cancel()
        activeAiJob = viewModelScope.launch {
            val prefs = preferences.value
            val lang = prefs.preferredLanguage
            roomRepo.saveMessage(
                role = "user",
                content = if (attachedImage != null) "[Image Attached] $userVisibleText" else userVisibleText,
                languageTag = lang.name
            )
            _chatStreamState.value = ChatStreamState.Loading

            try {
                val history = roomRepo.getRecentChatContext(12)
                val memories = roomRepo.getRecentMemories(8)
                var finalResponse = ""
                aiRepo.streamChat(
                    userPrompt = userVisibleText,
                    history = history,
                    memories = memories,
                    language = lang,
                    attachedImage = attachedImage
                ).collect { partial ->
                    finalResponse = partial
                    _chatStreamState.value = ChatStreamState.Streaming(partial)
                }

                if (finalResponse.isNotBlank()) {
                    roomRepo.saveMessage("model", finalResponse, lang.name)
                    roomRepo.log("INFO", "AI", "Generated response (${finalResponse.length} chars)")
                    _chatStreamState.value = ChatStreamState.Idle
                    if (speakReply && !isEmergencyStopped.value) {
                        _voiceSession.value = _voiceSession.value.copy(lastSpokenReply = finalResponse)
                        speakText(finalResponse) {
                            if (_voiceSession.value.continuousConversation && !isEmergencyStopped.value) {
                                startVoiceCapture(fromContinuousLoop = true)
                            }
                        }
                    }
                } else {
                    _chatStreamState.value = ChatStreamState.Error("Maya returned an empty response.")
                }
            } catch (e: CancellationException) {
                _chatStreamState.value = ChatStreamState.Idle
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Failed to connect to Maya Gemini Core."
                Log.e(TAG, "Chat error", e)
                roomRepo.saveMessage("model", "Error: $msg", lang.name, isError = true)
                roomRepo.log("ERROR", "AI", msg)
                _chatStreamState.value = ChatStreamState.Error(msg)
            }
        }
    }

    fun clearChatError() {
        if (_chatStreamState.value is ChatStreamState.Error) {
            _chatStreamState.value = ChatStreamState.Idle
        }
    }

    fun toggleContinuousVoiceMode(enabled: Boolean) {
        _voiceSession.value = _voiceSession.value.copy(
            continuousConversation = enabled,
            statusNotice = if (enabled) "Voice Conversation Mode enabled." else "Voice Conversation Mode paused."
        )
        if (!enabled) {
            speechManager.stopListening()
        }
    }

    fun startVoiceCapture(fromContinuousLoop: Boolean = false) {
        if (isEmergencyStopped.value) {
            _voiceSession.value = _voiceSession.value.copy(
                statusNotice = "Blocked: Resume Maya from Emergency STOP before using voice."
            )
            return
        }
        ttsManager.stop()
        val localeTag = preferences.value.preferredLanguage.speechLocaleTag
        _voiceSession.value = _voiceSession.value.copy(
            statusNotice = if (fromContinuousLoop) "Listening for your next reply..." else "Listening... Speak in Hindi, Hinglish, or English."
        )
        speechManager.startListening(
            localeTag = localeTag,
            onResult = { transcript ->
                val cleaned = stripWakePhraseIfPresent(transcript)
                _voiceSession.value = _voiceSession.value.copy(
                    lastTranscript = transcript,
                    statusNotice = "Heard: \"$transcript\""
                )
                viewModelScope.launch {
                    roomRepo.log("INFO", "VOICE", "Recognized: $transcript")
                    handleVoiceUtterance(cleaned.ifBlank { transcript })
                }
            },
            onError = { err ->
                _voiceSession.value = _voiceSession.value.copy(
                    continuousConversation = false,
                    statusNotice = err
                )
                viewModelScope.launch {
                    roomRepo.log("WARN", "VOICE", err)
                }
            }
        )
    }

    fun stopVoiceCapture() {
        speechManager.stopListening()
        _voiceSession.value = _voiceSession.value.copy(
            continuousConversation = false,
            statusNotice = "Stopped listening."
        )
    }

    private suspend fun handleVoiceUtterance(utterance: String) {
        if (isEmergencyStopped.value) return
        if (CommandRouter.isProhibitedCommand(utterance)) {
            val blockMsg = "Security block: I cannot perform silent messaging, file deletion, payments, app installs, or system security changes."
            roomRepo.log("WARN", "SAFETY", "Blocked prohibited utterance: $utterance")
            _voiceSession.value = _voiceSession.value.copy(lastSpokenReply = blockMsg, statusNotice = blockMsg)
            speakText(blockMsg)
            return
        }

        // Route via Gemini structured command classifier if utterance looks actionable, else normal conversational chat
        try {
            val appNames = _installedApps.value.map { it.label }
            val intent = aiRepo.classifyCommand(utterance, appNames, preferences.value.preferredLanguage)
            when (intent.actionType) {
                "CHAT_ONLY" -> sendChatMessage(utterance, speakReply = true)
                "BLOCKED" -> {
                    val msg = intent.assistantReply.ifBlank { "Blocked by Maya Safety Policy." }
                    roomRepo.log("WARN", "SAFETY", "AI classified command as BLOCKED: $utterance")
                    _voiceSession.value = _voiceSession.value.copy(lastSpokenReply = msg, statusNotice = msg)
                    speakText(msg)
                }
                else -> {
                    val outcome = executeClassifiedCommand(intent.actionType, intent.target, utterance)
                    val spoken = if (outcome.executed) {
                        intent.assistantReply.ifBlank { outcome.statusMessage }
                    } else {
                        outcome.statusMessage
                    }
                    roomRepo.saveMessage("user", utterance, preferences.value.preferredLanguage.name)
                    roomRepo.saveMessage("model", spoken, preferences.value.preferredLanguage.name)
                    _voiceSession.value = _voiceSession.value.copy(
                        lastSpokenReply = spoken,
                        statusNotice = outcome.statusMessage
                    )
                    speakText(spoken)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Fallback directly to chat stream if classification failed
            sendChatMessage(utterance, speakReply = true)
        }
    }

    fun runManualCommand(commandText: String) {
        val trimmed = commandText.trim()
        if (trimmed.isEmpty()) return
        if (isEmergencyStopped.value) {
            _automationStatus.value = "Blocked: Emergency STOP is active."
            return
        }
        if (CommandRouter.isProhibitedCommand(trimmed)) {
            _automationStatus.value = "PROHIBITED ACTION BLOCKED: Maya never silently deletes files, sends messages, makes payments, installs apps, or runs shell commands."
            viewModelScope.launch {
                roomRepo.log("WARN", "SAFETY", "Blocked manual prohibited command: $trimmed")
            }
            return
        }
        viewModelScope.launch {
            _automationStatus.value = "Routing command via Gemini Command Router..."
            try {
                val appNames = _installedApps.value.map { it.label }
                val classified = aiRepo.classifyCommand(trimmed, appNames, preferences.value.preferredLanguage)
                val outcome = executeClassifiedCommand(classified.actionType, classified.target, trimmed)
                _automationStatus.value = outcome.statusMessage
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _automationStatus.value = "Router error: ${e.localizedMessage}"
                roomRepo.log("ERROR", "AUTOMATION", "Manual command failed: ${e.localizedMessage}")
            }
        }
    }

    suspend fun executeClassifiedCommand(
        actionType: String,
        target: String,
        rawUtterance: String = ""
    ): CommandExecutionOutcome {
        if (isEmergencyStopped.value) {
            return CommandExecutionOutcome(false, statusMessage = "Blocked: Emergency STOP is active.")
        }

        val outcome = when (actionType) {
            "OPEN_APP" -> CommandRouter.openAppByName(appContext, target)
            "OPEN_SETTINGS" -> CommandRouter.openSupportedSettings(appContext, target)
            "FLASHLIGHT_ON" -> {
                val res = CommandRouter.setFlashlight(appContext, true)
                if (res.executed) _flashlightOn.value = true
                res
            }
            "FLASHLIGHT_OFF" -> {
                val res = CommandRouter.setFlashlight(appContext, false)
                if (res.executed) _flashlightOn.value = false
                res
            }
            "CREATE_TASK" -> {
                val title = target.ifBlank { rawUtterance }.ifBlank { "New Maya Task" }
                roomRepo.addTask(title = title)
                CommandExecutionOutcome(true, statusMessage = "Task created: $title")
            }
            "READ_SCREEN" -> {
                val service = MayaAccessibilityService.instance
                if (service == null) {
                    CommandExecutionOutcome(false, statusMessage = "Accessibility Service is not enabled. Enable it in Permissions & Security first.")
                } else {
                    val action = PendingAutomationAction(
                        id = System.currentTimeMillis().toString(),
                        title = "Read Visible Screen Text",
                        description = "Maya will read visible UI labels from the active window via AccessibilityService.",
                        riskLevel = ActionRiskLevel.MEDIUM,
                        actionType = "READ_SCREEN",
                        target = ""
                    )
                    SafetyController.requestConfirmation(action)
                    CommandExecutionOutcome(false, requiresConfirmation = true, pendingAction = action, statusMessage = "Confirmation requested: Read visible screen text.")
                }
            }
            "SCROLL_DOWN", "SCROLL_UP" -> {
                val service = MayaAccessibilityService.instance
                if (service == null) {
                    CommandExecutionOutcome(false, statusMessage = "Accessibility Service is not enabled for scrolling.")
                } else {
                    val dir = if (actionType == "SCROLL_DOWN") "down" else "up"
                    val action = PendingAutomationAction(
                        id = System.currentTimeMillis().toString(),
                        title = "Scroll Screen $dir",
                        description = "Approve gesture scroll $dir using Maya AccessibilityService.",
                        riskLevel = ActionRiskLevel.MEDIUM,
                        actionType = actionType,
                        target = dir
                    )
                    SafetyController.requestConfirmation(action)
                    CommandExecutionOutcome(false, requiresConfirmation = true, pendingAction = action, statusMessage = "Confirmation requested: Scroll $dir.")
                }
            }
            "TAP_ELEMENT" -> {
                val service = MayaAccessibilityService.instance
                if (service == null) {
                    CommandExecutionOutcome(false, statusMessage = "Accessibility Service is not enabled for tapping.")
                } else {
                    val action = PendingAutomationAction(
                        id = System.currentTimeMillis().toString(),
                        title = "Tap UI Element: \"$target\"",
                        description = "Approve tapping on-screen button or label matching \"$target\".",
                        riskLevel = ActionRiskLevel.HIGH,
                        actionType = "TAP_ELEMENT",
                        target = target
                    )
                    SafetyController.requestConfirmation(action)
                    CommandExecutionOutcome(false, requiresConfirmation = true, pendingAction = action, statusMessage = "Explicit approval requested: Tap \"$target\".")
                }
            }
            else -> CommandExecutionOutcome(false, statusMessage = "Conversational query routed to chat.")
        }

        roomRepo.log("INFO", "AUTOMATION", "$actionType($target) -> ${outcome.statusMessage}")
        return outcome
    }

    fun confirmPendingAction() {
        val action = SafetyController.pendingAction.value ?: return
        SafetyController.clearPendingAction()
        if (isEmergencyStopped.value) {
            _automationStatus.value = "Cancelled: Emergency STOP active."
            return
        }
        val service = MayaAccessibilityService.instance
        if (service == null) {
            _automationStatus.value = "Accessibility Service disconnected."
            return
        }
        val status = when (action.actionType) {
            "READ_SCREEN" -> {
                val lines = service.readVisibleScreenText()
                _screenReaderText.value = lines
                if (lines.isEmpty()) "No readable text found in active window." else "Captured ${lines.size} visible text nodes."
            }
            "SCROLL_DOWN" -> if (service.performApprovedScroll(true)) "Scrolled down." else "Scroll gesture failed."
            "SCROLL_UP" -> if (service.performApprovedScroll(false)) "Scrolled up." else "Scroll gesture failed."
            "TAP_ELEMENT" -> if (service.performApprovedTapByText(action.target)) "Tapped \"${action.target}\"." else "No clickable element matched \"${action.target}\"."
            else -> "Unknown action."
        }
        _automationStatus.value = status
        viewModelScope.launch {
            roomRepo.log("INFO", "AUTOMATION", "Approved ${action.actionType}: $status")
        }
    }

    fun dismissPendingAction() {
        val action = SafetyController.pendingAction.value
        SafetyController.clearPendingAction()
        _automationStatus.value = "Cancelled pending action: ${action?.title ?: ""}"
    }

    fun launchInstalledApp(app: InstalledAppInfo) {
        val res = CommandRouter.openAppByName(appContext, app.label)
        _automationStatus.value = res.statusMessage
        viewModelScope.launch { roomRepo.log("INFO", "AUTOMATION", res.statusMessage) }
    }

    fun openSystemSettings(section: String) {
        val res = CommandRouter.openSupportedSettings(appContext, section)
        _automationStatus.value = res.statusMessage
        viewModelScope.launch { roomRepo.log("INFO", "AUTOMATION", res.statusMessage) }
    }

    fun toggleFlashlight() {
        val next = !_flashlightOn.value
        val res = CommandRouter.setFlashlight(appContext, next)
        if (res.executed) _flashlightOn.value = next
        _automationStatus.value = res.statusMessage
    }

    fun requestAccessibilityAction(actionType: String, target: String = "") {
        viewModelScope.launch {
            val outcome = executeClassifiedCommand(actionType, target)
            _automationStatus.value = outcome.statusMessage
        }
    }

    fun analyzeScreenVision(bitmap: Bitmap, question: String) {
        viewModelScope.launch {
            _visionUiState.value = VisionUiState.Analyzing
            try {
                val result = aiRepo.analyzeScreenBitmap(bitmap, question, preferences.value.preferredLanguage)
                _visionUiState.value = VisionUiState.Success(result)
                roomRepo.log("INFO", "VISION", "Screen vision OCR & AI summary completed")
            } catch (e: CancellationException) {
                _visionUiState.value = VisionUiState.Idle
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage ?: "Screen Vision analysis failed."
                _visionUiState.value = VisionUiState.Error(msg)
                roomRepo.log("ERROR", "VISION", msg)
            }
        }
    }

    fun clearScreenVision() {
        MayaScreenCaptureService.clearCapturedBitmap()
        _visionUiState.value = VisionUiState.Idle
    }

    // Memory & History operations
    fun updateHistorySearch(query: String) {
        _historySearchQuery.value = query
    }

    fun addMemory(title: String, content: String, category: String, isSensitive: Boolean) {
        if (title.isBlank() || content.isBlank()) return
        if (isSensitive && !preferences.value.sensitiveMemoryConsent) return
        viewModelScope.launch {
            roomRepo.saveMemory(title, content, category, isSensitive)
            roomRepo.log("INFO", "MEMORY", "Saved memory: $title")
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch { roomRepo.deleteMemory(id) }
    }

    fun deleteMessage(id: Long) {
        viewModelScope.launch { roomRepo.deleteMessage(id) }
    }

    fun clearAllChatHistory() {
        viewModelScope.launch { roomRepo.clearChatHistory() }
    }

    fun clearAllMemories() {
        viewModelScope.launch { roomRepo.clearAllMemories() }
    }

    // Task operations
    fun addTask(title: String, notes: String, dueLabel: String, priority: TaskPriority) {
        if (title.isBlank()) return
        viewModelScope.launch {
            roomRepo.addTask(title, notes, dueLabel, priority)
        }
    }

    fun createSmartTaskWithAi(naturalText: String) {
        if (naturalText.isBlank()) return
        viewModelScope.launch {
            try {
                val draft = aiRepo.parseTaskFromText(naturalText)
                roomRepo.addTask(draft.title, draft.notes, draft.dueLabel, draft.priority)
                roomRepo.log("INFO", "AI", "Parsed smart task: ${draft.title}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Fallback to saving raw title cleanly while logging AI error
                roomRepo.log("ERROR", "AI", "Smart task parsing error: ${e.localizedMessage}")
                roomRepo.addTask(naturalText.trim())
            }
        }
    }

    fun toggleTaskCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch { roomRepo.toggleTaskCompleted(id, completed) }
    }

    fun deleteTask(id: Long) {
        viewModelScope.launch { roomRepo.deleteTask(id) }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch { roomRepo.clearCompletedTasks() }
    }

    // Diagnostics
    fun testGeminiConnection() {
        viewModelScope.launch {
            _isTestingAi.value = true
            _aiDiagnosticStatus.value = "Testing Firebase AI Logic + App Check..."
            try {
                val status = aiRepo.checkConnection()
                _aiDiagnosticStatus.value = "CONNECTED: $status"
                roomRepo.log("INFO", "AI", "Diagnostic connection check passed: $status")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val err = e.localizedMessage ?: "Connection failed"
                _aiDiagnosticStatus.value = "FAILED: $err"
                roomRepo.log("ERROR", "AI", "Diagnostic check failed: $err")
            } finally {
                _isTestingAi.value = false
            }
        }
    }

    fun clearDiagnosticLogs() {
        viewModelScope.launch { roomRepo.clearLogs() }
    }

    private fun stripWakePhraseIfPresent(text: String): String {
        return text
            .replace(Regex("(?i)^hey\\s+maya[,\\s]*"), "")
            .replace(Regex("(?i)^हे\\s+माया[,\\s]*"), "")
            .trim()
    }

    override fun onCleared() {
        activeAiJob?.cancel()
        speechManager.stopListening()
        ttsManager.shutdown()
        super.onCleared()
    }
}
