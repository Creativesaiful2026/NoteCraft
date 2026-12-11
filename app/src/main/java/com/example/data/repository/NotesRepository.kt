package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Note
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.example.ui.theme.NoteColorPalette
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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

class NotesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeNotes(userId: String): Flow<List<Note>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user read." }
        val path = "users/$uid/notes"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("notes")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Note::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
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

    suspend fun getNote(userId: String, noteId: String): Result<Note?> {
        val path = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user get." }
            require(noteId.isNotBlank()) { "Note ID must not be blank" }
            val snapshot = db.collection("users")
                .document(uid)
                .collection("notes")
                .document(noteId)
                .get()
                .await()
            val note = snapshot.toObject(
                Note::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
            Result.success(note)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun createNote(
        userId: String,
        title: String,
        content: String,
        colorKey: String,
        pinned: Boolean,
        tags: List<String>,
    ): Result<String> {
        var docPath = "users/$userId/notes"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user write." }
            val cleanTitle = title.trim().take(Note.MAX_TITLE_LENGTH)
            val cleanContent = content.trimEnd().take(Note.MAX_CONTENT_LENGTH)
            require(cleanTitle.isNotEmpty() || cleanContent.isNotEmpty()) {
                "Note cannot be completely empty."
            }
            val cleanColorKey = NoteColorPalette.fromKey(colorKey).key
            val cleanTags = sanitizeTags(tags)

            val docRef = db.collection("users").document(uid).collection("notes").document()
            docPath = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "content" to cleanContent,
                "colorKey" to cleanColorKey,
                "pinned" to pinned,
                "archived" to false,
                "tags" to cleanTags,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateNote(
        userId: String,
        noteId: String,
        title: String,
        content: String,
        colorKey: String,
        pinned: Boolean,
        archived: Boolean,
        tags: List<String>,
    ): Result<Unit> {
        var docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user update." }
            require(noteId.isNotBlank()) { "Note ID must not be blank for update." }

            val cleanTitle = title.trim().take(Note.MAX_TITLE_LENGTH)
            val cleanContent = content.trimEnd().take(Note.MAX_CONTENT_LENGTH)
            require(cleanTitle.isNotEmpty() || cleanContent.isNotEmpty()) {
                "Note cannot be completely empty."
            }
            val cleanColorKey = NoteColorPalette.fromKey(colorKey).key
            val cleanTags = sanitizeTags(tags)

            val docRef = db.collection("users")
                .document(uid)
                .collection("notes")
                .document(noteId)
            docPath = docRef.path

            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "content" to cleanContent,
                    "colorKey" to cleanColorKey,
                    "pinned" to pinned,
                    "archived" to archived,
                    "tags" to cleanTags,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun togglePin(userId: String, noteId: String, pinned: Boolean): Result<Unit> {
        var docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user pin toggle." }
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "pinned" to pinned,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun toggleArchive(userId: String, noteId: String, archived: Boolean): Result<Unit> {
        var docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user archive toggle." }
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "archived" to archived,
                    "pinned" to false,
                    "updatedAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
        var docPath = "users/$userId/notes/$noteId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch; refusing cross-user delete." }
            require(noteId.isNotBlank()) { "Note ID must not be blank." }
            val docRef = db.collection("users").document(uid).collection("notes").document(noteId)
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

    private fun sanitizeTags(tags: List<String>): List<String> =
        tags.asSequence()
            .map { it.trim().lowercase().take(Note.MAX_TAG_LENGTH) }
            .filter { it.isNotEmpty() }
            .distinct()
            .take(Note.MAX_TAGS)
            .toList()
}
