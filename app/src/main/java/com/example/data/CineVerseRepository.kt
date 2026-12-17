package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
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
import kotlin.math.roundToInt

class CineVerseRepository(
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
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    private fun requireAdminUid(): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Please sign in with Google first.")
        check(isAdminUser(user.email, user.isEmailVerified)) {
            "Admin access restricted to $ADMIN_EMAIL."
        }
        return user.uid
    }

    fun observeMovies(): Flow<List<Movie>> = flow {
        val uid = requireUserId()
        val path = "movies"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Movie::class.java,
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

    fun observeWatchlistIds(userId: String): Flow<Set<String>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$userId/watchlist"
        emitAll(
            db.collection("users")
                .document(userId)
                .collection("watchlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WatchlistEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.movieId.ifBlank { it.id } }
                        .filter { it.isNotBlank() }
                        .toSet()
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

    suspend fun addToWatchlist(userId: String, movieId: String): Result<Unit> {
        val docPath = "users/$userId/watchlist/$movieId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(movieId.isNotBlank()) { "Movie ID cannot be blank." }
            db.collection("users")
                .document(userId)
                .collection("watchlist")
                .document(movieId)
                .set(
                    mapOf(
                        "movieId" to movieId,
                        "addedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromWatchlist(userId: String, movieId: String): Result<Unit> {
        val docPath = "users/$userId/watchlist/$movieId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            require(movieId.isNotBlank()) { "Movie ID cannot be blank." }
            db.collection("users")
                .document(userId)
                .collection("watchlist")
                .document(movieId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveMovie(draft: MovieDraft): Result<Unit> {
        val existingId = draft.id?.trim()?.takeIf { it.isNotEmpty() }
        val docPath = if (existingId != null) "movies/$existingId" else "movies"
        return try {
            val adminUid = requireAdminUid()
            val title = draft.title.trim()
            val description = draft.description.trim()
            val category = if (draft.category == "Web Series") "Web Series" else "Movie"
            val genre = draft.genre.trim().ifBlank { "Drama" }
            val releaseYear = (draft.releaseYear.trim().toLongOrNull() ?: 2026L).coerceIn(1900L, 2100L)
            val duration = draft.duration.trim().take(40)
            val rating = ((draft.rating.toDouble().coerceIn(0.0, 10.0)) * 10.0).roundToInt() / 10.0
            val thumbnailUrl = draft.thumbnailUrl.trim()
            val videoUrl = draft.videoUrl.trim()
            val downloadUrl = draft.downloadUrl.trim()

            require(title.length in 1..120) { "Title must be between 1 and 120 characters." }
            require(description.length <= 2000) { "Description must be 2000 characters or fewer." }
            require(genre.length in 1..60) { "Genre must be between 1 and 60 characters." }
            require(thumbnailUrl.length <= 250000) { "Thumbnail image is too large; choose a smaller image or URL." }
            require(videoUrl.length in 1..2000) { "A valid .mp4 or YouTube video URL is required." }
            require(downloadUrl.length <= 2000) { "Download URL must be 2000 characters or fewer." }

            if (existingId == null) {
                val docRef = db.collection("movies").document()
                val payload = mapOf(
                    "title" to title,
                    "description" to description,
                    "category" to category,
                    "genre" to genre,
                    "releaseYear" to releaseYear,
                    "duration" to duration,
                    "rating" to rating,
                    "featured" to draft.featured,
                    "thumbnailUrl" to thumbnailUrl,
                    "videoUrl" to videoUrl,
                    "downloadUrl" to downloadUrl,
                    "uploadedByUid" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else {
                val payload = mapOf(
                    "title" to title,
                    "description" to description,
                    "category" to category,
                    "genre" to genre,
                    "releaseYear" to releaseYear,
                    "duration" to duration,
                    "rating" to rating,
                    "featured" to draft.featured,
                    "thumbnailUrl" to thumbnailUrl,
                    "videoUrl" to videoUrl,
                    "downloadUrl" to downloadUrl,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                db.collection("movies").document(existingId).update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val op = if (existingId == null) OperationType.CREATE else OperationType.UPDATE
            handleFirestoreError(e, op, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMovie(movieId: String): Result<Unit> {
        val docPath = "movies/$movieId"
        return try {
            requireAdminUid()
            require(movieId.isNotBlank()) { "Movie ID cannot be blank." }
            db.collection("movies").document(movieId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAppReleaseConfig(): Flow<AppReleaseConfig?> = flow {
        val uid = requireUserId()
        val path = "app_config/release"
        emitAll(
            db.collection("app_config")
                .document("release")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            AppReleaseConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveAppReleaseConfig(
        apkUrl: String,
        versionName: String,
        releaseNotes: String,
    ): Result<Unit> {
        val docPath = "app_config/release"
        return try {
            val adminUid = requireAdminUid()
            val cleanUrl = apkUrl.trim()
            val cleanVersion = versionName.trim().ifBlank { "1.0.0" }
            val cleanNotes = releaseNotes.trim()

            require(cleanUrl.length <= 2000) { "APK URL must be 2000 characters or fewer." }
            require(cleanVersion.length in 1..32) { "Version must be 1 to 32 characters." }
            require(cleanNotes.length <= 500) { "Release notes must be 500 characters or fewer." }

            db.collection("app_config")
                .document("release")
                .set(
                    mapOf(
                        "apkUrl" to cleanUrl,
                        "versionName" to cleanVersion,
                        "releaseNotes" to cleanNotes,
                        "updatedByUid" to adminUid,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
