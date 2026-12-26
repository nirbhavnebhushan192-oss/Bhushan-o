package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Room
import androidx.room.RoomDatabase

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val isUser: Boolean,
    val text: String,
    val emotion: String,
    val modeName: String,
    val modelLabel: String,
    val timestampMs: Long
)

@Entity(tableName = "agent_logs")
data class AgentLogEntity(
    @PrimaryKey val id: String,
    val command: String,
    val status: String,
    val resultDetail: String,
    val timestampMs: Long
)

@Entity(tableName = "local_memories")
data class LocalMemoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val content: String,
    val category: String,
    val pinned: Boolean,
    val updatedAtMs: Long
)

@Entity(tableName = "local_tasks")
data class LocalTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val priority: String,
    val dueLabel: String,
    val completed: Boolean,
    val updatedAtMs: Long
)

@Entity(tableName = "local_notes")
data class LocalNoteEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val sourceType: String,
    val pinned: Boolean,
    val updatedAtMs: Long
)

@Entity(tableName = "local_habits")
data class LocalHabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val streak: Long,
    val completedToday: Boolean,
    val targetLabel: String,
    val updatedAtMs: Long
)

@Entity(tableName = "local_automations")
data class LocalAutomationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val triggerLabel: String,
    val actionCommand: String,
    val enabled: Boolean,
    val updatedAtMs: Long
)

@Database(
    entities = [
        ChatMessageEntity::class,
        AgentLogEntity::class,
        LocalMemoryEntity::class,
        LocalTaskEntity::class,
        LocalNoteEntity::class,
        LocalHabitEntity::class,
        LocalAutomationEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class KaveriDatabase : RoomDatabase() {
    abstract fun kaveriDao(): KaveriDao

    companion object {
        @Volatile
        private var instance: KaveriDatabase? = null

        fun getInstance(context: Context): KaveriDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    KaveriDatabase::class.java,
                    "kaveri_local.db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { instance = it }
            }
    }
}
