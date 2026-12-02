package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.data.local.MemoryNoteEntity
import com.example.data.local.TaskPriority
import com.example.data.preferences.AssistantLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class ParsedTaskDraft(
    val title: String,
    val notes: String,
    val dueLabel: String,
    val priority: TaskPriority
)

data class ParsedScreenVisionResult(
    val extractedText: String,
    val summary: String,
    val suggestedActions: List<String>
)

data class ParsedCommandIntent(
    val actionType: String, // OPEN_APP, OPEN_SETTINGS, FLASHLIGHT_ON, FLASHLIGHT_OFF, CREATE_TASK, READ_SCREEN, SCROLL_DOWN, SCROLL_UP, TAP_ELEMENT, CHAT_ONLY, BLOCKED
    val target: String,
    val assistantReply: String
)

class MayaAiRepository {

    companion object {
        private const val TAG = "MayaAiRepository"
        private const val DEFAULT_MODEL = "gemini-3.8-flash"
        private const val AI_TIMEOUT_MS = 60_000L
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = DEFAULT_MODEL,
            systemInstruction = content {
                text(
                    """
                    You are MAYA AI, an intelligent, warm, respectful, and futuristic female personal AI assistant on Android.
                    Core personality:
                    - Friendly, sharp, calm, and clear (inspired by JARVIS but warm and approachable).
                    - Fluent in natural Hindi (Devanagari), Hinglish (natural Roman Hindi + English mix used in India), and English.
                    - Match the user's requested language preference strictly when specified, or mirror their natural style.
                    - Keep spoken/voice answers concise and crisp (2-4 sentences unless the user asks for depth) so Hindi TTS sounds natural.
                    - Security & honesty rules: Never claim you executed a phone action unless the app's validated command router actually performed it. Never suggest bypassing Android permissions, lock screens, or security settings. Refuse silent messaging, payments, file deletion, app installs, or shell commands.
                    """.trimIndent()
                )
            }
        )
    }

    private val visionModel by lazy {
        val visionSchema = Schema.obj(
            properties = mapOf(
                "extractedText" to Schema.string(description = "Visible text extracted from the screen or image (OCR)"),
                "summary" to Schema.string(description = "Helpful explanation of what is on screen in the requested language"),
                "suggestedActions" to Schema.array(
                    items = Schema.string(),
                    description = "Up to 3 safe, helpful next actions the user can take"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = DEFAULT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = visionSchema
            }
        )
    }

    private val taskParserModel by lazy {
        val taskSchema = Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Short, actionable task title"),
                "notes" to Schema.string(description = "Optional details or context"),
                "dueLabel" to Schema.string(description = "Human-readable time or day label like Today 6:00 PM, Tomorrow, etc."),
                "priority" to Schema.enumeration(
                    values = listOf("LOW", "MEDIUM", "HIGH"),
                    description = "Task urgency level"
                )
            ),
            optionalProperties = listOf("notes")
        )
        Firebase.ai.generativeModel(
            modelName = DEFAULT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = taskSchema
            }
        )
    }

    private val commandRouterModel by lazy {
        val commandSchema = Schema.obj(
            properties = mapOf(
                "actionType" to Schema.enumeration(
                    values = listOf(
                        "OPEN_APP",
                        "OPEN_SETTINGS",
                        "FLASHLIGHT_ON",
                        "FLASHLIGHT_OFF",
                        "CREATE_TASK",
                        "READ_SCREEN",
                        "SCROLL_DOWN",
                        "SCROLL_UP",
                        "TAP_ELEMENT",
                        "CHAT_ONLY",
                        "BLOCKED"
                    ),
                    description = "Classified intent type"
                ),
                "target" to Schema.string(description = "App name, settings section (wifi/bluetooth/display/sound/battery/accessibility), task title, or UI element text"),
                "assistantReply" to Schema.string(description = "Short natural confirmation or conversational answer in user's preferred language")
            )
        )
        Firebase.ai.generativeModel(
            modelName = DEFAULT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandSchema
            }
        )
    }

    fun streamChat(
        userPrompt: String,
        history: List<ChatMessageEntity>,
        memories: List<MemoryNoteEntity>,
        language: AssistantLanguage,
        attachedImage: Bitmap? = null
    ): Flow<String> = flow {
        val languageInstruction = when (language) {
            AssistantLanguage.HINDI -> "Reply in natural, conversational Hindi (Devanagari script)."
            AssistantLanguage.HINGLISH -> "Reply in natural, friendly Hinglish (Hindi written in English script mixed with clean English words)."
            AssistantLanguage.ENGLISH -> "Reply in clear, natural English."
        }

        val memoryBlock = if (memories.isNotEmpty()) {
            "User memory context:\n" + memories.joinToString("\n") { "- ${it.title}: ${it.content}" }
        } else {
            ""
        }

        val chatHistory: List<Content> = history
            .filter { !it.isError && it.content.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                val role = if (msg.role == "user") "user" else "model"
                content(role) { text(msg.content) }
            }

        val fullPrompt = buildString {
            appendLine("[Language Preference: $languageInstruction]")
            if (memoryBlock.isNotBlank()) {
                appendLine(memoryBlock)
            }
            append(userPrompt)
        }

        try {
            val scaledBitmap = attachedImage?.let { downscaleBitmap(it, 1280) }
            withTimeout(AI_TIMEOUT_MS) {
                if (scaledBitmap != null) {
                    val response = chatModel.generateContent(
                        content {
                            image(scaledBitmap)
                            text(fullPrompt)
                        }
                    )
                    val resultText = response.text
                    if (resultText.isNullOrBlank()) {
                        throw IllegalStateException("Gemini returned an empty response.")
                    }
                    emit(resultText)
                } else {
                    val chat = chatModel.startChat(history = chatHistory)
                    val buffer = StringBuilder()
                    chat.sendMessageStream(fullPrompt).collect { chunk ->
                        val part = chunk.text.orEmpty()
                        if (part.isNotEmpty()) {
                            buffer.append(part)
                            emit(buffer.toString())
                        }
                    }
                    if (buffer.isBlank()) {
                        throw IllegalStateException("Gemini returned an empty stream.")
                    }
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat generation timed out", e)
            throw IllegalStateException("Maya timed out after 60 seconds. Please check your internet connection and retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat generation failed", e)
            throw e
        }
    }

    suspend fun analyzeScreenBitmap(
        bitmap: Bitmap,
        userQuestion: String,
        language: AssistantLanguage
    ): ParsedScreenVisionResult {
        val scaled = downscaleBitmap(bitmap, 1280)
        val langLabel = when (language) {
            AssistantLanguage.HINDI -> "Hindi (Devanagari)"
            AssistantLanguage.HINGLISH -> "Hinglish"
            AssistantLanguage.ENGLISH -> "English"
        }
        val prompt = buildString {
            appendLine("Analyze this Android screen capture carefully.")
            appendLine("1. Extract all readable visible UI text into extractedText.")
            appendLine("2. Summarize what is shown and answer the user's question in $langLabel.")
            appendLine("3. Suggest up to 3 safe, helpful next actions.")
            if (userQuestion.isNotBlank()) {
                appendLine("User question: $userQuestion")
            }
        }

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                visionModel.generateContent(
                    content {
                        image(scaled)
                        text(prompt)
                    }
                )
            }
            val jsonText = response.text ?: throw IllegalStateException("Empty screen analysis response.")
            val json = JSONObject(jsonText)
            val actionsJson = json.optJSONArray("suggestedActions")
            val actions = buildList {
                if (actionsJson != null) {
                    for (i in 0 until actionsJson.length()) {
                        val item = actionsJson.optString(i)
                        if (item.isNotBlank()) add(item)
                    }
                }
            }
            ParsedScreenVisionResult(
                extractedText = json.optString("extractedText", "No readable text detected."),
                summary = json.optString("summary", "Screen analyzed."),
                suggestedActions = actions
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Screen analysis failed", e)
            throw e
        }
    }

    suspend fun parseTaskFromText(input: String): ParsedTaskDraft {
        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                taskParserModel.generateContent(
                    "Convert this Hindi, Hinglish, or English task/reminder request into a structured task: \"$input\""
                )
            }
            val json = JSONObject(response.text ?: throw IllegalStateException("Empty task response."))
            val priority = runCatching {
                TaskPriority.valueOf(json.optString("priority", "MEDIUM").uppercase())
            }.getOrDefault(TaskPriority.MEDIUM)
            ParsedTaskDraft(
                title = json.optString("title", input.take(60)).ifBlank { input.take(60) },
                notes = json.optString("notes", ""),
                dueLabel = json.optString("dueLabel", "Today"),
                priority = priority
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Task parsing failed", e)
            throw e
        }
    }

    suspend fun classifyCommand(
        utterance: String,
        installedAppNames: List<String>,
        language: AssistantLanguage
    ): ParsedCommandIntent {
        val appsSample = installedAppNames.take(40).joinToString(", ")
        val langRule = when (language) {
            AssistantLanguage.HINDI -> "Respond in Hindi (Devanagari)."
            AssistantLanguage.HINGLISH -> "Respond in Hinglish."
            AssistantLanguage.ENGLISH -> "Respond in English."
        }
        val prompt = """
            Classify this user voice/text command for an Android assistant.
            Installed apps sample: [$appsSample]
            Safety policy:
            - Mark as BLOCKED if user asks to silently delete files, send SMS/WhatsApp/messages, make payments/purchases, install apps, change security/PIN/lock settings, or run shell/root commands.
            - Use OPEN_APP if user wants to launch an app (put app name in target).
            - Use OPEN_SETTINGS for wifi/bluetooth/display/sound/battery/accessibility/settings.
            - Use FLASHLIGHT_ON / FLASHLIGHT_OFF for torch/flashlight.
            - Use CREATE_TASK for reminders/tasks.
            - Use READ_SCREEN / SCROLL_DOWN / SCROLL_UP / TAP_ELEMENT for screen accessibility commands.
            - Otherwise use CHAT_ONLY.
            $langRule
            Command: "$utterance"
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                commandRouterModel.generateContent(prompt)
            }
            val json = JSONObject(response.text ?: throw IllegalStateException("Empty command response."))
            ParsedCommandIntent(
                actionType = json.optString("actionType", "CHAT_ONLY"),
                target = json.optString("target", ""),
                assistantReply = json.optString("assistantReply", "")
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Command classification failed", e)
            throw e
        }
    }

    suspend fun checkConnection(): String {
        return try {
            val response = withTimeout(30_000L) {
                chatModel.generateContent("Reply with a 4-word status confirming Maya Gemini Core is online.")
            }
            response.text?.trim().orEmpty().ifBlank { "Online" }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Connection check failed", e)
            throw e
        }
    }

    private fun downscaleBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxDimension && height <= maxDimension) return source
        val scale = minOf(maxDimension.toFloat() / width, maxDimension.toFloat() / height)
        val targetW = (width * scale).toInt().coerceAtLeast(1)
        val targetH = (height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }
}
