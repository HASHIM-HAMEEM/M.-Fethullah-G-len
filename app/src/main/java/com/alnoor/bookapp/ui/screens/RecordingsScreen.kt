package com.alnoor.bookapp.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alnoor.bookapp.audio.StudioPlaybackState
import com.alnoor.bookapp.data.OfflineRecordingLibraryState
import com.alnoor.bookapp.domain.model.AudiobookPlaylist
import com.alnoor.bookapp.domain.model.AudiobookTrack
import com.alnoor.bookapp.domain.model.LocalImportedRecording
import com.alnoor.bookapp.domain.model.formatDurationMs
import com.alnoor.bookapp.domain.model.languageDisplayName
import com.alnoor.bookapp.ui.RecordingsUiState
import com.alnoor.bookapp.ui.components.BookIcons
import com.alnoor.bookapp.ui.components.EditorialSecondaryButton
import com.alnoor.bookapp.ui.components.QafCircleButton
import com.alnoor.bookapp.ui.components.QafPrimaryCapsule
import com.alnoor.bookapp.ui.components.qafBounceClick
import com.alnoor.bookapp.ui.theme.EditorialSerifFontFamily
import com.alnoor.bookapp.ui.theme.LocalAdaptiveLayout
import com.alnoor.bookapp.ui.theme.LocalEditorialPalette
import com.alnoor.bookapp.ui.theme.LocalUiFontFamily
import com.alnoor.bookapp.ui.theme.LocalUiStrings
import java.util.Locale

/**
 * Print-Edition Audio Archive & Local Offline Imports Screen:
 * - Bare Back icon + Serif heading + Editorial underline tabs (`Audio-Only` | `Local Files`)
 * - Flat hairline-separated track rows (zero nested boxes)
 * - Flush-docked audio player when listening here
 */
