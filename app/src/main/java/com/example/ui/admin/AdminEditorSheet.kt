package com.example.ui.admin

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MovieDraft
import com.example.ui.components.CineThumbnail
import com.example.ui.theme.CineBackground
import com.example.ui.theme.CineBorder
import com.example.ui.theme.CineGold
import com.example.ui.theme.CineRed
import com.example.ui.theme.CineSurface
import com.example.ui.theme.CineSurfaceElevated
import com.example.ui.theme.CineTextMuted
import com.example.ui.theme.CineTextSecondary
import com.example.ui.theme.CineWhite
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.roundToInt

private suspend fun encodePickedImageToDataUri(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: return@withContext null

            val maxDim = 480
            val scale = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true)
            } else {
                decoded
            }

            val out = ByteArrayOutputStream()
            var quality = 72
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 160_000 && quality > 30) {
                out.reset()
                quality -= 12
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()

            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            "data:image/jpeg;base64,$b64"
        } catch (_: Exception) {
            null
        }
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminEditorSheet(
    initialDraft: MovieDraft,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (MovieDraft) -> Unit,
    onFeedback: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draft by remember(initialDraft) { mutableStateOf(initialDraft) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val dataUri = encodePickedImageToDataUri(context, uri)
                if (dataUri != null) {
                    draft = draft.copy(thumbnailUrl = dataUri)
                    onFeedback("Thumbnail selected from device")
                } else {
                    onFeedback("Could not read selected image")
                }
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CineBackground,
        unfocusedContainerColor = CineBackground,
        focusedBorderColor = CineRed,
        unfocusedBorderColor = CineBorder,
        focusedTextColor = CineWhite,
        unfocusedTextColor = CineWhite,
        cursorColor = CineRed,
    )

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (draft.id == null) "Upload Movie / Web Series" else "Edit Title",
                style = MaterialTheme.typography.headlineMedium,
                color = CineWhite,
            )

            OutlinedTextField(
                value = draft.title,
                onValueChange = { draft = draft.copy(title = it); validationError = null },
                label = { Text("Title *") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_title_input"),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("Movie", "Web Series").forEach { option ->
                    val selected = draft.category == option
                    FilterChip(
                        selected = selected,
                        onClick = { draft = draft.copy(category = option) },
                        label = { Text(option) },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = CineBackground,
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
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = draft.genre,
                    onValueChange = { draft = draft.copy(genre = it) },
                    label = { Text("Genre") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = draft.releaseYear,
                    onValueChange = { draft = draft.copy(releaseYear = it.filter { ch -> ch.isDigit() }.take(4)) },
                    label = { Text("Year") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = fieldColors,
                    modifier = Modifier.width(104.dp),
                )
            }

            OutlinedTextField(
                value = draft.duration,
                onValueChange = { draft = draft.copy(duration = it) },
                label = { Text("Duration / Episodes (e.g., 2h 15m)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Surface(
                color = CineBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Custom Rating",
                            style = MaterialTheme.typography.titleSmall,
                            color = CineWhite,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = CineGold,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = String.format(Locale.US, "%.1f / 10", draft.rating),
                                style = MaterialTheme.typography.titleSmall,
                                color = CineGold,
                            )
                        }
                    }
                    Slider(
                        value = draft.rating,
                        onValueChange = { value ->
                            val snapped = (value * 10f).roundToInt() / 10f
                            draft = draft.copy(rating = snapped.coerceIn(0f, 10f))
                        },
                        valueRange = 0f..10f,
                        colors = SliderDefaults.colors(
                            thumbColor = CineRed,
                            activeTrackColor = CineRed,
                            inactiveTrackColor = CineSurfaceElevated,
                        ),
                        modifier = Modifier.testTag("admin_rating_slider"),
                    )
                }
            }

            Surface(
                color = CineBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Featured Movie",
                            style = MaterialTheme.typography.titleSmall,
                            color = CineWhite,
                        )
                        Text(
                            text = "Showcase in the Home Hero Banner",
                            style = MaterialTheme.typography.bodySmall,
                            color = CineTextSecondary,
                        )
                    }
                    Switch(
                        checked = draft.featured,
                        onCheckedChange = { draft = draft.copy(featured = it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = CineWhite,
                            checkedTrackColor = CineRed,
                            uncheckedThumbColor = CineTextSecondary,
                            uncheckedTrackColor = CineSurfaceElevated,
                        ),
                        modifier = Modifier.testTag("admin_featured_switch"),
                    )
                }
            }

            Surface(
                color = CineBackground,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CineBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Thumbnail (Device Upload or Image URL)",
                        style = MaterialTheme.typography.titleSmall,
                        color = CineWhite,
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 90.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CineSurfaceElevated)
                        ) {
                            CineThumbnail(
                                thumbnailUrl = draft.thumbnailUrl,
                                contentDescription = "Thumbnail preview",
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                border = BorderStroke(1.dp, CineRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CineWhite),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_pick_thumbnail_button"),
                            ) {
                                Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pick from Device")
                            }
                            if (draft.thumbnailUrl.startsWith("data:image")) {
                                Text(
                                    text = "Device image attached",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CineTextSecondary,
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = if (draft.thumbnailUrl.startsWith("data:image")) "" else draft.thumbnailUrl,
                        onValueChange = { draft = draft.copy(thumbnailUrl = it) },
                        label = { Text("Or paste Image URL") },
                        placeholder = { Text("https://...", color = CineTextMuted) },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_thumbnail_url_input"),
                    )
                }
            }

            OutlinedTextField(
                value = draft.videoUrl,
                onValueChange = { draft = draft.copy(videoUrl = it); validationError = null },
                label = { Text("Video URL (.mp4 or YouTube) *") },
                placeholder = { Text("https://...mp4 or https://youtu.be/...", color = CineTextMuted) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_video_url_input"),
            )

            OutlinedTextField(
                value = draft.downloadUrl,
                onValueChange = { draft = draft.copy(downloadUrl = it) },
                label = { Text("Custom Download URL (optional, defaults to Video URL)") },
                placeholder = { Text("https://.../movie.mp4", color = CineTextMuted) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_download_url_input"),
            )

            OutlinedTextField(
                value = draft.description,
                onValueChange = { draft = draft.copy(description = it) },
                label = { Text("Synopsis / Description") },
                minLines = 3,
                maxLines = 5,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = CineRed,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, CineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CineWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = {
                        when {
                            draft.title.trim().isEmpty() -> {
                                validationError = "Please enter a title."
                            }
                            draft.videoUrl.trim().isEmpty() -> {
                                validationError = "Please enter an .mp4 or YouTube URL."
                            }
                            else -> onSave(draft)
                        }
                    },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CineRed,
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("admin_save_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CineWhite,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(
                            text = if (draft.id == null) "Publish Now" else "Save Changes",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminApkReleaseSheet(
    initialApkUrl: String,
    initialVersionName: String,
    initialReleaseNotes: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (apkUrl: String, versionName: String, releaseNotes: String) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var apkUrl by remember(initialApkUrl) { mutableStateOf(initialApkUrl) }
    var versionName by remember(initialVersionName) { mutableStateOf(initialVersionName.ifBlank { "1.0.0" }) }
    var releaseNotes by remember(initialReleaseNotes) { mutableStateOf(initialReleaseNotes) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = CineBackground,
        unfocusedContainerColor = CineBackground,
        focusedBorderColor = CineRed,
        unfocusedBorderColor = CineBorder,
        focusedTextColor = CineWhite,
        unfocusedTextColor = CineWhite,
        cursorColor = CineRed,
    )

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Configure APK Download Link",
                style = MaterialTheme.typography.headlineMedium,
                color = CineWhite,
            )
            Text(
                text = "Publish a direct .apk URL so viewers can download or update CineVerse from the Me tab.",
                style = MaterialTheme.typography.bodyMedium,
                color = CineTextSecondary,
            )

            OutlinedTextField(
                value = apkUrl,
                onValueChange = { apkUrl = it },
                label = { Text("APK Download URL") },
                placeholder = { Text("https://.../CineVerse.apk", color = CineTextMuted) },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_apk_url_input"),
            )

            OutlinedTextField(
                value = versionName,
                onValueChange = { versionName = it.take(32) },
                label = { Text("Version Name (e.g., 1.0.0)") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_apk_version_input"),
            )

            OutlinedTextField(
                value = releaseNotes,
                onValueChange = { releaseNotes = it.take(500) },
                label = { Text("Release Notes (optional)") },
                minLines = 2,
                maxLines = 4,
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    border = BorderStroke(1.dp, CineBorder),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CineWhite),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                ) {
                    Text("Cancel")
                }

                Button(
                    onClick = { onSave(apkUrl, versionName, releaseNotes) },
                    enabled = !isSaving,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CineRed,
                        contentColor = CineWhite,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(50.dp)
                        .testTag("admin_apk_save_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = CineWhite,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text("Save APK Link", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
