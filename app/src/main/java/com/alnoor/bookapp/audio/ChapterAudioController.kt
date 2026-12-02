package com.alnoor.bookapp.audio

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Immutable
import com.alnoor.bookapp.domain.AudioTextChunker
import com.alnoor.bookapp.domain.SpeechChunk
import com.alnoor.bookapp.domain.model.BlockType
import com.alnoor.bookapp.domain.model.Paragraph
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class AudioPlaybackState(
    val isBarVisible: Boolean = false,
    val isPlaying: Boolean = false,
    val isReady: Boolean = false,
    val isUnavailable: Boolean = false,
    val speechRate: Float = 1.0f,
    val currentParagraphIndex: Int = -1,
    val currentParagraphId: Int? = null,
    val spokenCharRange: IntRange? = null,
    val currentSpeakableNumber: Int = 0,
    val totalSpeakableCount: Int = 0,
)

/**
 * Pluggable chapter/book narration interface:
 * Powered offline today by [AndroidTtsAudioController], and directly compatible with a future
 * Media3/ExoPlayer + WhisperX word-aligned MP3 audio engine with zero UI changes.
 */
interface ChapterAudioEngine {
    val state: StateFlow<AudioPlaybackState>
    fun bindChapter(chapterId: Int, paragraphs: List<Paragraph>)
    fun playFromParagraph(paragraphId: Int?)
    fun togglePlayPause(fallbackParagraphId: Int?)
    fun pause()
    fun stopAndDismiss()
    fun skipNextParagraph()
    fun skipPreviousParagraph()
    fun setSpeechRate(rate: Float)
    fun release()
}

/**
 * Synchronized Arabic Text-to-Speech narration controller with:
 * - Highest-quality local offline Arabic voice ranking
 * - Live word-level highlighting (API 26+ UtteranceProgressListener.onRangeStart)
 * - Exact-word resume when changing playback speed (0.8x..1.5x) or pausing/resuming
 *   (NEVER restarts the paragraph or sentence from the beginning!)
 */