@Composable
fun RecordingsScreen(
    recordingsState: RecordingsUiState,
    offlineState: OfflineRecordingLibraryState,
    playbackState: StudioPlaybackState,
    playbackPositionMs: StateFlow<Long>,
    onBack: () -> Unit,
    onRefreshCloud: () -> Unit,
    onPlayPlaylistTrack: (AudiobookPlaylist, AudiobookTrack) -> Unit,
    onPlayLocalRecording: (LocalImportedRecording, Boolean) -> Unit,
    onImportSqlite: (Uri) -> Unit,
    onAttachAudioFolder: (Uri) -> Unit,
    onImportSingleAudio: (Uri) -> Unit,
    onClearOfflineCatalog: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekBy: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onRefreshSignedUrl: () -> Unit,
    onDismissPlayer: () -> Unit,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val strings = LocalUiStrings.current
    val uiFont = LocalUiFontFamily.current
    val context = LocalContext.current

    var activeTab by remember { mutableIntStateOf(0) }

    val sqlitePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportSqlite(uri)
    }
    val audioFilePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onImportSingleAudio(uri)
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) onAttachAudioFolder(uri)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = adaptive.maxFeedWidth)
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Bare-Icon Editorial Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                QafCircleButton(
                    icon = BookIcons.BackArrow,
                    contentDescription = if (strings.isEnglish) "Back" else "رجوع",
                    size = 40.dp,
                    iconSize = 19.dp,
                    onClick = onBack,
                )
                Text(
                    text = if (strings.isEnglish) "Audio Archive" else "الأرشيف الصوتي",
                    fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else uiFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = palette.inkPrimary,
                )
            }

            // Editorial Underline Tab Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                listOf(
                    if (strings.isEnglish) "Audio-Only Works" else "أعمال صوتية",
                    if (strings.isEnglish) "Local Files" else "ملفات محلية",
                ).forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    val tabTint = if (idx == 0) palette.audioAccent else palette.accent
                    Column(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { activeTab = idx },
                            )
                            .padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = label,
                            fontFamily = uiFont,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 14.sp,
                            color = if (selected) tabTint else palette.inkMuted,
                        )
                        Box(
                            modifier = Modifier
                                .width(30.dp)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(if (selected) tabTint else Color.Transparent),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = if (playbackState.isActive) 172.dp else 36.dp),
            ) {
                if (activeTab == 0) {
                    val standalone = recordingsState.standalonePlaylists
                    if (recordingsState.isLoadingPlaylists && standalone.isEmpty()) {
                        item(key = "ao_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    color = palette.inkPrimary,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    } else if (standalone.isEmpty()) {
                        item(key = "ao_empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 28.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = if (strings.isEnglish) {
                                        "All book recordings are integrated directly inside their books."
                                    } else {
                                        "جميع تسجيلات الكتب مدمجة داخل صفحات كتبها مباشرة."
                                    },
                                    fontFamily = uiFont,
                                    fontSize = 13.5.sp,
                                    color = palette.inkSecondary,
                                )
                                QafPrimaryCapsule(
                                    label = if (strings.isEnglish) "Refresh" else "تحديث",
                                    onClick = onRefreshCloud,
                                    height = 42.dp,
                                )
                            }
                        }
                    } else {
                        standalone.forEach { playlist ->
                            item(key = "pl_hdr_${playlist.collectionId}") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp, vertical = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = playlist.collectionTitle,
                                        fontFamily = EditorialSerifFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 19.sp,
                                        color = palette.inkPrimary,
                                    )
                                    val meta = listOfNotNull(
                                        playlist.language?.let { languageDisplayName(it, strings.isEnglish) },
                                        if (strings.isEnglish) "${playlist.trackCount} recordings" else "${playlist.trackCount} تسجيلات",
                                        playlist.totalDurationMs.takeIf { it > 0L }?.let { formatDurationMs(it) },
                                    ).joinToString(", ")
                                    Text(
                                        text = meta,
                                        fontFamily = uiFont,
                                        fontSize = 12.5.sp,
                                        color = palette.inkSecondary,
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    color = palette.divider,
                                    thickness = 0.65.dp,
                                )
                            }

                            itemsIndexed(
                                items = playlist.tracks,
                                key = { _, tr -> "pl_tr_${tr.recordingId}" },
                            ) { idx, track ->
                                val isActive = playbackState.recordingId == track.recordingId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isActive) palette.audioSurface else Color.Transparent)
                                        .clickable { onPlayPlaylistTrack(playlist, track) }
                                        .padding(horizontal = 24.dp, vertical = 15.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (isActive && playbackState.isPlaying) {
                                            BookIcons.PauseFilled
                                        } else {
                                            BookIcons.PlayFilled
                                        },
                                        contentDescription = null,
                                        tint = if (isActive) palette.audioAccent else palette.audioAccent.copy(alpha = 0.78f),
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = track.title,
                                            fontFamily = uiFont,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 14.5.sp,
                                            color = palette.inkPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = formatDurationMs(track.durationMs),
                                            fontFamily = uiFont,
                                            fontSize = 12.sp,
                                            color = palette.inkMuted,
                                        )
                                    }
                                    track.sourcePageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                                        Text(
                                            text = if (strings.isEnglish) "Source" else "المصدر",
                                            fontFamily = uiFont,
                                            fontSize = 12.sp,
                                            color = palette.inkSecondary,
                                            textDecoration = TextDecoration.Underline,
                                            modifier = Modifier
                                                .clickable {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    }
                                                }
                                                .padding(vertical = 4.dp),
                                        )
                                    }
                                }
                                if (idx < playlist.tracks.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 24.dp),
                                        color = palette.divider.copy(alpha = 0.7f),
                                        thickness = 0.5.dp,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    item(key = "local_import_section") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = if (strings.isEnglish) "Offline audio import" else "استيراد ملفات محلية",
                                fontFamily = if (strings.isEnglish) EditorialSerifFontFamily else uiFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                color = palette.inkPrimary,
                            )
                            Text(
                                text = if (strings.isEnglish) {
                                    "Import a local recording catalog (.db) with its audio folder, or add individual audio files for offline listening."
                                } else {
                                    "استورد قاعدة تسجيلات محلية مع مجلد الصوت، أو أضف ملفات صوتية للاستماع دون إنترنت."
                                },
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                color = palette.inkSecondary,
                            )

                            recordingsState.importStatusMessage?.let { msg ->
                                Text(
                                    text = msg,
                                    fontFamily = uiFont,
                                    fontSize = 12.5.sp,
                                    color = palette.inkPrimary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(palette.surfaceSubtle, RoundedCornerShape(6.dp))
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                QafPrimaryCapsule(
                                    label = if (strings.isEnglish) "Import Catalog" else "استيراد فهرس",
                                    onClick = { sqlitePicker.launch(arrayOf("*/*")) },
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f),
                                )
                                EditorialSecondaryButton(
                                    label = if (strings.isEnglish) "Audio Folder" else "مجلد الصوت",
                                    onClick = { folderPicker.launch(null) },
                                    height = 42.dp,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                EditorialSecondaryButton(
                                    label = if (strings.isEnglish) "Add Audio File" else "إضافة ملف صوتي",
                                    onClick = { audioFilePicker.launch(arrayOf("audio/*", "application/ogg")) },
                                    height = 40.dp,
                                    modifier = Modifier.weight(1f),
                                )
                                if (offlineState.hasImportedCatalog) {
                                    EditorialSecondaryButton(
                                        label = if (strings.isEnglish) "Clear" else "مسح",
                                        onClick = onClearOfflineCatalog,
                                        height = 40.dp,
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = palette.divider, thickness = 0.65.dp)
                    }

                    if (offlineState.recordings.isEmpty()) {
                        item(key = "local_empty") {
                            Text(
                                text = if (strings.isEnglish) {
                                    "No local files imported yet."
                                } else {
                                    "لا توجد ملفات محلية مستوردة بعد."
                                },
                                fontFamily = uiFont,
                                fontSize = 13.sp,
                                color = palette.inkMuted,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = offlineState.recordings,
                            key = { _, it -> "${it.recordingId}_${it.localAudioPath}" },
                        ) { idx, rec ->
                            val isPlayingThis = playbackState.recordingId == rec.recordingId && playbackState.isPlaying
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = rec.isPlayableLocally) { onPlayLocalRecording(rec, false) }
                                    .padding(horizontal = 24.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) BookIcons.PauseFilled else BookIcons.PlayFilled,
                                    contentDescription = null,
                                    tint = if (rec.isPlayableLocally) palette.inkPrimary else palette.inkMuted,
                                    modifier = Modifier.size(15.dp),
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = rec.title,
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = palette.inkPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (rec.isPlayableLocally) {
                                            rec.durationMs.takeIf { it > 0L }?.let { formatDurationMs(it) } ?: "Ready offline"
                                        } else {
                                            "Attach audio folder"
                                        },
                                        fontFamily = uiFont,
                                        fontSize = 12.sp,
                                        color = palette.inkMuted,
                                    )
                                }
                                if (rec.isPlayableLocally && rec.localStartMs != null) {
                                    Text(
                                        text = formatDurationMs(rec.localStartMs),
                                        fontFamily = uiFont,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        color = palette.inkSecondary,
                                        modifier = Modifier
                                            .clickable { onPlayLocalRecording(rec, true) }
                                            .padding(4.dp),
                                    )
                                }
                            }
                            if (idx < offlineState.recordings.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                    color = palette.divider.copy(alpha = 0.7f),
                                    thickness = 0.5.dp,
                                )
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(palette.background, Color.Transparent),
                        )
                    ),
            )
            }
        }

        // Soft bottom atmospheric fade + Floating Elevated Audio Capsule matching Reader & Dock
        if (playbackState.isActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(44.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, palette.background.copy(alpha = 0.94f)),
                        )
                    ),
            )
            val positionMs by playbackPositionMs.collectAsStateWithLifecycle()
            val safeDur = playbackState.durationMs.coerceAtLeast(1L)
            var previewFrac by remember(playbackState.recordingId) { mutableStateOf<Float?>(null) }
            val displayPos = previewFrac?.let { (it * safeDur).toLong() } ?: positionMs
            val frac = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
            val capsuleShape = RoundedCornerShape(26.dp)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = adaptive.maxFloatingCapsuleWidth)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .shadow(
                        elevation = if (palette.isDark) 10.dp else 16.dp,
                        shape = capsuleShape,
                        ambientColor = Color.Black.copy(alpha = 0.14f),
                        spotColor = Color.Black.copy(alpha = 0.18f),
                    )
                    .clip(capsuleShape)
                    .background(palette.surfaceElevated)
                    .border(0.75.dp, palette.cardBorder.copy(alpha = 0.7f), capsuleShape)
                    .padding(top = 6.dp, bottom = 10.dp),
            ) {
                MinimalAudioScrubber(
                    fraction = frac,
                    onSeekFraction = { f ->
                        previewFrac = null
                        onSeekTo((f * safeDur).toLong())
                    },
                    onPreviewFraction = { previewFrac = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (!playbackState.errorMessage.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = playbackState.errorMessage,
                                fontFamily = uiFont,
                                fontSize = 11.5.sp,
                                color = palette.danger,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (strings.isEnglish) "Retry" else "إعادة",
                                fontFamily = uiFont,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = palette.inkPrimary,
                                modifier = Modifier.clickable(onClick = onRefreshSignedUrl),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = playbackState.title,
                            fontFamily = uiFont,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = palette.inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${formatDurationMs(displayPos)} / ${formatDurationMs(playbackState.durationMs)}",
                            fontFamily = uiFont,
                            fontSize = 11.5.sp,
                            color = palette.inkSecondary,
                        )
                        QafCircleButton(
                            icon = BookIcons.Close,
                            contentDescription = "Close",
                            size = 32.dp,
                            iconSize = 15.dp,
                            onClick = onDismissPlayer,
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${String.format(Locale.US, "%.2g", playbackState.playbackSpeed)}×",
                            fontFamily = uiFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.5.sp,
                            color = palette.inkPrimary,
                            modifier = Modifier
                                .clickable(onClick = onCycleSpeed)
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "-15s",
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = palette.inkSecondary,
                                modifier = Modifier
                                    .clickable { onSeekBy(-15_000L) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(palette.ctaContainer)
                                    .qafBounceClick(pressedScale = 0.91f, onClick = onTogglePlayPause),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (playbackState.isLoading) {
                                    CircularProgressIndicator(
                                        color = palette.ctaContent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(16.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playbackState.isPlaying) BookIcons.PauseFilled else BookIcons.PlayFilled,
                                        contentDescription = null,
                                        tint = palette.ctaContent,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            }
                            Text(
                                text = "+15s",
                                fontFamily = uiFont,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.5.sp,
                                color = palette.inkSecondary,
                                modifier = Modifier
                                    .clickable { onSeekBy(15_000L) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                            )
                        }
                        Spacer(Modifier.width(42.dp))
                    }
                }
            }
        }
    }
}

