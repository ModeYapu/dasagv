package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_sessions")
data class ChatSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val selectedSubAgentId: String = "orchestrator",
    val enabledSkillsCsv: String = "" // Comma-separated list of enabled skill IDs
)

@Entity(tableName = "chat_bubbles")
data class ChatBubble(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val role: String, // "user", "model", "thinking", "error"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val modelName: String = "gemini-3.5-flash",
    val thinkingDurationMs: Long = 0L,
    val sessionId: Long = 1L
)

@Entity(tableName = "git_files")
data class GitFile(
    @PrimaryKey val filename: String,
    val content: String,
    val isStaged: Boolean = false,
    val isCommitted: Boolean = false,
    val lastModified: Long = System.currentTimeMillis()
)

@Entity(tableName = "git_commits")
data class GitCommit(
    @PrimaryKey val hash: String,
    val message: String,
    val author: String = "kmp-developer",
    val timestamp: Long = System.currentTimeMillis(),
    val affectedFiles: String // Comma separated filename string
)
