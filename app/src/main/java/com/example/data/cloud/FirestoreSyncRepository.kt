package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FirestoreSyncRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> observeUserSubcollection(
        subcollection: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$subcollection"
        emitAll(
            db.collection("users").document(uid).collection(subcollection)
                .snapshots()
                .map { snap ->
                    snap.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMemories(): Flow<List<MemoryItemCloud>> =
        observeUserSubcollection("memories", MemoryItemCloud::class.java)

    fun observeTasks(): Flow<List<PlannerTaskCloud>> =
        observeUserSubcollection("tasks", PlannerTaskCloud::class.java)

    fun observeNotes(): Flow<List<UserNoteCloud>> =
        observeUserSubcollection("notes", UserNoteCloud::class.java)

    fun observeHabits(): Flow<List<HabitItemCloud>> =
        observeUserSubcollection("habits", HabitItemCloud::class.java)

    fun observeAutomations(): Flow<List<AutomationRuleCloud>> =
        observeUserSubcollection("automations", AutomationRuleCloud::class.java)

    suspend fun upsertUserProfile(
        nickname: String,
        personality: String,
        preferredLanguage: String,
        activeMode: String,
        customInstructions: String,
        memoryEnabled: Boolean,
        cloudSyncEnabled: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            val cleanNickname = nickname.trim().ifBlank { "Friend" }.take(40)
            val cleanCustom = customInstructions.trim().take(1000)
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "nickname" to cleanNickname,
                        "personality" to personality.take(32),
                        "preferredLanguage" to preferredLanguage.take(24),
                        "activeMode" to activeMode.take(32),
                        "customInstructions" to cleanCustom,
                        "memoryEnabled" to memoryEnabled,
                        "cloudSyncEnabled" to cloudSyncEnabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to cleanNickname,
                    "personality" to personality.take(32),
                    "preferredLanguage" to preferredLanguage.take(24),
                    "activeMode" to activeMode.take(32),
                    "customInstructions" to cleanCustom,
                    "memoryEnabled" to memoryEnabled,
                    "cloudSyncEnabled" to cloudSyncEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMemory(
        docId: String,
        title: String,
        content: String,
        category: String,
        pinned: Boolean,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("memories").document(docId)
            path = ref.path
            val cleanTitle = title.trim().take(120).ifBlank { "Memory" }
            val cleanContent = content.trim().take(4000).ifBlank { cleanTitle }
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "category" to category,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "content" to cleanContent,
                        "category" to category,
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(subcollection: String, docId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/$subcollection/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection(subcollection).document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveTask(
        docId: String,
        title: String,
        notes: String,
        priority: String,
        dueLabel: String,
        completed: Boolean,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("tasks").document(docId)
            path = ref.path
            val cleanTitle = title.trim().take(160).ifBlank { "Task" }
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "notes" to notes.trim().take(2000),
                        "priority" to priority,
                        "dueLabel" to dueLabel.trim().take(60),
                        "completed" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "notes" to notes.trim().take(2000),
                        "priority" to priority,
                        "dueLabel" to dueLabel.trim().take(60),
                        "completed" to completed,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNote(
        docId: String,
        title: String,
        body: String,
        sourceType: String,
        pinned: Boolean,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/notes/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("notes").document(docId)
            path = ref.path
            val cleanTitle = title.trim().take(160).ifBlank { "Note" }
            val cleanBody = body.trim().take(8000).ifBlank { cleanTitle }
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "sourceType" to sourceType,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "sourceType" to sourceType,
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveHabit(
        docId: String,
        title: String,
        streak: Long,
        completedToday: Boolean,
        targetLabel: String,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("habits").document(docId)
            path = ref.path
            val cleanTitle = title.trim().take(120).ifBlank { "Habit" }
            val boundedStreak = streak.coerceIn(0L, 100_000L)
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "streak" to boundedStreak,
                        "completedToday" to completedToday,
                        "targetLabel" to targetLabel.trim().take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "streak" to boundedStreak,
                        "completedToday" to completedToday,
                        "targetLabel" to targetLabel.trim().take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAutomation(
        docId: String,
        title: String,
        triggerLabel: String,
        actionCommand: String,
        enabled: Boolean,
        isUpdate: Boolean
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/automations/$docId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("automations").document(docId)
            path = ref.path
            val cleanTitle = title.trim().take(120).ifBlank { "Rule" }
            val cleanTrigger = triggerLabel.trim().take(80).ifBlank { "Manual" }
            val cleanAction = actionCommand.trim().take(240).ifBlank { "Open settings" }
            if (isUpdate) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "triggerLabel" to cleanTrigger,
                        "actionCommand" to cleanAction,
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "triggerLabel" to cleanTrigger,
                        "actionCommand" to cleanAction,
                        "enabled" to enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
