package com.alnoor.bookapp.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.alnoor.bookapp.data.CloudLibraryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.io.File
import kotlin.math.abs

enum class StudioAudioSourceKind {
    NONE,
    CLOUD_SIGNED,
    LOCAL_OFFLINE,
}

data class TrackCompletionEvent(
    val recordingId: String,
    val editionId: Long?,
    val chapterId: Long?,
    val reachedSliceEnd: Boolean,
)

/**
 * Discrete playback metadata & lifecycle state.
 * High-frequency playback timestamps live in [StudioAudioPlayer.positionMs] so root screens
 * never recompose at 4–8Hz while audio plays.
 */
@Immutable
data class StudioPlaybackState(
    val sourceKind: StudioAudioSourceKind = StudioAudioSourceKind.NONE,
    val recordingId: String? = null,
    val title: String = "",
    val subtitle: String = "",
    val coverageLabel: String = "",
    val language: String = "tr",
    val editionId: Long? = null,
    val chapterId: Long? = null,
    val isLoading: Boolean = false,
    val isPlaying: Boolean = false,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val sliceStartMs: Long? = null,
    val sliceEndMs: Long? = null,
    val passageStartMs: Long? = null,
    val passageEndMs: Long? = null,
    val passageOnlyMode: Boolean = false,
    val sourceStartMs: Long? = null,
    val sourceEndMs: Long? = null,
    val artworkUrl: String? = null,
    val signedUrlExpiresAtEpochMs: Long = 0L,
    val signedUrlRefreshCount: Int = 0,
    val errorMessage: String? = null,
) {
    val isActive: Boolean
        get() = sourceKind != StudioAudioSourceKind.NONE && (isLoading || isPlaying || durationMs > 0L || recordingId != null)

    val hasTimedPassage: Boolean
        get() = passageStartMs != null && passageEndMs != null && passageEndMs > passageStartMs

    val hasChapterSlice: Boolean
        get() = sliceStartMs != null && sliceEndMs != null && sliceEndMs > sliceStartMs

    val effectiveStartMs: Long
        get() = if (hasChapterSlice) sliceStartMs!! else 0L

    val effectiveEndMs: Long
        get() = if (hasChapterSlice) sliceEndMs!! else durationMs.coerceAtLeast(1L)

    val effectiveDurationMs: Long
        get() = (effectiveEndMs - effectiveStartMs).coerceAtLeast(1L)
}

/**
 * Pure policy helper for deciding whether a signed audio URL should be refreshed
 * proactively (before expiry) or reactively (after an HTTP 400/401/403 status).
 */
object SignedUrlRefreshPolicy {
    const val PROACTIVE_REFRESH_LEAD_MS = 60_000L

    fun shouldProactivelyRefresh(
        expiresAtEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        leadMs: Long = PROACTIVE_REFRESH_LEAD_MS,
    ): Boolean = expiresAtEpochMs > 0L && (nowEpochMs + leadMs >= expiresAtEpochMs)

    fun isRecoverableAuthHttpStatus(httpStatusCode: Int): Boolean =
        httpStatusCode == 400 || httpStatusCode == 401 || httpStatusCode == 403
}

/**
 * Process-wide 128 MB LRU disk cache for Media3 audio chunks.
 * Uses stable `recordingId` cache keys so chunks stay warm even after short-lived signed URLs rotate.
 */
@OptIn(UnstableApi::class)
private object StudioAudioDiskCache {
    private const val MAX_CACHE_BYTES = 128L * 1024L * 1024L

    @Volatile
    private var instance: SimpleCache? = null

    fun get(context: Context): SimpleCache? {
        instance?.let { return it }
        return synchronized(this) {
            instance ?: runCatching {
                val dir = File(context.applicationContext.cacheDir, "studio_audio_cache")
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
                val dbProvider = StandaloneDatabaseProvider(context.applicationContext)
                SimpleCache(dir, evictor, dbProvider)
            }.getOrNull()?.also { instance = it }
        }
    }
}

/**
 * Production Media3 ExoPlayer engine engineered for zero-lag synchronized reading:
 * - Decoupled high-frequency [positionMs] StateFlow (120ms) vs discrete lifecycle [state] StateFlow (0Hz during playback).
 * - 128 MB LRU on-device [SimpleCache] keyed by stable `recordingId` for instant 0ms backward/repeat seeks.
 * - [SeekParameters.EXACT] + seek-grace locking so network range buffering NEVER jumps the scrubber or highlight backward.
 * - Instant zero-reload chapter switching when two chapters share the same multi-chapter publisher episode.
 * - Clean chapter slice boundaries (`sliceStartMs..sliceEndMs`) and track completion events for Part 1 -> Part 2 auto-advance.
 */
