package com.example.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Environment
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Movie
import com.example.data.isYouTubeUrl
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

fun downloadMovieFile(
    context: Context,
    movie: Movie,
    onFeedback: (String) -> Unit,
) {
    val targetUrl = movie.effectiveDownloadUrl()
    if (targetUrl.isBlank()) {
        onFeedback("No download URL available for \"${movie.title}\".")
        return
    }
    if (movie.downloadUrl.isBlank() && isYouTubeUrl(targetUrl)) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
            context.startActivity(intent)
            onFeedback("Opening source link for \"${movie.title}\"")
        } catch (e: Exception) {
            onFeedback("Could not open link: ${e.localizedMessage ?: "Unknown error"}")
        }
        return
    }

    try {
        val uri = Uri.parse(targetUrl)
        val safeTitle = movie.title.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "cineverse_video" }
        val fileName = "$safeTitle.mp4"
        val request = DownloadManager.Request(uri).apply {
            setTitle(movie.title)
            setDescription("Downloading via CineVerse")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (manager != null) {
            manager.enqueue(request)
            onFeedback("Downloading \"${movie.title}\" to Downloads/$fileName")
        } else {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)))
            onFeedback("Opened download link in browser")
        } catch (_: Exception) {
            onFeedback("Download failed: ${e.localizedMessage ?: "Invalid URL"}")
        }
    }
}

fun downloadApkFile(
    context: Context,
    apkUrl: String,
    versionName: String,
    onFeedback: (String) -> Unit,
) {
    val cleanUrl = apkUrl.trim()
    if (cleanUrl.isBlank()) {
        onFeedback("No APK download link has been published yet.")
        return
    }
    try {
        val uri = Uri.parse(cleanUrl)
        val safeVersion = versionName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "latest" }
        val fileName = "CineVerse-$safeVersion.apk"
        val request = DownloadManager.Request(uri).apply {
            setTitle("CineVerse $versionName APK")
            setDescription("Downloading CineVerse Android installer")
            setMimeType("application/vnd.android.package-archive")
            setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            setAllowedOverMetered(true)
            setAllowedOverRoaming(true)
        }
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
        if (manager != null) {
            manager.enqueue(request)
            onFeedback("Downloading $fileName to Downloads folder")
        } else {
            context.startActivity(Intent(Intent.ACTION_VIEW, uri))
        }
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
            onFeedback("Opened APK download link in browser")
        } catch (_: Exception) {
            onFeedback("APK download failed: ${e.localizedMessage ?: "Invalid URL"}")
        }
    }
}

