package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CaptionStyle
import com.example.data.model.CaptionWord
import com.example.data.model.SavedClip
import com.example.data.model.StudioProject
import com.example.data.model.StudioScene
import com.example.data.model.UserProfile
import com.example.data.model.VisualStyle
import com.example.data.model.VoicePersona
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class VaultRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    suspend fun upsertUserProfile(
        displayName: String,
        email: String,
        avatarUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Not authenticated"))
        val docRef = db.collection("users").document(uid)
        return try {
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to displayName.ifBlank { "Velocity Creator" }.take(100),
                    "email" to email.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarUrl.isNullOrBlank()) {
                    updates["avatarUrl"] = avatarUrl.take(500)
                }
                docRef.update(updates).await()
            } else {
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName,
                    email = email,
                    avatarUrl = avatarUrl
                )
                docRef.set(profile.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeSavedClips(userId: String): Flow<List<SavedClip>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/clips"
        emitAll(
            db.collection("users").document(uid).collection("clips")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedClip::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudioProjects(userId: String): Flow<List<StudioProject>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/studioProjects"
        emitAll(
            db.collection("users").document(uid).collection("studioProjects")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudioProject::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveClip(clip: SavedClip): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/clips"
        return try {
            val uid = requireUserId()
            val collectionRef = db.collection("users").document(uid).collection("clips")
            val docRef = if (clip.id.isNotBlank()) {
                collectionRef.document(clip.id)
            } else {
                collectionRef.document()
            }
            docPath = docRef.path
            if (clip.id.isNotBlank()) {
                val existing = docRef.get().await()
                if (existing.exists()) {
                    val safeStart = clip.startMs.coerceAtLeast(0L)
                    val safeEnd = clip.endMs.coerceAtLeast(safeStart + 500L)
                    val updates = mutableMapOf<String, Any>(
                        "title" to clip.title.ifBlank { "Untitled Viral Clip" }.take(160),
                        "captionStyle" to CaptionStyle.fromRaw(clip.captionStyle).name,
                        "captionsEnabled" to clip.captionsEnabled,
                        "startMs" to safeStart,
                        "endMs" to safeEnd,
                        "segments" to clip.segments.take(250).map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    clip.exportedVideoPath?.take(500)?.let { updates["exportedVideoPath"] = it }
                    clip.localVideoPath?.take(500)?.let { updates["localVideoPath"] = it }
                    docRef.update(updates).await()
                    return Result.success(docRef.id)
                }
            }
            docRef.set(clip.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateClipEdits(
        clipId: String,
        title: String,
        captionStyle: CaptionStyle,
        captionsEnabled: Boolean,
        startMs: Long,
        endMs: Long,
        segments: List<CaptionWord>,
        exportedVideoPath: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/clips/$clipId"
        return try {
            val uid = requireUserId()
            require(clipId.isNotBlank()) { "Clip ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("clips").document(clipId)
            docPath = docRef.path
            val safeStart = startMs.coerceAtLeast(0L)
            val safeEnd = endMs.coerceAtLeast(safeStart + 500L)
            val updates = mutableMapOf<String, Any>(
                "title" to title.ifBlank { "Untitled Viral Clip" }.take(160),
                "captionStyle" to captionStyle.name,
                "captionsEnabled" to captionsEnabled,
                "startMs" to safeStart,
                "endMs" to safeEnd,
                "segments" to segments.take(250).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            exportedVideoPath?.take(500)?.let { updates["exportedVideoPath"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteClip(clipId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/clips/$clipId"
        return try {
            val uid = requireUserId()
            require(clipId.isNotBlank()) { "Clip ID cannot be blank" }
            val docRef = db.collection("users").document(uid).collection("clips").document(clipId)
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

    suspend fun saveStudioProject(project: StudioProject): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studioProjects"
        return try {
            val uid = requireUserId()
            val colRef = db.collection("users").document(uid).collection("studioProjects")
            val docRef = if (project.id.isNotBlank()) colRef.document(project.id) else colRef.document()
            docPath = docRef.path
            if (project.id.isNotBlank()) {
                val existing = docRef.get().await()
                if (existing.exists()) {
                    val updates = mutableMapOf<String, Any>(
                        "title" to project.title.ifBlank { "Untitled Studio Video" }.take(160),
                        "promptText" to project.promptText.ifBlank { "Viral story" }.take(2000),
                        "voicePersona" to VoicePersona.fromRaw(project.voicePersona).name,
                        "visualStyle" to VisualStyle.fromRaw(project.visualStyle).name,
                        "captionStyle" to CaptionStyle.fromRaw(project.captionStyle).name,
                        "scenes" to project.scenes.take(24).map { it.toMap() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    project.exportedVideoPath?.take(500)?.let { updates["exportedVideoPath"] = it }
                    docRef.update(updates).await()
                    return Result.success(docRef.id)
                }
            }
            docRef.set(project.toCreateMap(uid)).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStudioProjectScenes(
        projectId: String,
        title: String,
        promptText: String,
        voicePersona: VoicePersona,
        visualStyle: VisualStyle,
        captionStyle: CaptionStyle,
        scenes: List<StudioScene>,
        exportedVideoPath: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studioProjects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("studioProjects").document(projectId)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "title" to title.ifBlank { "Untitled Studio Video" }.take(160),
                "promptText" to promptText.ifBlank { "Viral story" }.take(2000),
                "voicePersona" to voicePersona.name,
                "visualStyle" to visualStyle.name,
                "captionStyle" to captionStyle.name,
                "scenes" to scenes.take(24).map { it.toMap() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            exportedVideoPath?.take(500)?.let { updates["exportedVideoPath"] = it }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStudioProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/studioProjects/$projectId"
        return try {
            val uid = requireUserId()
            require(projectId.isNotBlank()) { "Project ID cannot be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("studioProjects").document(projectId)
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
