package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.CineTab
import com.example.data.CineVerseRepository
import com.example.data.UiState
import com.example.data.isAdminUser
import com.example.ui.CineVerseViewModel
import com.example.ui.admin.AdminApkReleaseSheet
import com.example.ui.admin.AdminEditorSheet
import com.example.ui.components.MovieDetailBottomSheet
import com.example.ui.player.VideoPlayerScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MeScreen
import com.example.ui.screens.MyListScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.CineBackground
import com.example.ui.theme.CineRed
import com.example.ui.theme.CineSurface
import com.example.ui.theme.CineTextMuted
import com.example.ui.theme.CineVerseTheme
import com.example.ui.theme.CineWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#141414")),
        )
        setContent {
            CineVerseTheme {
                CineVerseRoot()
            }
        }
    }
}

@Composable
private fun CineVerseRoot(auth: FirebaseAuth = Firebase.auth) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = auth.currentUser })
    } else {
        val uid = user.uid
        val isAdmin = isAdminUser(user.email, user.isEmailVerified)
        val userEmail = user.email.orEmpty()
        val userName = user.displayName.orEmpty()

        key(uid) {
            val viewModel: CineVerseViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY]) {
                            "APPLICATION_KEY missing from CreationExtras"
                        }
                        val dbId = app.getString(R.string.firestore_database_id)
                        val db = FirebaseFirestore.getInstance(dbId)
                        CineVerseViewModel(
                            repository = CineVerseRepository(db = db, auth = auth),
                            currentUserId = uid,
                            isAdmin = isAdmin,
                            userEmail = userEmail,
                            userName = userName,
                        )
                    }
                }
            )
            CineVerseAppScaffold(viewModel = viewModel)
        }
    }
}

@Composable
private fun CineVerseAppScaffold(viewModel: CineVerseViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.categoryFilter.collectAsStateWithLifecycle()
    val moviesState by viewModel.moviesState.collectAsStateWithLifecycle()
    val watchlistState by viewModel.watchlistIdsState.collectAsStateWithLifecycle()
    val selectedMovie by viewModel.selectedMovie.collectAsStateWithLifecycle()
    val playingMovie by viewModel.playingMovie.collectAsStateWithLifecycle()
    val adminDraft by viewModel.adminEditorDraft.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val appReleaseConfig by viewModel.appReleaseConfig.collectAsStateWithLifecycle()
    val apkEditorVisible by viewModel.apkEditorVisible.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    if (selectedTab != CineTab.HOME && playingMovie == null) {
        BackHandler { viewModel.selectTab(CineTab.HOME) }
    }

    val watchlistIds = (watchlistState as? UiState.Success)?.data ?: emptySet()
    val allMovies = (moviesState as? UiState.Success)?.data ?: emptyList()

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = CineBackground,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                NavigationBar(
                    containerColor = CineSurface,
                    contentColor = CineWhite,
                    tonalElevation = 0.dp,
                ) {
                    CineTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        val icon = when (tab) {
                            CineTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                            CineTab.SEARCH -> if (selected) Icons.Filled.Search else Icons.Outlined.Search
                            CineTab.MY_LIST -> if (selected) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder
                            CineTab.ME -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = { Icon(imageVector = icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = CineRed,
                                selectedTextColor = CineWhite,
                                unselectedIconColor = CineTextMuted,
                                unselectedTextColor = CineTextMuted,
                                indicatorColor = CineRed.copy(alpha = 0.16f),
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .padding(top = 8.dp)
                ) {
                    when (selectedTab) {
                        CineTab.HOME -> HomeScreen(
                            moviesState = moviesState,
                            watchlistIds = watchlistIds,
                            selectedFilter = categoryFilter,
                            isAdmin = viewModel.isAdmin,
                            onSelectFilter = viewModel::selectCategoryFilter,
                            onMovieClick = viewModel::openMovieDetails,
                            onPlay = viewModel::startPlayback,
                            onToggleWatchlist = { movie ->
                                viewModel.toggleWatchlist(movie, watchlistIds.contains(movie.id))
                            },
                            onAdminUploadClick = viewModel::openAdminUpload,
                        )

                        CineTab.SEARCH -> SearchScreen(
                            moviesState = moviesState,
                            searchQuery = searchQuery,
                            onSearchQueryChange = viewModel::updateSearchQuery,
                            onMovieClick = viewModel::openMovieDetails,
                        )

                        CineTab.MY_LIST -> MyListScreen(
                            moviesState = moviesState,
                            watchlistIds = watchlistIds,
                            onMovieClick = viewModel::openMovieDetails,
                        )

                        CineTab.ME -> MeScreen(
                            userName = viewModel.userName,
                            userEmail = viewModel.userEmail,
                            isAdmin = viewModel.isAdmin,
                            movies = allMovies,
                            watchlistCount = watchlistIds.size,
                            appReleaseConfig = appReleaseConfig,
                            onDownloadFeedback = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            onAdminUploadClick = viewModel::openAdminUpload,
                            onAdminConfigureApkClick = viewModel::openApkEditor,
                            onAdminEditMovie = viewModel::openAdminEdit,
                            onAdminDeleteMovie = viewModel::deleteMovie,
                            onSignOut = {
                                signOutUser(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                )
                            },
                        )
                    }
                }
            }
        }

        selectedMovie?.let { movie ->
            MovieDetailBottomSheet(
                movie = movie,
                inWatchlist = watchlistIds.contains(movie.id),
                isAdmin = viewModel.isAdmin,
                onDismiss = viewModel::closeMovieDetails,
                onPlay = viewModel::startPlayback,
                onToggleWatchlist = { target ->
                    viewModel.toggleWatchlist(target, watchlistIds.contains(target.id))
                },
                onDownloadFeedback = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
                onEdit = viewModel::openAdminEdit,
                onDelete = viewModel::deleteMovie,
            )
        }

        if (viewModel.isAdmin) {
            adminDraft?.let { draft ->
                AdminEditorSheet(
                    initialDraft = draft,
                    isSaving = isSaving,
                    onDismiss = viewModel::closeAdminEditor,
                    onSave = viewModel::saveMovie,
                    onFeedback = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                )
            }

            if (apkEditorVisible) {
                AdminApkReleaseSheet(
                    initialApkUrl = appReleaseConfig?.apkUrl.orEmpty(),
                    initialVersionName = appReleaseConfig?.versionName ?: "1.0.0",
                    initialReleaseNotes = appReleaseConfig?.releaseNotes.orEmpty(),
                    isSaving = isSaving,
                    onDismiss = viewModel::closeApkEditor,
                    onSave = viewModel::saveAppReleaseConfig,
                )
            }
        }

        playingMovie?.let { movie ->
            VideoPlayerScreen(
                movie = movie,
                onClose = viewModel::stopPlayback,
                onFeedback = { msg ->
                    scope.launch { snackbarHostState.showSnackbar(msg) }
                },
            )
        }
    }
}