/**
 * Flush-Docked Minimal Mini-Player Bar sitting seamlessly above the Bottom Navigation Bar.
 */
@Composable
fun StudioMiniPlayerBar(
    state: StudioPlaybackState,
    positionMsFlow: StateFlow<Long>,
    onOpenNowPlaying: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalEditorialPalette.current
    val adaptive = LocalAdaptiveLayout.current
    val uiFont = LocalUiFontFamily.current
    val rawPos by positionMsFlow.collectAsStateWithLifecycle()
    val rangeStart = state.effectiveStartMs
    val rangeDur = state.effectiveDurationMs
    val relPos = (rawPos - rangeStart).coerceIn(0L, rangeDur)
    val frac = (relPos.toFloat() / rangeDur.toFloat()).coerceIn(0f, 1f)

    val miniShape = RoundedCornerShape(24.dp)
    Column(
        modifier = modifier
            .widthIn(max = adaptive.maxFloatingCapsuleWidth)
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .shadow(
                elevation = if (palette.isDark) 8.dp else 14.dp,
                shape = miniShape,
                ambientColor = Color.Black.copy(alpha = 0.14f),
                spotColor = Color.Black.copy(alpha = 0.18f),
            )
            .clip(miniShape)
            .background(palette.surfaceElevated)
            .border(0.75.dp, palette.cardBorder.copy(alpha = 0.7f), miniShape)
            .clickable(onClick = onOpenNowPlaying),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(palette.ctaContainer)
                    .qafBounceClick(pressedScale = 0.90f, onClick = onTogglePlayPause),
                contentAlignment = Alignment.Center,
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        color = palette.ctaContent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp),
                    )
                } else {
                    Icon(
                        imageVector = if (state.isPlaying) BookIcons.PauseFilled else BookIcons.PlayFilled,
                        contentDescription = null,
                        tint = palette.ctaContent,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = state.title,
                    fontFamily = uiFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = palette.inkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${formatDurationMs(relPos)} / ${formatDurationMs(rangeDur)}",
                    fontFamily = uiFont,
                    fontSize = 11.sp,
                    color = palette.inkSecondary,
                    maxLines = 1,
                )
            }

            QafCircleButton(
                icon = BookIcons.Close,
                contentDescription = "Stop",
                size = 36.dp,
                iconSize = 15.dp,
                onClick = onDismiss,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 6.dp)
                .height(2.dp)
                .clip(CircleShape)
                .background(palette.divider),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(frac)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(palette.audioAccent),
            )
        }
    }
}