@OptIn(UnstableApi::class)
class StudioAudioPlayer(
    context: Context,
    private val httpClient: OkHttpClient,
    private val cloudRepository: CloudLibraryRepository,
) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(StudioPlaybackState())
    val state: StateFlow<StudioPlaybackState> = _state.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _completionEvents = MutableSharedFlow<TrackCompletionEvent>(extraBufferCapacity = 4)
    val completionEvents: SharedFlow<TrackCompletionEvent> = _completionEvents.asSharedFlow()

    private var exoPlayer: ExoPlayer? = null
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var progressJob: Job? = null
    private var loadJob: Job? = null
    private var pendingSeekMs: Long? = null
    private var activeSeekTargetMs: Long? = null
    private var activeSeekGraceUntilElapsedMs: Long = 0L
    private var isRefreshingUrl = false
    private var sliceEndEmittedForCurrentRun = false

    internal fun getOrCreateExoPlayer(): ExoPlayer = ensurePlayer()

    private fun ensureBackgroundSessionConnected() {
        if (controllerFuture != null) return
        runCatching {
            val token = SessionToken(appContext, ComponentName(appContext, StudioPlaybackService::class.java))
            controllerFuture = MediaController.Builder(appContext, token).buildAsync()
        }
    }

    private fun disconnectBackgroundSession() {
        controllerFuture?.let { future ->
            runCatching { MediaController.releaseFuture(future) }
        }
        controllerFuture = null
        runCatching {
            appContext.stopService(Intent(appContext, StudioPlaybackService::class.java))
        }
    }

    private fun buildMediaMetadata(
        title: String,
        subtitle: String,
        artworkUrl: String?,
    ): MediaMetadata = MediaMetadata.Builder()
        .setTitle(title.ifBlank { "Audiobook" })
        .setDisplayTitle(title.ifBlank { "Audiobook" })
        .setArtist(subtitle.ifBlank { "M. Fethullah Gülen" })
        .apply {
            artworkUrl?.takeIf { it.isNotBlank() }?.let { setArtworkUri(Uri.parse(it)) }
        }
        .build()

    private fun ensurePlayer(): ExoPlayer {
        exoPlayer?.let { return it }
        val okHttpFactory = OkHttpDataSource.Factory(httpClient)
        val upstreamFactory = StudioAudioDiskCache.get(appContext)?.let { cache ->
            CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(okHttpFactory)
                .setCacheKeyFactory { dataSpec ->
                    dataSpec.key ?: run {
                        val uri = dataSpec.uri
                        if (uri.scheme == "http" || uri.scheme == "https") {
                            "${uri.host.orEmpty()}${uri.path.orEmpty()}"
                        } else {
                            uri.toString()
                        }
                    }
                }
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } ?: okHttpFactory

        val dataSourceFactory = DefaultDataSource.Factory(appContext, upstreamFactory)
        val mediaSourceFactory = DefaultMediaSourceFactory(dataSourceFactory)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        val player = ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(mediaSourceFactory)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .setSeekBackIncrementMs(15_000L)
            .setSeekForwardIncrementMs(15_000L)
            .build()
        player.setSeekParameters(SeekParameters.EXACT)

        player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> {
                        val target = pendingSeekMs
                        if (target != null && target > 0L) {
                            pendingSeekMs = null
                            activeSeekTargetMs = target
                            activeSeekGraceUntilElapsedMs = SystemClock.elapsedRealtime() + SEEK_GRACE_MS
                            _positionMs.value = target
                            player.seekTo(target)
                        } else {
                            syncPositionRespectingSeekLock(player.currentPosition.coerceAtLeast(0L))
                        }
                        val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                        _state.update {
                            it.copy(
                                isLoading = false,
                                durationMs = dur,
                                errorMessage = null,
                            )
                        }
                    }

                    Player.STATE_BUFFERING -> {
                        _state.update { it.copy(isLoading = true) }
                    }

                    Player.STATE_ENDED -> {
                        activeSeekTargetMs = null
                        val cur = _state.value
                        val endPos = cur.durationMs.coerceAtLeast(player.currentPosition.coerceAtLeast(0L))
                        _positionMs.value = endPos
                        _state.update {
                            it.copy(
                                isLoading = false,
                                isPlaying = false,
                            )
                        }
                        cur.recordingId?.let { recId ->
                            _completionEvents.tryEmit(
                                TrackCompletionEvent(
                                    recordingId = recId,
                                    editionId = cur.editionId,
                                    chapterId = cur.chapterId,
                                    reachedSliceEnd = false,
                                )
                            )
                        }
                    }

                    Player.STATE_IDLE -> {
                        _state.update { it.copy(isLoading = false, isPlaying = false) }
                    }
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    val pos = newPosition.positionMs.coerceAtLeast(0L)
                    val locked = activeSeekTargetMs
                    if (locked == null || abs(pos - locked) <= 1_500L) {
                        activeSeekTargetMs = null
                        _positionMs.value = pos
                    }
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.update { it.copy(isPlaying = isPlaying) }
                if (isPlaying) startProgressLoop() else stopProgressLoop()
            }

            override fun onPlayerError(error: PlaybackException) {
                val httpCause = findHttpInvalidResponseCode(error)
                val current = _state.value
                if (current.sourceKind == StudioAudioSourceKind.CLOUD_SIGNED &&
                    current.recordingId != null &&
                    !isRefreshingUrl &&
                    (httpCause == null || SignedUrlRefreshPolicy.isRecoverableAuthHttpStatus(httpCause.responseCode))
                ) {
                    val resumeTarget = activeSeekTargetMs ?: player.currentPosition.coerceAtLeast(_positionMs.value)
                    refreshSignedUrlAndResume(resumePosMs = resumeTarget)
                    return
                }
                activeSeekTargetMs = null
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = false,
                        errorMessage = error.localizedMessage ?: "Audio playback error (${error.errorCodeName})",
                    )
                }
            }
        })

        exoPlayer = player
        return player
    }

    private fun syncPositionRespectingSeekLock(rawPosMs: Long) {
        val locked = activeSeekTargetMs
        if (locked != null) {
            val now = SystemClock.elapsedRealtime()
            if (abs(rawPosMs - locked) <= 1_200L || now >= activeSeekGraceUntilElapsedMs) {
                activeSeekTargetMs = null
                _positionMs.value = rawPosMs
            } else {
                _positionMs.value = locked
            }
        } else {
            _positionMs.value = rawPosMs
        }
    }

    private fun findHttpInvalidResponseCode(t: Throwable?): HttpDataSource.InvalidResponseCodeException? {
        var cur: Throwable? = t
        var depth = 0
        while (cur != null && depth < 8) {
            if (cur is HttpDataSource.InvalidResponseCodeException) return cur
            cur = cur.cause
            depth++
        }
        return null
    }

    fun playCloudRecording(
        recordingId: String,
        title: String,
        subtitle: String = "",
        coverageLabel: String = "",
        language: String = "tr",
        editionId: Long? = null,
        chapterId: Long? = null,
        seekToMs: Long = 0L,
        sliceStartMs: Long? = null,
        sliceEndMs: Long? = null,
        passageStartMs: Long? = null,
        passageEndMs: Long? = null,
        passageOnlyMode: Boolean = false,
        sourceStartMs: Long? = null,
        sourceEndMs: Long? = null,
        knownDurationMs: Long = 0L,
        artworkUrl: String? = null,
    ) {
        val current = _state.value
        val existingPlayer = exoPlayer
        val safeSeek = seekToMs.coerceAtLeast(0L)
        sliceEndEmittedForCurrentRun = false
        ensureBackgroundSessionConnected()

        // Fast-path: same recording is already prepared & valid -> instant 0ms seek without network reload!
        if (existingPlayer != null &&
            current.sourceKind == StudioAudioSourceKind.CLOUD_SIGNED &&
            current.recordingId == recordingId &&
            current.errorMessage == null &&
            existingPlayer.playbackState != Player.STATE_IDLE &&
            !SignedUrlRefreshPolicy.shouldProactivelyRefresh(current.signedUrlExpiresAtEpochMs)
        ) {
            loadJob?.cancel()
            val resolvedDur = existingPlayer.duration.takeIf { it > 0L }
                ?: current.durationMs.takeIf { it > 0L }
                ?: knownDurationMs.coerceAtLeast(0L)
            _state.update {
                it.copy(
                    title = title,
                    subtitle = subtitle,
                    coverageLabel = coverageLabel,
                    language = language,
                    editionId = editionId,
                    chapterId = chapterId,
                    durationMs = resolvedDur,
                    sliceStartMs = sliceStartMs,
                    sliceEndMs = sliceEndMs,
                    passageStartMs = passageStartMs,
                    passageEndMs = passageEndMs,
                    passageOnlyMode = passageOnlyMode,
                    sourceStartMs = sourceStartMs,
                    sourceEndMs = sourceEndMs,
                    artworkUrl = artworkUrl ?: it.artworkUrl,
                    errorMessage = null,
                )
            }
            existingPlayer.playlistMetadata = buildMediaMetadata(title, subtitle, artworkUrl ?: current.artworkUrl)
            seekTo(safeSeek)
            existingPlayer.playWhenReady = true
            existingPlayer.play()
            return
        }

        loadJob?.cancel()
        val speed = current.playbackSpeed
        activeSeekTargetMs = safeSeek.takeIf { it > 0L }
        activeSeekGraceUntilElapsedMs = if (safeSeek > 0L) SystemClock.elapsedRealtime() + SEEK_GRACE_MS else 0L
        _positionMs.value = safeSeek
        _state.value = StudioPlaybackState(
            sourceKind = StudioAudioSourceKind.CLOUD_SIGNED,
            recordingId = recordingId,
            title = title,
            subtitle = subtitle,
            coverageLabel = coverageLabel,
            language = language,
            editionId = editionId,
            chapterId = chapterId,
            isLoading = true,
            isPlaying = false,
            durationMs = knownDurationMs.coerceAtLeast(0L),
            playbackSpeed = speed,
            sliceStartMs = sliceStartMs,
            sliceEndMs = sliceEndMs,
            passageStartMs = passageStartMs,
            passageEndMs = passageEndMs,
            passageOnlyMode = passageOnlyMode,
            sourceStartMs = sourceStartMs,
            sourceEndMs = sourceEndMs,
            artworkUrl = artworkUrl,
            signedUrlRefreshCount = 0,
            errorMessage = null,
        )

        loadJob = scope.launch {
            runCatching {
                cloudRepository.signAudio(recordingId = recordingId, forceRefresh = false)
            }.onSuccess { grant ->
                val player = ensurePlayer()
                pendingSeekMs = safeSeek.takeIf { it > 0L }
                if (safeSeek > 0L) {
                    activeSeekTargetMs = safeSeek
                    activeSeekGraceUntilElapsedMs = SystemClock.elapsedRealtime() + SEEK_GRACE_MS
                }
                _state.update {
                    it.copy(
                        durationMs = grant.durationMs ?: it.durationMs,
                        signedUrlExpiresAtEpochMs = grant.expiresAtEpochMs,
                        errorMessage = null,
                    )
                }
                val item = MediaItem.Builder()
                    .setUri(Uri.parse(grant.signedUrl))
                    .setCustomCacheKey(recordingId)
                    .setMimeType(grant.mimeType)
                    .setMediaMetadata(buildMediaMetadata(title, subtitle, artworkUrl))
                    .build()
                player.setMediaItem(item)
                player.playbackParameters = PlaybackParameters(speed)
                player.prepare()
                player.playWhenReady = true
            }.onFailure { err ->
                activeSeekTargetMs = null
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = false,
                        errorMessage = err.message ?: "Could not load signed audio URL",
                    )
                }
            }
        }
    }

    fun playLocalRecording(
        uriString: String,
        recordingId: String,
        title: String,
        subtitle: String = "",
        coverageLabel: String = "",
        language: String = "ar",
        seekToMs: Long = 0L,
        passageStartMs: Long? = null,
        passageEndMs: Long? = null,
        passageOnlyMode: Boolean = false,
        knownDurationMs: Long = 0L,
    ) {
        loadJob?.cancel()
        val speed = _state.value.playbackSpeed
        val safeSeek = seekToMs.coerceAtLeast(0L)
        sliceEndEmittedForCurrentRun = false
        activeSeekTargetMs = safeSeek.takeIf { it > 0L }
        activeSeekGraceUntilElapsedMs = if (safeSeek > 0L) SystemClock.elapsedRealtime() + SEEK_GRACE_MS else 0L
        _positionMs.value = safeSeek
        _state.value = StudioPlaybackState(
            sourceKind = StudioAudioSourceKind.LOCAL_OFFLINE,
            recordingId = recordingId,
            title = title,
            subtitle = subtitle,
            coverageLabel = coverageLabel,
            language = language,
            isLoading = true,
            isPlaying = false,
            durationMs = knownDurationMs.coerceAtLeast(0L),
            playbackSpeed = speed,
            passageStartMs = passageStartMs,
            passageEndMs = passageEndMs,
            passageOnlyMode = passageOnlyMode,
            errorMessage = null,
        )

        mainHandler.post {
            ensureBackgroundSessionConnected()
            val player = ensurePlayer()
            pendingSeekMs = safeSeek.takeIf { it > 0L }
            val item = MediaItem.Builder()
                .setUri(Uri.parse(uriString))
                .setMediaMetadata(buildMediaMetadata(title, subtitle, null))
                .build()
            player.setMediaItem(item)
            player.playbackParameters = PlaybackParameters(speed)
            player.prepare()
            player.playWhenReady = true
        }
    }

    /**
     * Re-signs the active private Supabase audio object and resumes cleanly at [resumePosMs].
     */
    fun refreshSignedUrlAndResume(resumePosMs: Long? = null) {
        val current = _state.value
        val recId = current.recordingId ?: return
        if (current.sourceKind != StudioAudioSourceKind.CLOUD_SIGNED || isRefreshingUrl) return

        isRefreshingUrl = true
        val targetPos = (resumePosMs ?: activeSeekTargetMs ?: exoPlayer?.currentPosition ?: _positionMs.value).coerceAtLeast(0L)
        val shouldKeepPlaying = current.isPlaying || (exoPlayer?.playWhenReady == true)

        scope.launch {
            try {
                val grant = cloudRepository.signAudio(recordingId = recId, forceRefresh = true)
                val player = ensurePlayer()
                pendingSeekMs = targetPos.takeIf { it > 0L }
                activeSeekTargetMs = targetPos.takeIf { it > 0L }
                activeSeekGraceUntilElapsedMs = SystemClock.elapsedRealtime() + SEEK_GRACE_MS
                _state.update {
                    it.copy(
                        signedUrlExpiresAtEpochMs = grant.expiresAtEpochMs,
                        signedUrlRefreshCount = it.signedUrlRefreshCount + 1,
                        errorMessage = null,
                    )
                }
                val item = MediaItem.Builder()
                    .setUri(Uri.parse(grant.signedUrl))
                    .setCustomCacheKey(recId)
                    .setMimeType(grant.mimeType)
                    .setMediaMetadata(buildMediaMetadata(current.title, current.subtitle, current.artworkUrl))
                    .build()
                player.setMediaItem(item)
                player.playbackParameters = PlaybackParameters(current.playbackSpeed)
                player.prepare()
                player.playWhenReady = shouldKeepPlaying
            } catch (t: Throwable) {
                activeSeekTargetMs = null
                _state.update {
                    it.copy(
                        isLoading = false,
                        isPlaying = false,
                        errorMessage = t.message ?: "Failed to refresh signed audio URL",
                    )
                }
            } finally {
                isRefreshingUrl = false
            }
        }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        val cur = _state.value
        if (player.isPlaying) {
            player.pause()
        } else {
            val pos = _positionMs.value
            if (cur.sourceKind == StudioAudioSourceKind.CLOUD_SIGNED &&
                SignedUrlRefreshPolicy.shouldProactivelyRefresh(cur.signedUrlExpiresAtEpochMs)
            ) {
                refreshSignedUrlAndResume(resumePosMs = pos)
                return
            }
            sliceEndEmittedForCurrentRun = false
            if (cur.passageOnlyMode && cur.passageStartMs != null && cur.passageEndMs != null &&
                pos >= cur.passageEndMs - 300L
            ) {
                seekTo(cur.passageStartMs)
            } else if (cur.hasChapterSlice && pos >= cur.sliceEndMs!! - 300L) {
                seekTo(cur.sliceStartMs!!)
            } else if (player.playbackState == Player.STATE_ENDED) {
                seekTo(cur.effectiveStartMs)
            }
            player.play()
        }
    }

    /**
     * Exact seek with seek-grace locking so buffering latency never snaps UI position backward.
     */
    fun seekTo(positionMs: Long) {
        val cur = _state.value
        val knownDur = exoPlayer?.duration?.takeIf { it > 0L } ?: cur.durationMs
        val clamped = if (knownDur > 0L) positionMs.coerceIn(0L, knownDur) else positionMs.coerceAtLeast(0L)
        sliceEndEmittedForCurrentRun = false
        activeSeekTargetMs = clamped
        activeSeekGraceUntilElapsedMs = SystemClock.elapsedRealtime() + SEEK_GRACE_MS
        _positionMs.value = clamped

        val player = exoPlayer ?: run {
            pendingSeekMs = clamped
            return
        }
        if (player.playbackState == Player.STATE_IDLE) {
            pendingSeekMs = clamped
        } else {
            pendingSeekMs = null
            player.seekTo(clamped)
        }
    }

    /**
     * Relative seek (`-15s` / `+15s`) that accumulates cleanly across rapid consecutive taps
     * and stays neatly bounded within the active chapter slice (when applicable).
     */
    fun seekBy(deltaMs: Long) {
        val cur = _state.value
        val base = activeSeekTargetMs ?: _positionMs.value
        val minBound = cur.effectiveStartMs
        val maxBound = if (cur.hasChapterSlice) {
            cur.sliceEndMs!!
        } else {
            (exoPlayer?.duration?.takeIf { it > 0L } ?: cur.durationMs).coerceAtLeast(minBound)
        }
        seekTo((base + deltaMs).coerceIn(minBound, maxBound))
    }

    fun jumpToPassageStart() {
        val start = _state.value.passageStartMs ?: return
        seekTo(start)
        exoPlayer?.play()
    }

    fun setPassageOnlyMode(enabled: Boolean) {
        _state.update { it.copy(passageOnlyMode = enabled) }
    }

    fun cyclePlaybackSpeed() {
        val speeds = listOf(0.85f, 1.0f, 1.15f, 1.25f, 1.5f)
        val current = _state.value.playbackSpeed
        val next = speeds.firstOrNull { it > current + 0.01f } ?: speeds.first()
        setPlaybackSpeed(next)
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.75f, 2.0f)
        exoPlayer?.playbackParameters = PlaybackParameters(clamped)
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    fun stopAndDismiss() {
        loadJob?.cancel()
        stopProgressLoop()
        pendingSeekMs = null
        activeSeekTargetMs = null
        sliceEndEmittedForCurrentRun = false
        exoPlayer?.stop()
        exoPlayer?.clearMediaItems()
        disconnectBackgroundSession()
        _positionMs.value = 0L
        _state.value = StudioPlaybackState()
    }

    fun release() {
        loadJob?.cancel()
        stopProgressLoop()
        pendingSeekMs = null
        activeSeekTargetMs = null
        disconnectBackgroundSession()
        exoPlayer?.release()
        exoPlayer = null
    }

    private fun startProgressLoop() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val player = exoPlayer ?: break
                val rawPos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
                val cur = _state.value

                if (dur != cur.durationMs && dur > 0L) {
                    _state.update { it.copy(durationMs = dur) }
                }

                syncPositionRespectingSeekLock(rawPos)
                val effectivePos = _positionMs.value

                // Stop cleanly at passageEndMs when passage-only clip mode is enabled
                if (activeSeekTargetMs == null &&
                    cur.passageOnlyMode &&
                    cur.passageEndMs != null &&
                    effectivePos >= cur.passageEndMs
                ) {
                    player.pause()
                    _positionMs.value = cur.passageEndMs
                    _state.update { it.copy(isPlaying = false) }
                    break
                }

                // Stop cleanly at chapter slice boundary in multi-chapter publisher episodes
                if (activeSeekTargetMs == null &&
                    !sliceEndEmittedForCurrentRun &&
                    cur.hasChapterSlice &&
                    effectivePos >= cur.sliceEndMs!!
                ) {
                    sliceEndEmittedForCurrentRun = true
                    player.pause()
                    _positionMs.value = cur.sliceEndMs
                    _state.update { it.copy(isPlaying = false) }
                    cur.recordingId?.let { recId ->
                        _completionEvents.tryEmit(
                            TrackCompletionEvent(
                                recordingId = recId,
                                editionId = cur.editionId,
                                chapterId = cur.chapterId,
                                reachedSliceEnd = true,
                            )
                        )
                    }
                    break
                }

                // Proactively refresh signed HTTPS URL before expiry
                if (cur.sourceKind == StudioAudioSourceKind.CLOUD_SIGNED &&
                    !isRefreshingUrl &&
                    SignedUrlRefreshPolicy.shouldProactivelyRefresh(cur.signedUrlExpiresAtEpochMs)
                ) {
                    refreshSignedUrlAndResume(resumePosMs = effectivePos)
                }

                delay(120L)
            }
        }
    }

    private fun stopProgressLoop() {
        progressJob?.cancel()
        progressJob = null
    }

    companion object {
        private const val SEEK_GRACE_MS = 1_500L
    }
}
