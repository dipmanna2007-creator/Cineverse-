package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppReleaseConfig
import com.example.data.ContentCategoryFilter
import com.example.data.DEVELOPER_EMAIL
import com.example.data.Movie
import com.example.data.UiState
import com.example.ui.components.CineThumbnail
import com.example.ui.components.HeroBanner
import com.example.ui.components.HorizontalMovieRow
import com.example.ui.components.MoviePosterCard
import com.example.ui.components.downloadApkFile
import com.example.ui.theme.CineBackground
import com.example.ui.theme.CineBorder
import com.example.ui.theme.CineGold
import com.example.ui.theme.CineRed
import com.example.ui.theme.CineSurface
import com.example.ui.theme.CineSurfaceElevated
import com.example.ui.theme.CineTextMuted
import com.example.ui.theme.CineTextSecondary
import com.example.ui.theme.CineWhite
import java.util.Locale

@Composable
fun HomeScreen(
    moviesState: UiState<List<Movie>>,
    watchlistIds: Set<String>,
    selectedFilter: ContentCategoryFilter,
    isAdmin: Boolean,
    onSelectFilter: (ContentCategoryFilter) -> Unit,
    onMovieClick: (Movie) -> Unit,
    onPlay: (Movie) -> Unit,
    onToggleWatchlist: (Movie) -> Unit,
    onAdminUploadClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CineBackground)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CineRed,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Movie,
                            contentDescription = "CineVerse",
                            tint = CineWhite,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "CINE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CineWhite,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "VERSE",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CineRed,
                    fontWeight = FontWeight.Bold,
                )
            }

            if (isAdmin) {
                Button(
                    onClick = onAdminUploadClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CineRed,
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("home_admin_upload_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Upload", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(ContentCategoryFilter.entries) { filter ->
                val selected = filter == selectedFilter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
                    label = { Text(filter.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = CineSurface,
                        labelColor = CineTextSecondary,
                        selectedContainerColor = CineRed,
                        selectedLabelColor = CineWhite,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = CineBorder,
                        selectedBorderColor = CineRed,
                    ),
                    modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                )
            }
        }

        when (moviesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CineRed)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = moviesState.message,
                        color = CineRed,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            is UiState.Success -> {
                val filteredMovies = remember(moviesState.data, selectedFilter) {
                    when (selectedFilter) {
                        ContentCategoryFilter.ALL -> moviesState.data
                        ContentCategoryFilter.MOVIE -> moviesState.data.filter { it.category == "Movie" }
                        ContentCategoryFilter.WEB_SERIES -> moviesState.data.filter { it.category == "Web Series" }
                    }
                }
                val featured = remember(filteredMovies) {
                    filteredMovies.firstOrNull { it.featured } ?: filteredMovies.firstOrNull()
                }
                val featuredRow = remember(filteredMovies) { filteredMovies.filter { it.featured } }
                val moviesOnly = remember(filteredMovies) { filteredMovies.filter { it.category == "Movie" } }
                val seriesOnly = remember(filteredMovies) { filteredMovies.filter { it.category == "Web Series" } }
                val topRated = remember(filteredMovies) { filteredMovies.sortedByDescending { it.rating } }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item(key = "hero") {
                        HeroBanner(
                            featuredMovie = featured,
                            inWatchlist = featured != null && watchlistIds.contains(featured.id),
                            isAdmin = isAdmin,
                            onPlay = onPlay,
                            onToggleWatchlist = onToggleWatchlist,
                            onOpenDetails = onMovieClick,
                            onAdminUploadClick = onAdminUploadClick,
                        )
                    }

                    if (filteredMovies.isNotEmpty()) {
                        if (featuredRow.isNotEmpty()) {
                            item(key = "row_featured") {
                                HorizontalMovieRow(
                                    title = "Featured Spotlight",
                                    movies = featuredRow,
                                    onMovieClick = onMovieClick,
                                )
                            }
                        }

                        item(key = "row_recent") {
                            HorizontalMovieRow(
                                title = "Recently Added",
                                movies = filteredMovies,
                                onMovieClick = onMovieClick,
                            )
                        }

                        if (moviesOnly.isNotEmpty() && selectedFilter == ContentCategoryFilter.ALL) {
                            item(key = "row_movies") {
                                HorizontalMovieRow(
                                    title = "Movies",
                                    movies = moviesOnly,
                                    onMovieClick = onMovieClick,
                                )
                            }
                        }

                        if (seriesOnly.isNotEmpty() && selectedFilter == ContentCategoryFilter.ALL) {
                            item(key = "row_series") {
                                HorizontalMovieRow(
                                    title = "Web Series",
                                    movies = seriesOnly,
                                    onMovieClick = onMovieClick,
                                )
                            }
                        }

                        item(key = "row_top_rated") {
                            HorizontalMovieRow(
                                title = "Top Rated",
                                movies = topRated,
                                onMovieClick = onMovieClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    moviesState: UiState<List<Movie>>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onMovieClick: (Movie) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CineBackground)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium,
            color = CineWhite,
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search movies, web series, genres...", color = CineTextMuted) },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = CineTextSecondary)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = CineTextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CineSurface,
                unfocusedContainerColor = CineSurface,
                focusedBorderColor = CineRed,
                unfocusedBorderColor = CineBorder,
                focusedTextColor = CineWhite,
                unfocusedTextColor = CineWhite,
                cursorColor = CineRed,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("search_input_field"),
        )

        Spacer(modifier = Modifier.height(16.dp))

        when (moviesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CineRed)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(moviesState.message, color = CineRed)
                }
            }
            is UiState.Success -> {
                val results = remember(moviesState.data, searchQuery) {
                    val q = searchQuery.trim().lowercase()
                    if (q.isEmpty()) moviesState.data
                    else moviesState.data.filter {
                        it.title.lowercase().contains(q) ||
                            it.genre.lowercase().contains(q) ||
                            it.category.lowercase().contains(q) ||
                            it.description.lowercase().contains(q)
                    }
                }

                if (results.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = CineTextMuted,
                                modifier = Modifier.size(44.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (moviesState.data.isEmpty()) "No movies uploaded yet"
                                else "No matching titles found",
                                style = MaterialTheme.typography.titleMedium,
                                color = CineWhite,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Try searching another title, genre, or category.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CineTextSecondary,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(results, key = { it.id }) { movie ->
                            MoviePosterCard(
                                movie = movie,
                                onClick = { onMovieClick(movie) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MyListScreen(
    moviesState: UiState<List<Movie>>,
    watchlistIds: Set<String>,
    onMovieClick: (Movie) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CineBackground)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = "My List",
            style = MaterialTheme.typography.headlineMedium,
            color = CineWhite,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Synced across your devices in real time",
            style = MaterialTheme.typography.bodyMedium,
            color = CineTextSecondary,
        )
        Spacer(modifier = Modifier.height(16.dp))

        when (moviesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CineRed)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(moviesState.message, color = CineRed)
                }
            }
            is UiState.Success -> {
                val savedMovies = remember(moviesState.data, watchlistIds) {
                    moviesState.data.filter { watchlistIds.contains(it.id) }
                }

                if (savedMovies.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkBorder,
                                contentDescription = null,
                                tint = CineRed,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Your watchlist is empty",
                                style = MaterialTheme.typography.titleLarge,
                                color = CineWhite,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap + List on any movie or web series to save it here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CineTextSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 120.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                    ) {
                        items(savedMovies, key = { it.id }) { movie ->
                            MoviePosterCard(
                                movie = movie,
                                onClick = { onMovieClick(movie) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MeScreen(
    userName: String,
    userEmail: String,
    isAdmin: Boolean,
    movies: List<Movie>,
    watchlistCount: Int,
    appReleaseConfig: AppReleaseConfig?,
    onDownloadFeedback: (String) -> Unit,
    onAdminUploadClick: () -> Unit,
    onAdminConfigureApkClick: () -> Unit,
    onAdminEditMovie: (Movie) -> Unit,
    onAdminDeleteMovie: (Movie) -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CineBackground)
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Me",
                style = MaterialTheme.typography.headlineMedium,
                color = CineWhite,
            )
        }

        item {
            Surface(
                color = CineSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CineRed,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = "Profile",
                                tint = CineWhite,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userName.ifBlank { "CineVerse Viewer" },
                            style = MaterialTheme.typography.titleLarge,
                            color = CineWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = userEmail.ifBlank { "Google Account" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = CineTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isAdmin) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CineRed.copy(alpha = 0.2f),
                            ) {
                                Text(
                                    text = "ADMIN ACCOUNT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CineRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Surface(
                color = CineSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("apk_download_card"),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = CineSurfaceElevated,
                                modifier = Modifier.size(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.SystemUpdate,
                                        contentDescription = "CineVerse APK",
                                        tint = CineRed,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = "CineVerse Android APK",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CineWhite,
                                )
                                Text(
                                    text = "Version ${appReleaseConfig?.versionName?.ifBlank { "1.0.0" } ?: "1.0.0"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CineTextSecondary,
                                )
                            }
                        }
                    }

                    val notes = appReleaseConfig?.releaseNotes.orEmpty()
                    if (notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CineTextSecondary,
                        )
                    }

                    val apkUrl = appReleaseConfig?.apkUrl.orEmpty()
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (apkUrl.isNotBlank()) {
                                downloadApkFile(
                                    context = context,
                                    apkUrl = apkUrl,
                                    versionName = appReleaseConfig?.versionName ?: "1.0.0",
                                    onFeedback = onDownloadFeedback,
                                )
                            } else if (isAdmin) {
                                onAdminConfigureApkClick()
                            } else {
                                onDownloadFeedback("APK download link has not been published yet.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CineRed,
                            contentColor = CineWhite,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("download_apk_button"),
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Download CineVerse APK", style = MaterialTheme.typography.labelLarge)
                    }

                    if (apkUrl.isBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isAdmin) {
                                "Tap above to set your GitHub or hosted .apk download URL."
                            } else {
                                "Official Android installer link synced from the developer."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = CineTextMuted,
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    color = CineSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CineBorder),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = movies.size.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CineWhite,
                        )
                        Text(
                            text = "Catalog Titles",
                            style = MaterialTheme.typography.bodySmall,
                            color = CineTextSecondary,
                        )
                    }
                }
                Surface(
                    color = CineSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CineBorder),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = watchlistCount.toString(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = CineRed,
                        )
                        Text(
                            text = "My List",
                            style = MaterialTheme.typography.bodySmall,
                            color = CineTextSecondary,
                        )
                    }
                }
            }
        }

        item {
            Surface(
                color = CineSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CineBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$DEVELOPER_EMAIL")
                            putExtra(Intent.EXTRA_SUBJECT, "CineVerse App Support")
                        }
                        try {
                            context.startActivity(intent)
                        } catch (_: Exception) {
                        }
                    }
                    .testTag("developer_contact_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CineSurfaceElevated,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = "Developer Contact",
                                tint = CineRed,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Developer Contact",
                            style = MaterialTheme.typography.titleMedium,
                            color = CineWhite,
                        )
                        Text(
                            text = DEVELOPER_EMAIL,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CineRed,
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                Surface(
                    color = CineSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, CineRed.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_panel_section"),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = CineRed,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Admin Studio Panel",
                                style = MaterialTheme.typography.titleLarge,
                                color = CineWhite,
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Upload, edit, rate, feature, or remove movies & web series across all devices.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CineTextSecondary,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onAdminUploadClick,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CineRed,
                                contentColor = CineWhite,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("me_admin_upload_button"),
                        ) {
                            Icon(Icons.Filled.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Upload Movie / Web Series", style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onAdminConfigureApkClick,
                            border = BorderStroke(1.dp, CineBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CineWhite),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("admin_configure_apk_button"),
                        ) {
                            Icon(Icons.Filled.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Configure APK Download Link", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            items(movies, key = { "admin_${it.id}" }) { movie ->
                Surface(
                    color = CineSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CineBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CineThumbnail(
                            thumbnailUrl = movie.thumbnailUrl,
                            contentDescription = movie.title,
                            modifier = Modifier
                                .size(width = 56.dp, height = 78.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = movie.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = CineWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${movie.category} • ${movie.genre}",
                                style = MaterialTheme.typography.bodySmall,
                                color = CineTextSecondary,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = CineGold,
                                    modifier = Modifier.size(13.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = String.format(Locale.US, "%.1f", movie.rating) +
                                        if (movie.featured) " • Featured" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CineTextSecondary,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onAdminEditMovie(movie) },
                            modifier = Modifier.testTag("admin_row_edit_${movie.id}"),
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit title", tint = CineWhite)
                        }
                        IconButton(
                            onClick = { onAdminDeleteMovie(movie) },
                            modifier = Modifier.testTag("admin_row_delete_${movie.id}"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete title", tint = CineRed)
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, CineBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = CineSurface,
                    contentColor = CineWhite,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
