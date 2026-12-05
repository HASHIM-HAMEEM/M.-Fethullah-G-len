package com.alnoor.bookapp.domain

import com.alnoor.bookapp.domain.model.BookAudioLink
import com.alnoor.bookapp.domain.model.CloudTextBlock
import com.alnoor.bookapp.domain.model.VerifiedAudioWindow
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

enum class ChapterSyncMode {
    WORD_TOKEN_VERIFIED,
    PASSAGE_VERIFIED,
    PROPORTIONAL_ESTIMATE,
}

data class ParagraphAudioSegment(
    val index: Int,
    val textId: Long,
    val position: Int,
    val startMs: Long,
    val endMs: Long,
    val isVerifiedAnchor: Boolean = false,
)

data class ChapterAudioTimeline(
    val segments: List<ParagraphAudioSegment>,
    val totalDurationMs: Long,
    val chapterStartMs: Long = 0L,
    val chapterEndMs: Long = totalDurationMs,
    val isSlicedEpisode: Boolean = false,
    val coveredStartIndex: Int = segments.firstOrNull()?.index ?: 0,
    val coveredEndIndex: Int = segments.lastOrNull()?.index ?: 0,
    val verifiedAnchorIndex: Int? = null,
    val verifiedWindowStartMs: Long? = null,
    val verifiedWindowEndMs: Long? = null,
    val verifiedAnchorCount: Int = 0,
    val syncMode: ChapterSyncMode = ChapterSyncMode.PROPORTIONAL_ESTIMATE,
) {
    val isVerificationBacked: Boolean
        get() = syncMode != ChapterSyncMode.PROPORTIONAL_ESTIMATE

    val chapterDurationMs: Long
        get() = (chapterEndMs - chapterStartMs).coerceAtLeast(1L)

    /**
     * Resolves which paragraph index is actively spoken at [positionMs] via O(log N) binary search.
     * Returns `null` when audio is clearly outside this chapter's spoken bounds (e.g., intro music,
     * outro silence, or a different chapter inside a multi-chapter publisher episode).
     */
    fun activeParagraphIndexAt(positionMs: Long): Int? {
        if (segments.isEmpty()) return null
        val pos = positionMs.coerceAtLeast(0L)
        val firstStart = segments.first().startMs
        val lastEnd = segments.last().endMs

        if (pos < firstStart - PRE_ROLL_TOLERANCE_MS) return null
        if (pos > lastEnd + POST_ROLL_TOLERANCE_MS) return null
        if (pos < firstStart) return segments.first().index
        if (pos >= lastEnd) return segments.last().index

        var lo = 0
        var hi = segments.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val seg = segments[mid]
            when {
                pos < seg.startMs -> hi = mid - 1
                pos >= seg.endMs -> lo = mid + 1
                else -> return seg.index
            }
        }
        return segments[hi.coerceIn(0, segments.lastIndex)].index
    }

    /**
     * Returns the exact seek timestamp (in ms) corresponding to the start of paragraph [index],
     * or `null` if this recording does not cover [index] (e.g., paragraph belongs to Part 2).
     */
    fun seekTimestampForParagraph(index: Int): Long? {
        if (segments.isEmpty()) return null
        var lo = 0
        var hi = segments.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val seg = segments[mid]
            when {
                index < seg.index -> hi = mid - 1
                index > seg.index -> lo = mid + 1
                else -> return seg.startMs
            }
        }
        return null
    }

    /**
     * Normalized [0f..1f] speaking progress inside the active paragraph.
     */
    fun progressWithinParagraph(index: Int, positionMs: Long): Float {
        val seg = segments.firstOrNull { it.index == index } ?: return 0f
        val span = (seg.endMs - seg.startMs).coerceAtLeast(1L)
        return ((positionMs - seg.startMs).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    companion object {
        private const val PRE_ROLL_TOLERANCE_MS = 1_500L
        private const val POST_ROLL_TOLERANCE_MS = 2_000L
    }
}

/**
 * Unified multi-recording chapter audio coordinator.
 * Supports chapters that span multiple recordings (e.g. Part 1 + Part 2 in `Turuq al-Irshad`)
 * as well as multi-chapter episodes (`Çağ ve Nesil 1 & 3`, `Fasıldan Fasıla 1 & 2`).
 */
data class ChapterUnifiedAudioMap(
    val links: List<BookAudioLink>,
    val timelinesByRecordingId: Map<String, ChapterAudioTimeline>,
) {
    fun timelineFor(recordingId: String?): ChapterAudioTimeline? =
        if (recordingId == null) null else timelinesByRecordingId[recordingId]

    /**
     * Resolves the best `(BookAudioLink, seekMs)` covering [paragraphIndex].
     * Prefers [preferredRecordingId] when it covers the paragraph, otherwise switches smoothly
     * to whichever recording part covers that paragraph.
     */
    fun bestLinkForParagraph(
        paragraphIndex: Int,
        preferredRecordingId: String? = null,
    ): Pair<BookAudioLink, Long>? {
        if (preferredRecordingId != null) {
            val prefLink = links.firstOrNull { it.recordingId == preferredRecordingId }
            val prefSeek = timelinesByRecordingId[preferredRecordingId]?.seekTimestampForParagraph(paragraphIndex)
            if (prefLink != null && prefSeek != null) {
                return prefLink to prefSeek
            }
        }
        for (link in links) {
            val seek = timelinesByRecordingId[link.recordingId]?.seekTimestampForParagraph(paragraphIndex)
            if (seek != null) return link to seek
        }
        return null
    }

    /**
     * Returns the next recording part for this chapter after [recordingId] finishes (e.g. Part 1 -> Part 2).
     */
    fun nextPartLinkAfter(recordingId: String?): BookAudioLink? {
        if (recordingId == null || links.size <= 1) return null
        val idx = links.indexOfFirst { it.recordingId == recordingId }
        if (idx < 0 || idx >= links.lastIndex) return null
        return links[idx + 1]
    }
}

/**
 * First-principles audio-to-text synchronization engine.
 *
 * Uses three tiers in strict precision order:
 * 1. **Word-Token Piecewise-Linear Monotonic Alignment (`recording_text_verification`)**:
 *    - Maps every paragraph to a cumulative word-token coordinate line `[0 .. totalWords]`.
 *    - Projects verified windows `(audio_start_ms..audio_end_ms ↔ first_text_id:first_token .. last_text_id:last_token)`
 *      onto `(timeMs, wordPos)` knot pairs.
 *    - Rejects low-confidence backward/impossible outlier windows via weighted monotonic LIS DP.
 *    - Computes exact chapter audio slice `[chapterStartMs..chapterEndMs]` and covered paragraph range
 *      `[coveredStartIndex..coveredEndIndex]` — preventing multi-chapter episodes from stretching into
 *      other chapters and preventing multi-part chapters from squishing uncovered paragraphs.
 *    - Inverts the monotonic knot curve to interpolate exact paragraph boundaries to ~1–2s precision.
 * 2. **Single Verified Anchor Sync (`book_audio_links`)**:
 *    - Pins verified `local_start_ms..local_end_ms` and distributes surrounding text cleanly.
 * 3. **Proportional Character-Weight Estimate**:
 *    - Clean fallback for unverified recordings.
 */
object ChapterAudioTextSyncEngine {

    private const val DEFAULT_WORDS_PER_MS = 0.0021 // ~126 WPM typical Arabic/Turkish narration
    private const val MIN_WORDS_PER_MS = 0.00075
    private const val MAX_WORDS_PER_MS = 0.0055

    private data class WindowObservation(
        val startMs: Long,
        val endMs: Long,
        val firstIdx: Int,
        val lastIdx: Int,
        val startWord: Double,
        val endWord: Double,
        val hasExactTokens: Boolean,
        val isHighConfidence: Boolean,
        val weight: Double,
    ) {
        val midMs: Double get() = (startMs + endMs) * 0.5
        val midWord: Double get() = (startWord + endWord) * 0.5
    }

    private data class TimeWordKnot(
        val timeMs: Long,
        val wordPos: Double,
        val weight: Double,
    )

    fun buildUnifiedChapterMap(
        texts: List<CloudTextBlock>,
        audioLinks: List<BookAudioLink>,
        verifiedWindows: List<VerifiedAudioWindow>,
        liveDurationByRecordingId: Map<String, Long> = emptyMap(),
    ): ChapterUnifiedAudioMap {
        if (audioLinks.isEmpty()) {
            return ChapterUnifiedAudioMap(emptyList(), emptyMap())
        }
        val map = LinkedHashMap<String, ChapterAudioTimeline>(audioLinks.size)
        for (link in audioLinks) {
            if (map.containsKey(link.recordingId)) continue
            val dur = liveDurationByRecordingId[link.recordingId]?.takeIf { it > 0L }
                ?: link.audioDurationMs
                ?: 0L
            map[link.recordingId] = buildTimeline(
                texts = texts,
                audioLink = link,
                durationMs = dur,
                verifiedWindows = verifiedWindows,
            )
        }
        // Sort links by coveredStartIndex so Part 1 always precedes Part 2 even if IDs differ
        val orderedLinks = audioLinks
            .distinctBy { it.recordingId }
            .sortedWith(
                compareBy<BookAudioLink> { map[it.recordingId]?.coveredStartIndex ?: 0 }
                    .thenBy { map[it.recordingId]?.chapterStartMs ?: 0L }
                    .thenBy { it.recordingId }
            )
        return ChapterUnifiedAudioMap(
            links = orderedLinks,
            timelinesByRecordingId = map,
        )
    }

    fun buildTimeline(
        texts: List<CloudTextBlock>,
        audioLink: BookAudioLink?,
        durationMs: Long,
        verifiedWindows: List<VerifiedAudioWindow> = emptyList(),
    ): ChapterAudioTimeline {
        if (texts.isEmpty()) {
            val safeDur = durationMs.coerceAtLeast(0L)
            return ChapterAudioTimeline(
                segments = emptyList(),
                totalDurationMs = safeDur,
                chapterStartMs = 0L,
                chapterEndMs = safeDur,
            )
        }

        val targetRecordingId = audioLink?.recordingId
        val recordingWindows = verifiedWindows.filter { w ->
            (targetRecordingId == null || w.recordingId == targetRecordingId) &&
                w.audioEndMs > w.audioStartMs &&
                w.firstTextId != null
        }

        val maxWindowEnd = recordingWindows.maxOfOrNull { it.audioEndMs } ?: 0L
        val effectiveDuration = maxOf(
            durationMs,
            audioLink?.audioDurationMs ?: 0L,
            maxWindowEnd,
            1_000L,
        )

        // Word-token coordinate grid (preserves Arabic diacritics attached to letters)
        val wordCounts = IntArray(texts.size) { i -> countWords(texts[i].text) }
        val cumStart = IntArray(texts.size)
        val cumEnd = IntArray(texts.size)
        var runningWords = 0
        for (i in texts.indices) {
            cumStart[i] = runningWords
            runningWords += wordCounts[i]
            cumEnd[i] = runningWords
        }
        val totalWords = runningWords.coerceAtLeast(1)
        val charWeights = texts.map { it.text.trim().length.coerceAtLeast(24).toLong() }

        // ------------------------------------------------------------------
        // TIER 1: Word-Token Piecewise-Linear Monotonic Alignment
        // ------------------------------------------------------------------
        if (recordingWindows.isNotEmpty()) {
            val idxByTextId = HashMap<Long, Int>(texts.size * 2)
            texts.forEachIndexed { i, b -> idxByTextId[b.id] = i }

            val rawObs = recordingWindows.mapNotNull { w ->
                val firstIdx = w.firstTextId?.let { idxByTextId[it] } ?: return@mapNotNull null
                val lastIdx = (w.lastTextId?.let { idxByTextId[it] } ?: firstIdx).coerceAtLeast(firstIdx)
                val hasTokens = w.firstToken != null && w.lastToken != null
                val startWord = if (w.firstToken != null) {
                    (cumStart[firstIdx] + w.firstToken.coerceIn(0, wordCounts[firstIdx] - 1)).toDouble()
                } else {
                    cumStart[firstIdx].toDouble()
                }
                val endWord = if (w.lastToken != null) {
                    (cumStart[lastIdx] + (w.lastToken + 1).coerceIn(1, wordCounts[lastIdx])).toDouble()
                } else {
                    cumEnd[lastIdx].toDouble()
                }.coerceAtLeast(startWord + 1.0)

                val share = (w.matchedTermShare ?: if (w.isHighConfidence) 0.85 else 0.50).coerceIn(0.05, 1.0)
                val confidenceBoost = when {
                    w.reviewKind == "timed_link" && w.isHighConfidence -> 4.0
                    w.isHighConfidence -> 3.0
                    else -> 1.0
                }
                WindowObservation(
                    startMs = w.audioStartMs.coerceIn(0L, effectiveDuration),
                    endMs = w.audioEndMs.coerceIn((w.audioStartMs + 1L).coerceAtMost(effectiveDuration), effectiveDuration),
                    firstIdx = firstIdx,
                    lastIdx = lastIdx,
                    startWord = startWord,
                    endWord = endWord,
                    hasExactTokens = hasTokens,
                    isHighConfidence = w.isHighConfidence,
                    weight = confidenceBoost * share,
                )
            }

            // Filter out very-low-share partial noise matches when better windows exist
            val qualityObs = rawObs.filter { it.isHighConfidence || it.weight >= 0.24 }
                .ifEmpty { rawObs }
                .sortedWith(compareBy<WindowObservation> { it.startMs }.thenByDescending { it.weight })

            val chain = selectMonotonicChain(qualityObs)
            if (chain.isNotEmpty()) {
                val hasAnyExactTokens = chain.any { it.hasExactTokens }
                val verifiedIndices = HashSet<Int>()
                for (o in chain) {
                    for (i in o.firstIdx..o.lastIdx) verifiedIndices.add(i)
                }

                val knots = buildMonotonicKnots(chain, cumStart, cumEnd)
                if (knots.isNotEmpty()) {
                    val rate = estimateSpeakingRate(knots, chain)
                    val isExcerptOnly = audioLink?.isExcerpt == true

                    val firstObs = chain.first()
                    val lastObs = chain.last()
                    val firstKnot = knots.first()
                    val lastKnot = knots.last()

                    // Determine true coveredStartIndex & chapterStartMs
                    val leadingWords = firstKnot.wordPos.coerceAtLeast(0.0)
                    val leadingNeededMs = (leadingWords / rate).roundToLong()
                    val startsNearBeginning = firstObs.firstIdx == 0 || (
                        !isExcerptOnly &&
                            leadingWords <= 150.0 &&
                            leadingNeededMs <= firstKnot.timeMs + 18_000L
                        )

                    val coveredStartIndex: Int
                    val chapterStartMs: Long
                    if (startsNearBeginning) {
                        coveredStartIndex = 0
                        chapterStartMs = (firstKnot.timeMs - leadingNeededMs).coerceAtLeast(0L)
                    } else {
                        // Part 2 of a multi-part chapter OR excerpt-only recording:
                        // Do NOT compress earlier uncovered paragraphs into intro silence!
                        coveredStartIndex = firstObs.firstIdx
                        val wordsIntoFirstPara = (firstKnot.wordPos - cumStart[coveredStartIndex]).coerceAtLeast(0.0)
                        chapterStartMs = (firstKnot.timeMs - (wordsIntoFirstPara / rate).roundToLong())
                            .coerceAtLeast(0L)
                    }

                    // Determine true coveredEndIndex & chapterEndMs
                    val trailingAudioAvailableMs = (effectiveDuration - lastKnot.timeMs).coerceAtLeast(0L)
                    val remainingWordsInChapter = (totalWords - lastKnot.wordPos).coerceAtLeast(0.0)
                    val remainingNeededMs = (remainingWordsInChapter / rate).roundToLong()
                    val isMultiChapterEpisode = audioLink?.mediaCoverage == "complete_publisher_episode"

                    val coveredEndIndex: Int
                    val chapterEndMs: Long
                    if (isExcerptOnly) {
                        // Excerpt recording: cover ONLY verified paragraphs + completion of last verified paragraph
                        coveredEndIndex = lastObs.lastIdx
                        val tailWordsInLastPara = (cumEnd[coveredEndIndex] - lastKnot.wordPos).coerceAtLeast(0.0)
                        val tailMs = (tailWordsInLastPara / rate).roundToLong()
                        chapterEndMs = (lastKnot.timeMs + tailMs)
                            .coerceAtLeast(lastObs.endMs)
                            .coerceAtMost(effectiveDuration)
                    } else if (lastObs.lastIdx >= texts.lastIndex) {
                        coveredEndIndex = texts.lastIndex
                        val tailMs = (remainingWordsInChapter / rate).roundToLong()
                        chapterEndMs = if (isMultiChapterEpisode || trailingAudioAvailableMs > max(45_000L, tailMs * 2 + 20_000L)) {
                            // Multi-chapter episode: cap cleanly at end of THIS chapter!
                            (lastKnot.timeMs + tailMs.coerceAtLeast(2_000L))
                                .coerceAtLeast(lastObs.endMs)
                                .coerceAtMost(effectiveDuration)
                        } else {
                            // Single-chapter recording: extend smoothly to end of audio
                            effectiveDuration.coerceAtLeast(lastObs.endMs)
                        }
                    } else if (remainingNeededMs <= trailingAudioAvailableMs + 18_000L) {
                        // Remaining paragraphs fit comfortably in the trailing audio
                        coveredEndIndex = texts.lastIndex
                        chapterEndMs = if (isMultiChapterEpisode || trailingAudioAvailableMs > max(55_000L, remainingNeededMs * 2 + 20_000L)) {
                            (lastKnot.timeMs + remainingNeededMs.coerceAtLeast(2_000L))
                                .coerceAtLeast(lastObs.endMs)
                                .coerceAtMost(effectiveDuration)
                        } else {
                            effectiveDuration.coerceAtLeast(lastObs.endMs)
                        }
                    } else {
                        // Part 1 of a multi-part chapter (e.g. turuq_al_irshad-02 ends mid-chapter):
                        // Only extend coverage as far as trailing audio can physically speak!
                        val maxSpeakableWord = lastKnot.wordPos + trailingAudioAvailableMs * rate * 1.15
                        var endIdx = lastObs.lastIdx
                        while (endIdx < texts.lastIndex && cumStart[endIdx + 1] < maxSpeakableWord - 4.0) {
                            endIdx++
                        }
                        coveredEndIndex = endIdx
                        chapterEndMs = effectiveDuration.coerceAtLeast(lastObs.endMs)
                    }

                    // Build complete bounded knot curve [chapterStartMs .. chapterEndMs]
                    val boundedKnots = ArrayList<TimeWordKnot>(knots.size + 2)
                    val startBoundaryWord = cumStart[coveredStartIndex].toDouble()
                    val endBoundaryWord = cumEnd[coveredEndIndex].toDouble()
                    if (chapterStartMs < firstKnot.timeMs || startBoundaryWord < firstKnot.wordPos) {
                        boundedKnots += TimeWordKnot(chapterStartMs, startBoundaryWord, 1.0)
                    }
                    for (k in knots) {
                        val clampedT = k.timeMs.coerceIn(chapterStartMs, chapterEndMs)
                        val clampedW = k.wordPos.coerceIn(startBoundaryWord, endBoundaryWord)
                        val prev = boundedKnots.lastOrNull()
                        if (prev == null || (clampedT > prev.timeMs && clampedW >= prev.wordPos)) {
                            boundedKnots += TimeWordKnot(clampedT, clampedW, k.weight)
                        } else if (clampedT == prev.timeMs && clampedW > prev.wordPos) {
                            boundedKnots[boundedKnots.lastIndex] = TimeWordKnot(clampedT, clampedW, max(prev.weight, k.weight))
                        }
                    }
                    val lastBounded = boundedKnots.lastOrNull()
                    if (lastBounded == null || chapterEndMs > lastBounded.timeMs || endBoundaryWord > lastBounded.wordPos) {
                        boundedKnots += TimeWordKnot(
                            timeMs = max(chapterEndMs, (lastBounded?.timeMs ?: chapterStartMs) + 1L),
                            wordPos = endBoundaryWord,
                            weight = 1.0,
                        )
                    }

                    val finalEndMs = boundedKnots.last().timeMs
                    val segments = ArrayList<ParagraphAudioSegment>(coveredEndIndex - coveredStartIndex + 1)
                    var cursorMs = chapterStartMs
                    for (i in coveredStartIndex..coveredEndIndex) {
                        val block = texts[i]
                        val segStart = if (i == coveredStartIndex) chapterStartMs else cursorMs
                        val interpEnd = if (i == coveredEndIndex) {
                            finalEndMs
                        } else {
                            interpolateTimeAtWord(cumEnd[i].toDouble(), boundedKnots)
                        }
                        val segEnd = interpEnd
                            .coerceAtLeast(segStart + 100L)
                            .coerceAtMost(finalEndMs)
                        segments += ParagraphAudioSegment(
                            index = i,
                            textId = block.id,
                            position = block.position,
                            startMs = segStart,
                            endMs = segEnd,
                            isVerifiedAnchor = i in verifiedIndices,
                        )
                        cursorMs = segEnd
                    }

                    val isSlicedEpisode = !isExcerptOnly && (
                        isMultiChapterEpisode ||
                            (chapterStartMs > 12_000L && coveredStartIndex == 0) ||
                            (effectiveDuration - finalEndMs > 30_000L && coveredEndIndex == texts.lastIndex)
                        )

                    val highConfObs = chain.firstOrNull { it.isHighConfidence } ?: firstObs
                    return ChapterAudioTimeline(
                        segments = segments,
                        totalDurationMs = effectiveDuration,
                        chapterStartMs = chapterStartMs,
                        chapterEndMs = finalEndMs,
                        isSlicedEpisode = isSlicedEpisode,
                        coveredStartIndex = coveredStartIndex,
                        coveredEndIndex = coveredEndIndex,
                        verifiedAnchorIndex = highConfObs.firstIdx,
                        verifiedWindowStartMs = highConfObs.startMs,
                        verifiedWindowEndMs = highConfObs.endMs,
                        verifiedAnchorCount = verifiedIndices.size,
                        syncMode = if (hasAnyExactTokens) {
                            ChapterSyncMode.WORD_TOKEN_VERIFIED
                        } else {
                            ChapterSyncMode.PASSAGE_VERIFIED
                        },
                    )
                }
            }
        }

        // ------------------------------------------------------------------
        // TIER 2: Single Verified Anchor Sync from `book_audio_links`
        // ------------------------------------------------------------------
        val localStart = audioLink?.localStartMs
        val localEnd = audioLink?.localEndMs
        if (audioLink != null && audioLink.passageTimedToUploadedAudio && localStart != null && localEnd != null && localEnd > localStart) {
            val winStart = localStart.coerceIn(0L, effectiveDuration)
            val winEnd = localEnd.coerceIn(winStart + 1L, effectiveDuration)
            val matchedAnchor = findVerifiedAnchorParagraph(texts, audioLink)

            if (matchedAnchor != null) {
                val segments = ArrayList<ParagraphAudioSegment>(texts.size)
                distributeRange(texts, charWeights, 0 until matchedAnchor, 0L, winStart, segments)
                val anchorBlock = texts[matchedAnchor]
                segments += ParagraphAudioSegment(
                    index = matchedAnchor,
                    textId = anchorBlock.id,
                    position = anchorBlock.position,
                    startMs = winStart,
                    endMs = winEnd,
                    isVerifiedAnchor = true,
                )
                distributeRange(texts, charWeights, (matchedAnchor + 1) until texts.size, winEnd, effectiveDuration, segments)
                return ChapterAudioTimeline(
                    segments = segments,
                    totalDurationMs = effectiveDuration,
                    chapterStartMs = 0L,
                    chapterEndMs = effectiveDuration,
                    isSlicedEpisode = false,
                    coveredStartIndex = 0,
                    coveredEndIndex = texts.lastIndex,
                    verifiedAnchorIndex = matchedAnchor,
                    verifiedWindowStartMs = winStart,
                    verifiedWindowEndMs = winEnd,
                    verifiedAnchorCount = 1,
                    syncMode = ChapterSyncMode.PASSAGE_VERIFIED,
                )
            } else {
                val segments = ArrayList<ParagraphAudioSegment>(texts.size)
                val chapterSpanEnd = effectiveDuration.coerceAtLeast(winEnd)
                distributeRange(
                    texts = texts,
                    weights = charWeights,
                    indices = texts.indices,
                    startMs = winStart,
                    endMs = chapterSpanEnd,
                    out = segments,
                    markFirstAsVerified = true,
                )
                return ChapterAudioTimeline(
                    segments = segments,
                    totalDurationMs = effectiveDuration,
                    chapterStartMs = winStart,
                    chapterEndMs = chapterSpanEnd,
                    isSlicedEpisode = winStart > 12_000L,
                    coveredStartIndex = 0,
                    coveredEndIndex = texts.lastIndex,
                    verifiedAnchorIndex = 0,
                    verifiedWindowStartMs = winStart,
                    verifiedWindowEndMs = winEnd,
                    verifiedAnchorCount = 1,
                    syncMode = ChapterSyncMode.PASSAGE_VERIFIED,
                )
            }
        }

        // ------------------------------------------------------------------
        // TIER 3: Standard full-chapter proportional estimate across [0, effectiveDuration]
        // ------------------------------------------------------------------
        val segments = ArrayList<ParagraphAudioSegment>(texts.size)
        distributeRange(texts, charWeights, texts.indices, 0L, effectiveDuration, segments)
        return ChapterAudioTimeline(
            segments = segments,
            totalDurationMs = effectiveDuration,
            chapterStartMs = 0L,
            chapterEndMs = effectiveDuration,
            isSlicedEpisode = false,
            coveredStartIndex = 0,
            coveredEndIndex = texts.lastIndex,
            syncMode = ChapterSyncMode.PROPORTIONAL_ESTIMATE,
        )
    }

    /**
     * Weighted Longest Monotonic Subsequence (DP) to reject spurious backward/forward ASR outliers
     * while preserving valid consecutive and slightly overlapping verified windows.
     */
    private fun selectMonotonicChain(obs: List<WindowObservation>): List<WindowObservation> {
        if (obs.size <= 1) return obs
        val n = obs.size
        val dp = DoubleArray(n) { obs[it].weight }
        val prev = IntArray(n) { -1 }

        for (i in 0 until n) {
            val b = obs[i]
            for (j in 0 until i) {
                val a = obs[j]
                val dtMs = b.midMs - a.midMs
                if (dtMs <= 0.0) continue
                val dw = b.midWord - a.midWord
                val dtSec = dtMs / 1000.0
                val maxPlausibleJump = max(45.0, dtSec * 9.5)
                // Allow small overlap tolerance (-8 words) for adjacent windows, reject true backward jumps
                if (dw >= -8.0 && dw <= maxPlausibleJump && b.firstIdx >= a.firstIdx) {
                    val candidate = dp[j] + b.weight
                    if (candidate > dp[i]) {
                        dp[i] = candidate
                        prev[i] = j
                    }
                }
            }
        }

        var bestIdx = 0
        for (i in 1 until n) {
            if (dp[i] > dp[bestIdx]) bestIdx = i
        }
        val result = ArrayList<WindowObservation>()
        var cur = bestIdx
        while (cur != -1) {
            result.add(obs[cur])
            cur = prev[cur]
        }
        result.reverse()
        return result
    }

    private fun buildMonotonicKnots(
        chain: List<WindowObservation>,
        cumStart: IntArray,
        cumEnd: IntArray,
    ): List<TimeWordKnot> {
        val rawKnots = ArrayList<TimeWordKnot>(chain.size * 2)
        var i = 0
        while (i < chain.size) {
            val o = chain[i]
            if (o.hasExactTokens) {
                rawKnots += TimeWordKnot(o.startMs, o.startWord, o.weight)
                rawKnots += TimeWordKnot(o.endMs, o.endWord, o.weight)
                i++
            } else {
                // Paragraph-only windows (e.g. parallel translations): merge consecutive spans of the same paragraph range
                var groupEndMs = o.endMs
                var groupWeight = o.weight
                var j = i + 1
                while (j < chain.size &&
                    !chain[j].hasExactTokens &&
                    chain[j].firstIdx == o.firstIdx &&
                    chain[j].lastIdx == o.lastIdx
                ) {
                    groupEndMs = max(groupEndMs, chain[j].endMs)
                    groupWeight = max(groupWeight, chain[j].weight)
                    j++
                }
                rawKnots += TimeWordKnot(o.startMs, cumStart[o.firstIdx].toDouble(), groupWeight)
                rawKnots += TimeWordKnot(groupEndMs, cumEnd[o.lastIdx].toDouble(), groupWeight)
                i = j
            }
        }

        rawKnots.sortWith(compareBy<TimeWordKnot> { it.timeMs }.thenBy { it.wordPos })

        // Collapse knots within 400ms and enforce monotonic non-decreasing wordPos
        val merged = ArrayList<TimeWordKnot>(rawKnots.size)
        for (k in rawKnots) {
            val last = merged.lastOrNull()
            if (last == null) {
                merged += k
            } else if (k.timeMs - last.timeMs <= 400L) {
                val chosenWord = if (k.weight > last.weight * 1.3) {
                    max(last.wordPos, k.wordPos)
                } else {
                    max(last.wordPos, (last.wordPos + k.wordPos) * 0.5)
                }
                merged[merged.lastIndex] = TimeWordKnot(
                    timeMs = max(last.timeMs, k.timeMs),
                    wordPos = chosenWord,
                    weight = max(last.weight, k.weight),
                )
            } else {
                val monotonicWord = max(last.wordPos, k.wordPos)
                merged += TimeWordKnot(k.timeMs, monotonicWord, k.weight)
            }
        }
        return merged
    }

    private fun estimateSpeakingRate(
        knots: List<TimeWordKnot>,
        chain: List<WindowObservation>,
    ): Double {
        if (knots.size >= 2) {
            val spanWords = knots.last().wordPos - knots.first().wordPos
            val spanMs = knots.last().timeMs - knots.first().timeMs
            if (spanWords >= 12.0 && spanMs >= 5_000L) {
                return (spanWords / spanMs.toDouble()).coerceIn(MIN_WORDS_PER_MS, MAX_WORDS_PER_MS)
            }
        }
        val windowRates = chain.mapNotNull { o ->
            val dt = o.endMs - o.startMs
            val dw = o.endWord - o.startWord
            if (dt >= 4_000L && dw >= 4.0) dw / dt.toDouble() else null
        }.sorted()
        if (windowRates.isNotEmpty()) {
            return windowRates[windowRates.size / 2].coerceIn(MIN_WORDS_PER_MS, MAX_WORDS_PER_MS)
        }
        return DEFAULT_WORDS_PER_MS
    }

    private fun interpolateTimeAtWord(wordX: Double, knots: List<TimeWordKnot>): Long {
        if (knots.isEmpty()) return 0L
        if (wordX <= knots.first().wordPos) return knots.first().timeMs
        if (wordX >= knots.last().wordPos) return knots.last().timeMs

        // Find the segment straddling wordX
        for (k in 0 until knots.lastIndex) {
            val a = knots[k]
            val b = knots[k + 1]
            if (wordX <= b.wordPos) {
                val dw = b.wordPos - a.wordPos
                if (dw <= 1e-6) return a.timeMs
                val ratio = ((wordX - a.wordPos) / dw).coerceIn(0.0, 1.0)
                return a.timeMs + ((b.timeMs - a.timeMs) * ratio).roundToLong()
            }
        }
        return knots.last().timeMs
    }

    internal fun countWords(text: String): Int {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return 1
        var count = 0
        var inWord = false
        for (ch in trimmed) {
            val isSeparator = ch.isWhitespace() ||
                ch == '.' || ch == ',' || ch == ';' || ch == ':' ||
                ch == '!' || ch == '?' || ch == '(' || ch == ')' ||
                ch == '[' || ch == ']' || ch == '{' || ch == '}' ||
                ch == '"' || ch == '«' || ch == '»' || ch == '،' ||
                ch == '؛' || ch == '؟' || ch == '…' || ch == '—' || ch == '–'
            if (!isSeparator) {
                if (!inWord) {
                    count++
                    inWord = true
                }
            } else {
                inWord = false
            }
        }
        return count.coerceAtLeast(1)
    }

    private fun findVerifiedAnchorParagraph(texts: List<CloudTextBlock>, link: BookAudioLink): Int? {
        link.paragraphPosition?.let { pos ->
            val byPos = texts.indexOfFirst { it.position == pos }
            if (byPos >= 0) return byPos
        }
        val passage = link.linkedPassage?.trim().orEmpty()
        if (passage.length >= 12) {
            val normNeedle = normalizeForMatching(passage).take(64)
            if (normNeedle.length >= 10) {
                val exactIdx = texts.indexOfFirst { block ->
                    normalizeForMatching(block.text).contains(normNeedle)
                }
                if (exactIdx >= 0) return exactIdx

                val needleWords = normNeedle.split(' ').filter { it.length >= 3 }.toSet()
                if (needleWords.isNotEmpty()) {
                    var bestIdx = -1
                    var bestScore = 0
                    texts.forEachIndexed { idx, block ->
                        val blockWords = normalizeForMatching(block.text).split(' ').toSet()
                        val overlap = needleWords.count { it in blockWords }
                        if (overlap > bestScore) {
                            bestScore = overlap
                            bestIdx = idx
                        }
                    }
                    if (bestIdx >= 0 && bestScore >= (needleWords.size / 2).coerceAtLeast(2)) {
                        return bestIdx
                    }
                }
            }
        }
        return null
    }

    private fun distributeRange(
        texts: List<CloudTextBlock>,
        weights: List<Long>,
        indices: IntRange,
        startMs: Long,
        endMs: Long,
        out: MutableList<ParagraphAudioSegment>,
        markFirstAsVerified: Boolean = false,
        verifiedSet: Set<Int> = emptySet(),
    ) {
        if (indices.isEmpty()) return
        val totalWeight = indices.sumOf { weights[it] }.coerceAtLeast(1L)
        val span = (endMs - startMs).coerceAtLeast(1L)
        var cursorWeight = 0L
        indices.forEachIndexed { offset, idx ->
            val segStart = startMs + (span * cursorWeight) / totalWeight
            cursorWeight += weights[idx]
            val segEnd = if (idx == indices.last) endMs else startMs + (span * cursorWeight) / totalWeight
            val block = texts[idx]
            out += ParagraphAudioSegment(
                index = idx,
                textId = block.id,
                position = block.position,
                startMs = segStart,
                endMs = segEnd.coerceAtLeast(segStart + 1L),
                isVerifiedAnchor = (markFirstAsVerified && offset == 0) || idx in verifiedSet,
            )
        }
    }

    private fun normalizeForMatching(raw: String): String =
        ArabicNormalizer.normalizeForSearch(raw)
            .lowercase()
            .replace(Regex("[^\\p{L}\\p{Nd}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
