package com.alnoor.bookapp.domain

import androidx.compose.runtime.Immutable

@Immutable
data class SpeechChunk(
    val text: String,
    val baseCharOffset: Int,
)

/**
 * Pure-Kotlin Arabic sentence chunker for smooth TTS phrasing and accurate character-offset tracking.
 * Splits paragraphs at natural Arabic punctuation (., ؟, !, ؛, ،) into ~220-340 char chunks while
 * preserving exact [baseCharOffset] into the original paragraph string so live word highlighting
 * stays 1:1 synchronized even across long paragraphs.
 */
object AudioTextChunker {

    fun chunkParagraph(text: String, maxChunkChars: Int = 320): List<SpeechChunk> {
        if (text.isBlank()) return emptyList()
        val safeMax = maxChunkChars.coerceAtLeast(80)
        val chunks = mutableListOf<SpeechChunk>()
        var cursor = 0
        val n = text.length

        while (cursor < n) {
            while (cursor < n && text[cursor].isWhitespace()) cursor++
            if (cursor >= n) break

            val remaining = n - cursor
            if (remaining <= safeMax) {
                val end = trimEndIndex(text, cursor, n)
                if (end > cursor) {
                    chunks.add(SpeechChunk(text = text.substring(cursor, end), baseCharOffset = cursor))
                }
                break
            }

            val splitEnd = findChunkSplit(text, cursor, cursor + safeMax)
            val trimmedEnd = trimEndIndex(text, cursor, splitEnd)
            if (trimmedEnd > cursor) {
                chunks.add(SpeechChunk(text = text.substring(cursor, trimmedEnd), baseCharOffset = cursor))
            }
            cursor = splitEnd.coerceAtLeast(cursor + 1)
        }
        return chunks
    }

    fun findWordStartOffset(text: String, charOffset: Int): Int {
        if (text.isEmpty() || charOffset <= 0) return 0
        var idx = charOffset.coerceAtMost(text.lastIndex)
        // Skip forward past leading whitespace if the offset landed on whitespace
        if (text[idx].isWhitespace()) {
            while (idx < text.length && text[idx].isWhitespace()) idx++
            return idx.coerceAtMost(text.lastIndex)
        }
        // Step back to the start of the current word so TTS never clips the beginning of a word
        while (idx > 0 && !text[idx - 1].isWhitespace()) {
            idx--
        }
        return idx
    }

    /**
     * Slices a [SpeechChunk] from [localOffset] (snapped cleanly to the start of the active word)
     * so changing speech speed or resuming after pause continues from the exact spoken word
     * while preserving 1:1 [baseCharOffset] alignment into the original paragraph.
     */
    fun sliceChunkFromOffset(chunk: SpeechChunk, localOffset: Int): SpeechChunk {
        if (localOffset <= 0 || chunk.text.isEmpty()) return chunk
        val wordStart = findWordStartOffset(chunk.text, localOffset)
        if (wordStart <= 0 || wordStart >= chunk.text.length) return chunk
        val remaining = chunk.text.substring(wordStart)
        if (remaining.isBlank()) return chunk
        return SpeechChunk(
            text = remaining,
            baseCharOffset = chunk.baseCharOffset + wordStart,
        )
    }

    private fun trimEndIndex(text: String, start: Int, end: Int): Int {
        var e = end
        while (e > start && text[e - 1].isWhitespace()) e--
        return e
    }

    private fun findChunkSplit(text: String, start: Int, limit: Int): Int {
        val safeLimit = limit.coerceAtMost(text.length)
        val minSentence = start + ((safeLimit - start) * 0.45f).toInt()
        // 1. Prefer strong sentence boundary (. ؟ ! ؛)
        for (i in safeLimit - 1 downTo minSentence) {
            val ch = text[i]
            if (ch == '.' || ch == '؟' || ch == '!' || ch == '؛' || ch == '۝') {
                return i + 1
            }
        }
        // 2. Fall back to Arabic comma (،) or colon (:)
        val minClause = start + ((safeLimit - start) * 0.55f).toInt()
        for (i in safeLimit - 1 downTo minClause) {
            val ch = text[i]
            if (ch == '،' || ch == ':') {
                return i + 1
            }
        }
        // 3. Fall back to whitespace so we never split inside an Arabic word
        for (i in safeLimit - 1 downTo start + 1) {
            if (text[i].isWhitespace()) {
                return i + 1
            }
        }
        return safeLimit
    }
}