@Composable
fun CineThumbnail(
    thumbnailUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val decodedBitmap = remember(thumbnailUrl) {
        if (thumbnailUrl.startsWith("data:image")) {
            try {
                val base64Part = thumbnailUrl.substringAfter("base64,", "")
                if (base64Part.isNotEmpty()) {
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                } else null
            } catch (_: Exception) {
                null
            }
        } else null
    }

    when {
        decodedBitmap != null -> {
            Image(
                bitmap = decodedBitmap,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
            )
        }
        thumbnailUrl.isNotBlank() && !thumbnailUrl.startsWith("data:image") -> {
            AsyncImage(
                model = thumbnailUrl,
                contentDescription = contentDescription,
                modifier = modifier,
                contentScale = contentScale,
                placeholder = painterResource(id = R.drawable.img_cineverse_hero),
                error = painterResource(id = R.drawable.img_cineverse_hero),
            )
        }
        else -> {
            Box(
                modifier = modifier.background(CineSurfaceElevated),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_cineverse_hero),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CineBackground.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Movie,
                        contentDescription = null,
                        tint = CineRed.copy(alpha = 0.85f),
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun HeroBanner(
    featuredMovie: Movie?,
    inWatchlist: Boolean,
    isAdmin: Boolean,
    onPlay: (Movie) -> Unit,
    onToggleWatchlist: (Movie) -> Unit,
    onOpenDetails: (Movie) -> Unit,
    onAdminUploadClick: () -> Unit,
) {
    if (featuredMovie == null) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(CineSurface)
                .testTag("empty_hero_banner")
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_cineverse_hero),
                contentDescription = "Empty catalog hero banner",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                CineBackground.copy(alpha = 0.45f),
                                CineBackground.copy(alpha = 0.82f),
                                CineBackground.copy(alpha = 0.96f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = CineRed.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CineRed.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = "CINEVERSE ORIGINALS",
                        style = MaterialTheme.typography.labelSmall,
                        color = CineRed,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "No movies uploaded yet",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CineWhite,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isAdmin) {
                        "Upload your first movie or web series to publish it in real time across all CineVerse devices."
                    } else {
                        "New movies and web series will appear here automatically as soon as they are published."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = CineTextSecondary,
                    textAlign = TextAlign.Center,
                )
                if (isAdmin) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onAdminUploadClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CineRed,
                            contentColor = CineWhite,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("empty_hero_upload_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Upload,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Upload First Title", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(410.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable { onOpenDetails(featuredMovie) }
            .testTag("featured_hero_banner")
    ) {
        CineThumbnail(
            thumbnailUrl = featuredMovie.thumbnailUrl,
            contentDescription = featuredMovie.title,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            CineBackground.copy(alpha = 0.50f),
                            CineBackground.copy(alpha = 0.96f),
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CineRed,
                ) {
                    Text(
                        text = if (featuredMovie.featured) "FEATURED" else featuredMovie.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = CineWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CineSurfaceElevated.copy(alpha = 0.85f),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Rating",
                            tint = CineGold,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", featuredMovie.rating),
                            style = MaterialTheme.typography.labelSmall,
                            color = CineWhite,
                        )
                    }
                }
                Text(
                    text = "${featuredMovie.genre} • ${featuredMovie.releaseYear}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CineTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = featuredMovie.title,
                style = MaterialTheme.typography.displaySmall,
                color = CineWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (featuredMovie.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = featuredMovie.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CineTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onPlay(featuredMovie) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CineRed,
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_play_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Play", style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = { onToggleWatchlist(featuredMovie) },
                    border = BorderStroke(1.dp, CineWhite.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CineSurface.copy(alpha = 0.72f),
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("hero_watchlist_button"),
                ) {
                    Icon(
                        imageVector = if (inWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (inWatchlist) "In List" else "+ List",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Surface(
                    onClick = { onOpenDetails(featuredMovie) },
                    shape = RoundedCornerShape(10.dp),
                    color = CineSurface.copy(alpha = 0.75f),
                    border = BorderStroke(1.dp, CineBorder),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("hero_info_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Title info",
                            tint = CineWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MoviePosterCard(
    movie: Movie,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .width(136.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("movie_card_${movie.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(12.dp))
                .background(CineSurfaceElevated)
        ) {
            CineThumbnail(
                thumbnailUrl = movie.thumbnailUrl,
                contentDescription = movie.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = CineBackground.copy(alpha = 0.82f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = CineGold,
                        modifier = Modifier.size(11.dp),
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", movie.rating),
                        style = MaterialTheme.typography.labelSmall,
                        color = CineWhite,
                    )
                }
            }

            if (movie.featured) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CineRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = "TOP",
                        style = MaterialTheme.typography.labelSmall,
                        color = CineWhite,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = movie.title,
            style = MaterialTheme.typography.titleSmall,
            color = CineWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = "${movie.category} • ${movie.releaseYear}",
            style = MaterialTheme.typography.bodySmall,
            color = CineTextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HorizontalMovieRow(
    title: String,
    movies: List<Movie>,
    onMovieClick: (Movie) -> Unit,
) {
    if (movies.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = CineWhite,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(movies, key = { it.id }) { movie ->
                MoviePosterCard(
                    movie = movie,
                    onClick = { onMovieClick(movie) },
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailBottomSheet(
    movie: Movie,
    inWatchlist: Boolean,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onPlay: (Movie) -> Unit,
    onToggleWatchlist: (Movie) -> Unit,
    onDownloadFeedback: (String) -> Unit,
    onEdit: (Movie) -> Unit,
    onDelete: (Movie) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CineSurface,
        contentColor = CineWhite,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(CineSurfaceElevated),
            ) {
                CineThumbnail(
                    thumbnailUrl = movie.thumbnailUrl,
                    contentDescription = movie.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, CineSurface.copy(alpha = 0.85f))
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CineRed,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp),
                ) {
                    Text(
                        text = movie.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = CineWhite,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = movie.title,
                style = MaterialTheme.typography.headlineMedium,
                color = CineWhite,
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CineSurfaceElevated,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = "Rating",
                            tint = CineGold,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f / 10", movie.rating),
                            style = MaterialTheme.typography.labelMedium,
                            color = CineWhite,
                        )
                    }
                }
                Text(
                    text = "${movie.releaseYear} • ${movie.genre}" +
                        if (movie.duration.isNotBlank()) " • ${movie.duration}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CineTextSecondary,
                )
            }

            if (movie.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = movie.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = CineTextSecondary,
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = { onPlay(movie) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CineRed,
                    contentColor = CineWhite,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("detail_play_button"),
            ) {
                Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Play Full Screen", style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onToggleWatchlist(movie) },
                    border = BorderStroke(1.dp, CineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CineSurfaceElevated,
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_watchlist_button"),
                ) {
                    Icon(
                        imageVector = if (inWatchlist) Icons.Filled.Check else Icons.Filled.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (inWatchlist) "In My List" else "+ List",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = { downloadMovieFile(context, movie, onDownloadFeedback) },
                    border = BorderStroke(1.dp, CineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = CineSurfaceElevated,
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_download_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (isAdmin) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    color = CineBackground,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CineRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "ADMIN CONTROLS",
                            style = MaterialTheme.typography.labelSmall,
                            color = CineRed,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { onEdit(movie) },
                                border = BorderStroke(1.dp, CineBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CineWhite),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_detail_edit_button"),
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit")
                            }
                            Button(
                                onClick = { onDelete(movie) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CineRed.copy(alpha = 0.2f),
                                    contentColor = CineRed,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("admin_detail_delete_button"),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}
