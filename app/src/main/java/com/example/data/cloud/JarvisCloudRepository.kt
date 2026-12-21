package com.example.data.cloud

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Authenticated Firestore repository for user-scoped long-term memories
 * and cloud-synced conversation archives.
 *
 * Always uses the named database resource R.string.firestore_database_id.
 */
class JarvisCloudRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing cloud memory.")
        }
        return uid
    }

    fun observeMemories(): Flow<List<MemoryItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addMemory(content: String, category: MemoryCategory): Result<Unit> {
        val cleanContent = content.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            require(cleanContent.isNotEmpty() && cleanContent.length <= 500) {
                "Memory must be between 1 and 500 characters."
            }
            require(!MemorySafetyGuard.looksSensitive(cleanContent)) {
                "Passwords, tokens, API keys, and card numbers cannot be stored in memory."
            }
            val docRef = db.collection("users").document(uid).collection("memories").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "content" to cleanContent,
                "category" to category.id,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        content: String,
        category: MemoryCategory
    ): Result<Unit> {
        val cleanContent = content.trim()
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID must not be blank." }
            require(cleanContent.isNotEmpty() && cleanContent.length <= 500) {
                "Memory must be between 1 and 500 characters."
            }
            require(!MemorySafetyGuard.looksSensitive(cleanContent)) {
                "Passwords, tokens, API keys, and card numbers cannot be stored in memory."
            }
            val docRef = db.collection("users").document(uid).collection("memories").document(memoryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "content" to cleanContent,
                    "category" to category.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("memories").document(memoryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeCloudConversations(): Flow<List<SyncedConversation>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations"
        emitAll(
            db.collection("users").document(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SyncedConversation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun syncConversationMessage(
        conversationId: String,
        title: String,
        messagePreview: String,
        messageCount: Int,
        isUser: Boolean,
        content: String,
        languageCode: String,
        voiceInput: Boolean,
        engineId: String
    ): Result<Unit> {
        val safeConvId = conversationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$safeConvId"
        return try {
            val uid = requireUserId()
            require(safeConvId.isNotBlank()) { "Conversation ID cannot be blank." }
            val safeTitle = title.trim().ifBlank { "New Briefing" }.take(120)
            val safePreview = messagePreview.trim().replace("\n", " ").take(200)
            val safeLang = languageCode.trim().ifBlank { "en-GB" }.take(16)
            val safeContent = content.trim().take(16000)
            val safeEngine = engineId.trim().ifBlank { "gemini_ai" }.take(48)
            val safeCount = messageCount.coerceIn(0, 10000)

            val convRef = db.collection("users").document(uid)
                .collection("conversations").document(safeConvId)
            docPath = convRef.path

            val existing = convRef.get().await()
            if (!existing.exists()) {
                convRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to safeTitle,
                        "languageCode" to safeLang,
                        "lastMessagePreview" to safePreview,
                        "messageCount" to safeCount,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                convRef.update(
                    mapOf(
                        "title" to safeTitle,
                        "languageCode" to safeLang,
                        "lastMessagePreview" to safePreview,
                        "messageCount" to safeCount,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (safeContent.isNotEmpty()) {
                val msgRef = convRef.collection("messages").document()
                docPath = msgRef.path
                msgRef.set(
                    mapOf(
                        "userId" to uid,
                        "conversationId" to safeConvId,
                        "role" to if (isUser) "user" else "assistant",
                        "content" to safeContent,
                        "languageCode" to safeLang,
                        "voiceInput" to voiceInput,
                        "engineId" to safeEngine,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudConversation(conversationId: String): Result<Unit> {
        val safeConvId = conversationId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$safeConvId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("conversations").document(safeConvId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
