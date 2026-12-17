package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppReleaseConfig
import com.example.data.CineTab
import com.example.data.CineVerseRepository
import com.example.data.ContentCategoryFilter
import com.example.data.Movie
import com.example.data.MovieDraft
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CineVerseViewModel(
    private val repository: CineVerseRepository,
    val currentUserId: String,
    val isAdmin: Boolean,
    val userEmail: String,
    val userName: String,
) : ViewModel() {

    private val _selectedTab = MutableStateFlow(CineTab.HOME)
    val selectedTab: StateFlow<CineTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _categoryFilter = MutableStateFlow(ContentCategoryFilter.ALL)
    val categoryFilter: StateFlow<ContentCategoryFilter> = _categoryFilter.asStateFlow()

    private val _selectedMovie = MutableStateFlow<Movie?>(null)
    val selectedMovie: StateFlow<Movie?> = _selectedMovie.asStateFlow()

    private val _playingMovie = MutableStateFlow<Movie?>(null)
    val playingMovie: StateFlow<Movie?> = _playingMovie.asStateFlow()

    private val _adminEditorDraft = MutableStateFlow<MovieDraft?>(null)
    val adminEditorDraft: StateFlow<MovieDraft?> = _adminEditorDraft.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _apkEditorVisible = MutableStateFlow(false)
    val apkEditorVisible: StateFlow<Boolean> = _apkEditorVisible.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val appReleaseConfig: StateFlow<AppReleaseConfig?> = repository.observeAppReleaseConfig()
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing APK release config", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
        )

    val moviesState: StateFlow<UiState<List<Movie>>> = repository.observeMovies()
        .map<List<Movie>, UiState<List<Movie>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing movies", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync movies"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val watchlistIdsState: StateFlow<UiState<Set<String>>> = repository.observeWatchlistIds(currentUserId)
        .map<Set<String>, UiState<Set<String>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing watchlist", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync My List"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    fun selectTab(tab: CineTab) {
        _selectedTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategoryFilter(filter: ContentCategoryFilter) {
        _categoryFilter.value = filter
    }

    fun openMovieDetails(movie: Movie) {
        _selectedMovie.value = movie
    }

    fun closeMovieDetails() {
        _selectedMovie.value = null
    }

    fun startPlayback(movie: Movie) {
        _selectedMovie.value = null
        _playingMovie.value = movie
    }

    fun stopPlayback() {
        _playingMovie.value = null
    }

    fun toggleWatchlist(movie: Movie, currentlyInList: Boolean) {
        viewModelScope.launch {
            val result = if (currentlyInList) {
                repository.removeFromWatchlist(currentUserId, movie.id)
            } else {
                repository.addToWatchlist(currentUserId, movie.id)
            }
            result.fold(
                onSuccess = {
                    val msg = if (currentlyInList) {
                        "Removed \"${movie.title}\" from My List"
                    } else {
                        "Added \"${movie.title}\" to My List"
                    }
                    _events.tryEmit(msg)
                },
                onFailure = { error ->
                    _events.tryEmit(error.localizedMessage ?: "Could not update My List")
                }
            )
        }
    }

    fun openAdminUpload() {
        if (!isAdmin) return
        _adminEditorDraft.value = MovieDraft()
    }

    fun openAdminEdit(movie: Movie) {
        if (!isAdmin) return
        _selectedMovie.value = null
        _adminEditorDraft.value = MovieDraft(
            id = movie.id,
            title = movie.title,
            description = movie.description,
            category = movie.category,
            genre = movie.genre,
            releaseYear = movie.releaseYear.toString(),
            duration = movie.duration,
            rating = movie.rating.toFloat().coerceIn(0f, 10f),
            featured = movie.featured,
            thumbnailUrl = movie.thumbnailUrl,
            videoUrl = movie.videoUrl,
            downloadUrl = movie.downloadUrl,
        )
    }

    fun closeAdminEditor() {
        _adminEditorDraft.value = null
    }

    fun saveMovie(draft: MovieDraft) {
        if (!isAdmin || _isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveMovie(draft)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _adminEditorDraft.value = null
                    _events.tryEmit(
                        if (draft.id == null) "Uploaded \"${draft.title.trim()}\""
                        else "Updated \"${draft.title.trim()}\""
                    )
                },
                onFailure = { error ->
                    _events.tryEmit(error.localizedMessage ?: "Failed to save title")
                }
            )
        }
    }

    fun deleteMovie(movie: Movie) {
        if (!isAdmin || _isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteMovie(movie.id)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    if (_selectedMovie.value?.id == movie.id) {
                        _selectedMovie.value = null
                    }
                    if (_adminEditorDraft.value?.id == movie.id) {
                        _adminEditorDraft.value = null
                    }
                    _events.tryEmit("Deleted \"${movie.title}\"")
                },
                onFailure = { error ->
                    _events.tryEmit(error.localizedMessage ?: "Failed to delete title")
                }
            )
        }
    }

    fun openApkEditor() {
        if (!isAdmin) return
        _apkEditorVisible.value = true
    }

    fun closeApkEditor() {
        _apkEditorVisible.value = false
    }

    fun saveAppReleaseConfig(apkUrl: String, versionName: String, releaseNotes: String) {
        if (!isAdmin || _isSaving.value) return
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveAppReleaseConfig(apkUrl, versionName, releaseNotes)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _apkEditorVisible.value = false
                    _events.tryEmit("APK download link updated across all devices")
                },
                onFailure = { error ->
                    _events.tryEmit(error.localizedMessage ?: "Failed to save APK link")
                }
            )
        }
    }

    private companion object {
        const val TAG = "CineVerseVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