class AndroidTtsAudioController(
    context: Context,
    initialRate: Float = 1.0f,
    private val onChapterFinished: () -> Unit = {},
) : ChapterAudioEngine {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private val stateLock = Any()
    private val _state = MutableStateFlow(AudioPlaybackState(speechRate = initialRate.coerceIn(0.75f, 1.5f)))
    override val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    private val generation = AtomicLong(0L)
    private var tts: TextToSpeech? = null
    private var ttsInitialized = false
    private var pendingStartParagraphId: Int? = null

    private var boundContentId: Int = -1
    private var allParagraphs: List<Paragraph> = emptyList()
    private var speakableIndices: List<Int> = emptyList()

    private var activeSpeakablePos: Int = 0
    private var activeChunks: List<SpeechChunk> = emptyList()
    private var activeChunkIndex: Int = 0
    // Exact chunk currently handed to TTS (may be a tail slice after speed change or pause/resume)
    private var activeSpokenChunk: SpeechChunk? = null
    // Exact absolute character offset inside the current paragraph where TTS was last speaking
    private var resumeCharOffsetInParagraph: Int = 0

    private fun ensureTtsInitialized() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val engine = tts ?: return@TextToSpeech
                val configured = configureBestArabicVoice(engine)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    engine.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                }
                // Warm natural pitch prevents metallic shrillness at faster speeds
                engine.setPitch(0.97f)
                engine.setSpeechRate(_state.value.speechRate)
                attachUtteranceListener(engine)
                val pending = synchronized(stateLock) {
                    ttsInitialized = true
                    _state.update {
                        it.copy(
                            isReady = configured,
                            isUnavailable = !configured,
                        )
                    }
                    val p = pendingStartParagraphId
                    pendingStartParagraphId = null
                    p
                }
                if (configured && pending != null) {
                    playFromParagraph(pending)
                } else if (configured && _state.value.isBarVisible && _state.value.isPlaying) {
                    synchronized(stateLock) { speakCurrentChunkLocked(resumeFromLastOffset = true) }
                }
            } else {
                _state.update {
                    it.copy(isReady = false, isUnavailable = true, isPlaying = false)
                }
            }
        }
    }

    /**
     * Picks the highest-quality local offline Arabic voice available on the device,
     * falling back cleanly to standard Arabic locales if voice enumeration is restricted.
     */
    private fun configureBestArabicVoice(engine: TextToSpeech): Boolean {
        val voices = runCatching { engine.voices?.toList().orEmpty() }.getOrDefault(emptyList())
        val arabicVoices = voices.filter { v ->
            v.locale?.language.equals("ar", ignoreCase = true)
        }
        if (arabicVoices.isNotEmpty()) {
            val ranked = arabicVoices.sortedWith(
                compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
                    .thenBy { it.latency }
                    .thenByDescending {
                        val c = it.locale?.country.orEmpty().uppercase(Locale.US)
                        c == "XA" || c == "SA" || c.isEmpty() || c == "EG"
                    }
            )
            for (voice in ranked) {
                val res = runCatching { engine.setVoice(voice) }.getOrDefault(TextToSpeech.ERROR)
                if (res == TextToSpeech.SUCCESS) {
                    return true
                }
            }
        }

        val candidates = listOf(
            Locale("ar"),
            Locale("ar", "SA"),
            Locale("ar", "EG"),
            Locale("ar", "AE"),
        )
        for (loc in candidates) {
            val res = engine.setLanguage(loc)
            if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                return true
            }
        }
        return false
    }

    private fun attachUtteranceListener(engine: TextToSpeech) {
        engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    val (gen, pIdx, _) = parseUtteranceId(utteranceId) ?: return
                    synchronized(stateLock) {
                        if (gen != generation.get()) return
                        val chunk = activeSpokenChunk ?: return
                        val para = allParagraphs.getOrNull(pIdx) ?: return
                        // On API 26+, highlight only the opening word until onRangeStart fires — avoids flashing the whole chunk black!
                        val initialEnd = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            val firstSpace = chunk.text.indexOfFirst { it.isWhitespace() }
                            val wordLen = if (firstSpace > 0) firstSpace else chunk.text.length
                            (chunk.baseCharOffset + wordLen - 1).coerceAtLeast(chunk.baseCharOffset)
                        } else {
                            (chunk.baseCharOffset + chunk.text.length - 1).coerceAtLeast(chunk.baseCharOffset)
                        }
                        resumeCharOffsetInParagraph = chunk.baseCharOffset
                        _state.update {
                            it.copy(
                                isPlaying = true,
                                currentParagraphIndex = pIdx,
                                currentParagraphId = para.id,
                                spokenCharRange = chunk.baseCharOffset..initialEnd,
                                currentSpeakableNumber = activeSpeakablePos + 1,
                                totalSpeakableCount = speakableIndices.size,
                            )
                        }
                    }
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    val (gen, pIdx, _) = parseUtteranceId(utteranceId) ?: return
                    synchronized(stateLock) {
                        if (gen != generation.get()) return
                        val chunk = activeSpokenChunk ?: return
                        val para = allParagraphs.getOrNull(pIdx) ?: return
                        val maxIdx = (para.text.length - 1).coerceAtLeast(0)
                        val absStart = (chunk.baseCharOffset + start).coerceIn(0, maxIdx)
                        val absEnd = (chunk.baseCharOffset + end - 1).coerceIn(absStart, maxIdx)
                        // Track exact word offset so speed change or pause/resume continues right here!
                        resumeCharOffsetInParagraph = absStart
                        _state.update {
                            it.copy(
                                currentParagraphIndex = pIdx,
                                currentParagraphId = para.id,
                                spokenCharRange = absStart..absEnd,
                            )
                        }
                    }
                }

                override fun onDone(utteranceId: String?) {
                    val (gen, _, _) = parseUtteranceId(utteranceId) ?: return
                    val finishedAll = synchronized(stateLock) {
                        if (gen != generation.get()) return
                        advanceToNextChunkOrParagraphLocked()
                    }
                    if (finishedAll) {
                        mainHandler.post { onChapterFinished() }
                    }
                }

                @Deprecated("Deprecated in Android API")
                override fun onError(utteranceId: String?) {
                    val (gen, _, _) = parseUtteranceId(utteranceId) ?: return
                    synchronized(stateLock) {
                        if (gen != generation.get()) return
                        _state.update { it.copy(isPlaying = false) }
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    val (gen, _, _) = parseUtteranceId(utteranceId) ?: return
                    synchronized(stateLock) {
                        if (gen != generation.get()) return
                        _state.update { it.copy(isPlaying = false) }
                    }
                }
            }
        )
    }

    override fun bindChapter(chapterId: Int, paragraphs: List<Paragraph>) {
        synchronized(stateLock) {
            if (boundContentId == chapterId && allParagraphs.size == paragraphs.size) return
            stopEngineInternal()
            boundContentId = chapterId
            allParagraphs = paragraphs
            speakableIndices = paragraphs.indices.filter { idx ->
                val p = paragraphs[idx]
                p.blockType != BlockType.DIVIDER && p.text.isNotBlank()
            }
            activeSpeakablePos = 0
            activeChunks = emptyList()
            activeChunkIndex = 0
            activeSpokenChunk = null
            resumeCharOffsetInParagraph = 0
            _state.update {
                it.copy(
                    isPlaying = false,
                    currentParagraphIndex = -1,
                    currentParagraphId = null,
                    spokenCharRange = null,
                    currentSpeakableNumber = 0,
                    totalSpeakableCount = speakableIndices.size,
                )
            }
        }
    }

    override fun playFromParagraph(paragraphId: Int?) {
        synchronized(stateLock) {
            if (speakableIndices.isEmpty()) return
            val targetSpeakablePos = if (paragraphId != null) {
                val rawIdx = allParagraphs.indexOfFirst { it.id == paragraphId }
                val exact = speakableIndices.indexOf(rawIdx)
                when {
                    exact >= 0 -> exact
                    rawIdx >= 0 -> speakableIndices.indexOfFirst { it >= rawIdx }.coerceAtLeast(0)
                    else -> 0
                }
            } else {
                activeSpeakablePos.coerceIn(0, speakableIndices.lastIndex)
            }

            activeSpeakablePos = targetSpeakablePos
            loadChunksForCurrentPositionLocked()
            activeChunkIndex = 0
            resumeCharOffsetInParagraph = 0

            _state.update {
                it.copy(
                    isBarVisible = true,
                    currentSpeakableNumber = activeSpeakablePos + 1,
                    totalSpeakableCount = speakableIndices.size,
                )
            }

            if (!ttsInitialized) {
                pendingStartParagraphId = allParagraphs.getOrNull(speakableIndices[activeSpeakablePos])?.id
                ensureTtsInitialized()
                return
            }
            if (_state.value.isUnavailable) return
            speakCurrentChunkLocked(resumeFromLastOffset = false)
        }
    }

    override fun togglePlayPause(fallbackParagraphId: Int?) {
        synchronized(stateLock) {
            val current = _state.value
            if (current.isPlaying) {
                pauseLocked()
                return
            }
            if (!ttsInitialized) {
                val startId = current.currentParagraphId ?: fallbackParagraphId
                playFromParagraph(startId)
                return
            }
            if (current.isUnavailable) return
            if (activeChunks.isEmpty() || current.currentParagraphId == null) {
                playFromParagraph(fallbackParagraphId)
            } else {
                _state.update { it.copy(isBarVisible = true) }
                // Resume right from the exact word where user paused!
                speakCurrentChunkLocked(resumeFromLastOffset = true)
            }
        }
    }

    override fun pause() {
        synchronized(stateLock) {
            pauseLocked()
        }
    }

    private fun pauseLocked() {
        stopEngineInternal()
        _state.update { it.copy(isPlaying = false) }
    }

    override fun stopAndDismiss() {
        synchronized(stateLock) {
            stopEngineInternal()
            pendingStartParagraphId = null
            activeChunks = emptyList()
            activeChunkIndex = 0
            activeSpokenChunk = null
            resumeCharOffsetInParagraph = 0
            _state.update {
                it.copy(
                    isBarVisible = false,
                    isPlaying = false,
                    currentParagraphIndex = -1,
                    currentParagraphId = null,
                    spokenCharRange = null,
                )
            }
        }
    }

    override fun skipNextParagraph() {
        synchronized(stateLock) {
            if (speakableIndices.isEmpty()) return
            val next = (activeSpeakablePos + 1).coerceAtMost(speakableIndices.lastIndex)
            if (next == activeSpeakablePos && !_state.value.isPlaying) return
            activeSpeakablePos = next
            loadChunksForCurrentPositionLocked()
            activeChunkIndex = 0
            resumeCharOffsetInParagraph = 0
            if (_state.value.isPlaying || ttsInitialized) {
                speakCurrentChunkLocked(resumeFromLastOffset = false)
            }
        }
    }

    override fun skipPreviousParagraph() {
        synchronized(stateLock) {
            if (speakableIndices.isEmpty()) return
            val prev = if (activeChunkIndex > 0 || resumeCharOffsetInParagraph > 40) {
                activeSpeakablePos
            } else {
                (activeSpeakablePos - 1).coerceAtLeast(0)
            }
            activeSpeakablePos = prev
            loadChunksForCurrentPositionLocked()
            activeChunkIndex = 0
            resumeCharOffsetInParagraph = 0
            if (_state.value.isPlaying || ttsInitialized) {
                speakCurrentChunkLocked(resumeFromLastOffset = false)
            }
        }
    }

    override fun setSpeechRate(rate: Float) {
        synchronized(stateLock) {
            val clamped = rate.coerceIn(0.75f, 1.5f)
            val prevRate = _state.value.speechRate
            _state.update { it.copy(speechRate = clamped) }
            tts?.setSpeechRate(clamped)
            // Only re-speak if rate genuinely changed while actively playing — resuming from exact word offset!
            if (_state.value.isPlaying && kotlin.math.abs(clamped - prevRate) > 0.01f) {
                speakCurrentChunkLocked(resumeFromLastOffset = true)
            }
        }
    }

    override fun release() {
        synchronized(stateLock) {
            generation.incrementAndGet()
            runCatching {
                tts?.stop()
                tts?.shutdown()
            }
            tts = null
            ttsInitialized = false
            activeSpokenChunk = null
        }
    }

    private fun stopEngineInternal() {
        generation.incrementAndGet()
        runCatching { tts?.stop() }
    }

    private fun loadChunksForCurrentPositionLocked() {
        val rawIdx = speakableIndices.getOrNull(activeSpeakablePos) ?: run {
            activeChunks = emptyList()
            return
        }
        val para = allParagraphs.getOrNull(rawIdx) ?: run {
            activeChunks = emptyList()
            return
        }
        activeChunks = AudioTextChunker.chunkParagraph(para.text)
    }

    private fun speakCurrentChunkLocked(resumeFromLastOffset: Boolean) {
        val engine = tts ?: return
        if (!ttsInitialized || _state.value.isUnavailable) return
        val rawIdx = speakableIndices.getOrNull(activeSpeakablePos) ?: return
        val para = allParagraphs.getOrNull(rawIdx) ?: return
        if (activeChunks.isEmpty()) {
            loadChunksForCurrentPositionLocked()
        }
        val baseChunk = activeChunks.getOrNull(activeChunkIndex) ?: run {
            val finished = advanceToNextChunkOrParagraphLocked()
            if (finished) mainHandler.post { onChapterFinished() }
            return
        }

        // If resuming from speed change or pause, slice from exact last spoken word instead of restarting chunk!
        val effectiveChunk = if (resumeFromLastOffset && resumeCharOffsetInParagraph > baseChunk.baseCharOffset) {
            val localOffset = resumeCharOffsetInParagraph - baseChunk.baseCharOffset
            if (localOffset < baseChunk.text.length - 1) {
                AudioTextChunker.sliceChunkFromOffset(baseChunk, localOffset)
            } else {
                baseChunk
            }
        } else {
            baseChunk
        }
        activeSpokenChunk = effectiveChunk

        val gen = generation.incrementAndGet()
        val uttId = "${gen}_${rawIdx}_${activeChunkIndex}"
        val params = Bundle()
        engine.setPitch(0.97f)
        engine.setSpeechRate(_state.value.speechRate)
        _state.update {
            it.copy(
                isBarVisible = true,
                isPlaying = true,
                currentParagraphIndex = rawIdx,
                currentParagraphId = para.id,
                currentSpeakableNumber = activeSpeakablePos + 1,
                totalSpeakableCount = speakableIndices.size,
            )
        }
        // Clean decorative Quranic brackets for natural Arabic pronunciation without shifting character indices
        val speakText = effectiveChunk.text.replace('﴿', ' ').replace('﴾', ' ').replace('۝', ' ')
        engine.speak(speakText, TextToSpeech.QUEUE_FLUSH, params, uttId)
    }

    private fun advanceToNextChunkOrParagraphLocked(): Boolean {
        if (activeChunkIndex + 1 < activeChunks.size) {
            activeChunkIndex++
            resumeCharOffsetInParagraph = activeChunks[activeChunkIndex].baseCharOffset
            speakCurrentChunkLocked(resumeFromLastOffset = false)
            return false
        }
        if (activeSpeakablePos + 1 < speakableIndices.size) {
            activeSpeakablePos++
            loadChunksForCurrentPositionLocked()
            activeChunkIndex = 0
            resumeCharOffsetInParagraph = 0
            speakCurrentChunkLocked(resumeFromLastOffset = false)
            return false
        } else {
            activeSpokenChunk = null
            resumeCharOffsetInParagraph = 0
            _state.update {
                it.copy(
                    isPlaying = false,
                    spokenCharRange = null,
                )
            }
            return true
        }
    }

    private fun parseUtteranceId(utteranceId: String?): Triple<Long, Int, Int>? {
        val parts = utteranceId?.split("_") ?: return null
        if (parts.size != 3) return null
        val gen = parts[0].toLongOrNull() ?: return null
        val pIdx = parts[1].toIntOrNull() ?: return null
        val cIdx = parts[2].toIntOrNull() ?: return null
        return Triple(gen, pIdx, cIdx)
    }
}
