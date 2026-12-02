package com.example.data.local

import kotlinx.coroutines.flow.Flow

class MayaRepository(private val db: MayaDatabase) {

    private val chatDao = db.chatMessageDao()
    private val memoryDao = db.memoryNoteDao()
    private val taskDao = db.taskDao()
    private val logDao = db.diagnosticLogDao()

    val chatMessages: Flow<List<ChatMessageEntity>> = chatDao.observeAllMessages()
    val chatMessagesNewestFirst: Flow<List<ChatMessageEntity>> = chatDao.observeMessagesNewestFirst()
    val memories: Flow<List<MemoryNoteEntity>> = memoryDao.observeAllMemories()
    val tasks: Flow<List<TaskEntity>> = taskDao.observeAllTasks()
    val diagnosticLogs: Flow<List<DiagnosticLogEntity>> = logDao.observeRecentLogs()

    fun searchMessages(query: String): Flow<List<ChatMessageEntity>> =
        if (query.isBlank()) chatDao.observeMessagesNewestFirst() else chatDao.searchMessages(query.trim())

    fun searchMemories(query: String): Flow<List<MemoryNoteEntity>> =
        if (query.isBlank()) memoryDao.observeAllMemories() else memoryDao.searchMemories(query.trim())

    suspend fun getRecentChatContext(limit: Int = 14): List<ChatMessageEntity> =
        chatDao.getRecentValidMessages(limit).reversed()

    suspend fun getRecentMemories(limit: Int = 10): List<MemoryNoteEntity> =
        memoryDao.getRecentMemories(limit)

    suspend fun saveMessage(
        role: String,
        content: String,
        languageTag: String,
        isError: Boolean = false
    ): Long = chatDao.insertMessage(
        ChatMessageEntity(
            role = role,
            content = content,
            languageTag = languageTag,
            isError = isError
        )
    )

    suspend fun deleteMessage(id: Long) = chatDao.deleteMessage(id)

    suspend fun clearChatHistory() {
        chatDao.clearAll()
        log("INFO", "MEMORY", "Conversation history cleared by user")
    }

    suspend fun saveMemory(
        title: String,
        content: String,
        category: String = "General",
        isSensitive: Boolean = false
    ): Long = memoryDao.insertMemory(
        MemoryNoteEntity(
            title = title.trim(),
            content = content.trim(),
            category = category,
            isSensitive = isSensitive
        )
    )

    suspend fun deleteMemory(id: Long) = memoryDao.deleteMemory(id)

    suspend fun clearSensitiveMemories() {
        memoryDao.clearSensitiveMemories()
        log("INFO", "MEMORY", "Sensitive memories cleared")
    }

    suspend fun clearAllMemories() {
        memoryDao.clearAll()
        log("INFO", "MEMORY", "All stored memory notes cleared by user")
    }

    suspend fun addTask(
        title: String,
        notes: String = "",
        dueLabel: String = "Today",
        priority: TaskPriority = TaskPriority.MEDIUM
    ): Long {
        val id = taskDao.insertTask(
            TaskEntity(
                title = title.trim(),
                notes = notes.trim(),
                dueLabel = dueLabel.trim().ifBlank { "Today" },
                priority = priority.name
            )
        )
        log("INFO", "TASKS", "Created task: $title")
        return id
    }

    suspend fun toggleTaskCompleted(id: Long, completed: Boolean) =
        taskDao.setCompleted(id, completed)

    suspend fun deleteTask(id: Long) = taskDao.deleteTask(id)

    suspend fun clearCompletedTasks() = taskDao.clearCompletedTasks()

    suspend fun log(level: String, category: String, message: String) {
        logDao.insertLog(
            DiagnosticLogEntity(
                level = level,
                category = category,
                message = message
            )
        )
    }

    suspend fun clearLogs() = logDao.clearAll()
}
