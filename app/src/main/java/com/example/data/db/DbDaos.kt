package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_bubbles WHERE sessionId = :sessionId ORDER BY id ASC")
    fun getChatBubblesForSession(sessionId: Long): Flow<List<ChatBubble>>

    @Query("SELECT * FROM chat_bubbles WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getChatBubblesForSessionList(sessionId: Long): List<ChatBubble>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatBubble(bubble: ChatBubble): Long

    @Query("DELETE FROM chat_bubbles WHERE id = :id")
    suspend fun deleteChatBubbleById(id: Long)

    @Query("DELETE FROM chat_bubbles WHERE sessionId = :sessionId")
    suspend fun clearChatForSession(sessionId: Long)

    @Query("DELETE FROM chat_bubbles")
    suspend fun clearAllChats()

    // Sessions
    @Query("SELECT * FROM chat_sessions ORDER BY createdAt DESC")
    fun getAllSessions(): Flow<List<ChatSession>>

    @Query("SELECT * FROM chat_sessions ORDER BY createdAt DESC")
    suspend fun getAllSessionsList(): List<ChatSession>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSession): Long

    @Query("DELETE FROM chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: Long)

    @Query("UPDATE chat_sessions SET title = :newTitle WHERE id = :sessionId")
    suspend fun updateSessionTitle(sessionId: Long, newTitle: String)

    @Query("UPDATE chat_sessions SET selectedSubAgentId = :agentId WHERE id = :sessionId")
    suspend fun updateSessionAgent(sessionId: Long, agentId: String)

    @Query("UPDATE chat_sessions SET enabledSkillsCsv = :skillsCsv WHERE id = :sessionId")
    suspend fun updateSessionSkills(sessionId: Long, skillsCsv: String)
}

@Dao
interface GitDao {
    @Query("SELECT * FROM git_files ORDER BY filename ASC")
    fun getAllFiles(): Flow<List<GitFile>>

    @Query("SELECT * FROM git_files WHERE filename = :filename LIMIT 1")
    suspend fun getFileByFilename(filename: String): GitFile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: GitFile)

    @Query("DELETE FROM git_files WHERE filename = :filename")
    suspend fun deleteFile(filename: String)

    @Query("UPDATE git_files SET isStaged = :staged WHERE filename = :filename")
    suspend fun updateFileStageStatus(filename: String, staged: Boolean)

    @Query("UPDATE git_files SET isStaged = :staged")
    suspend fun updateAllFilesStageStatus(staged: Boolean)

    @Query("UPDATE git_files SET isCommitted = 1, isStaged = 0 WHERE isStaged = 1")
    suspend fun markStagedAsCommitted()

    @Query("DELETE FROM git_files")
    suspend fun clearWorkspace()
}

@Dao
interface CommitDao {
    @Query("SELECT * FROM git_commits ORDER BY timestamp DESC")
    fun getAllCommits(): Flow<List<GitCommit>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCommit(commit: GitCommit)

    @Query("DELETE FROM git_commits")
    suspend fun clearCommits()
}
