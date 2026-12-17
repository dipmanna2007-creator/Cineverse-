package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_EMAIL = "dipmanna2007@gmail.com"
const val DEVELOPER_EMAIL = "dipmanna2007@gmail.com"

fun isAdminUser(email: String?, emailVerified: Boolean): Boolean {
    return email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true && emailVerified
}

@Keep
@IgnoreExtraProperties
data class Movie(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Movie",
    val genre: String = "Action",
    val releaseYear: Long = 2026L,
    val duration: String = "",
    val rating: Double = 8.0,
    val featured: Boolean = false,
    val thumbnailUrl: String = "",
    val videoUrl: String = "",
    val downloadUrl: String = "",
    val uploadedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveDownloadUrl(): String = downloadUrl.trim().ifBlank { videoUrl.trim() }
}

@Keep
@IgnoreExtraProperties
data class WatchlistEntry(
    @DocumentId val id: String = "",
    val movieId: String = "",
    @ServerTimestamp val addedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AppReleaseConfig(
    @DocumentId val id: String = "",
    val apkUrl: String = "",
    val versionName: String = "1.0.0",
    val releaseNotes: String = "",
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class CineTab(val label: String) {
    HOME("Home"),
    SEARCH("Search"),
    MY_LIST("My List"),
    ME("Me"),
}

enum class ContentCategoryFilter(val label: String) {
    ALL("All"),
    MOVIE("Movies"),
    WEB_SERIES("Web Series"),
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MovieDraft(
    val id: String? = null,
    val title: String = "",
    val description: String = "",
    val category: String = "Movie",
    val genre: String = "Action",
    val releaseYear: String = "2026",
    val duration: String = "",
    val rating: Float = 8.5f,
    val featured: Boolean = false,
    val thumbnailUrl: String = "",
    val videoUrl: String = "",
    val downloadUrl: String = "",
)

fun extractYouTubeVideoId(rawUrl: String): String? {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty()) return null
    val patterns = listOf(
        Regex("""(?:youtube\.com/watch\?(?:.*&)?v=|youtu\.be/|youtube\.com/embed/|youtube\.com/shorts/)([A-Za-z0-9_-]{11})"""),
        Regex("""^([A-Za-z0-9_-]{11})$"""),
    )
    for (pattern in patterns) {
        val match = pattern.find(trimmed)
        if (match != null) return match.groupValues[1]
    }
    return null
}

fun isYouTubeUrl(rawUrl: String): Boolean = extractYouTubeVideoId(rawUrl) != null
