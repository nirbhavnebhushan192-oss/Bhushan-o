package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface KaveriDao {
    // Chat
    @Query("SELECT * FROM chat_messages ORDER BY timestampMs ASC")
    fun observeMessages(): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity)

    @Query("DELETE FROM chat_messages")
    suspend fun clearMessages()

    // Agent Logs
    @Query("SELECT * FROM agent_logs ORDER BY timestampMs DESC LIMIT 50")
    fun observeAgentLogs(): Flow<List<AgentLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAgentLog(log: AgentLogEntity)

    @Query("DELETE FROM agent_logs")
    suspend fun clearAgentLogs()

    // Memories
    @Query("SELECT * FROM local_memories ORDER BY pinned DESC, updatedAtMs DESC")
    fun observeMemories(): Flow<List<LocalMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemory(item: LocalMemoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMemories(items: List<LocalMemoryEntity>)

    @Query("DELETE FROM local_memories WHERE id = :id")
    suspend fun deleteMemory(id: String)

    @Query("DELETE FROM local_memories")
    suspend fun clearMemories()

    // Tasks
    @Query("SELECT * FROM local_tasks ORDER BY completed ASC, updatedAtMs DESC")
    fun observeTasks(): Flow<List<LocalTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(item: LocalTaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(items: List<LocalTaskEntity>)

    @Query("DELETE FROM local_tasks WHERE id = :id")
    suspend fun deleteTask(id: String)

    // Notes
    @Query("SELECT * FROM local_notes ORDER BY pinned DESC, updatedAtMs DESC")
    fun observeNotes(): Flow<List<LocalNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNote(item: LocalNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotes(items: List<LocalNoteEntity>)

    @Query("DELETE FROM local_notes WHERE id = :id")
    suspend fun deleteNote(id: String)

    // Habits
    @Query("SELECT * FROM local_habits ORDER BY updatedAtMs DESC")
    fun observeHabits(): Flow<List<LocalHabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(item: LocalHabitEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabits(items: List<LocalHabitEntity>)

    @Query("DELETE FROM local_habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    // Automations
    @Query("SELECT * FROM local_automations ORDER BY updatedAtMs DESC")
    fun observeAutomations(): Flow<List<LocalAutomationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutomation(item: LocalAutomationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutomations(items: List<LocalAutomationEntity>)

    @Query("DELETE FROM local_automations WHERE id = :id")
    suspend fun deleteAutomation(id: String)
}
