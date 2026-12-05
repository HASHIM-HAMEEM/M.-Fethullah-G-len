package com.alnoor.bookapp.domain

/**
 * Pure, script-aware word & sentence span selection engine supporting Arabic (including harakat/diacritics
 * and tatweel), Turkish, English, and general Unicode prose.
 */
object TextSpanSelectionEngine {

    data class CharSpan(val start: Int, val end: Int) {
        val isEmpty: Boolean get() = end <= start
        val length: Int get() = (end - start).coerceAtLeast(0)
    }

    /**
     * Expands a single character offset (from `TextLayoutResult.getOffsetForPosition`)
     * to the enclosing word boundaries. Falls back cleanly to nearby word if tapping whitespace/punctuation.
     */
    fun wordSpanAt(text: String, rawOffset: Int): CharSpan {
        if (text.isEmpty()) return CharSpan(0, 0)
        val n = text.length
        var idx = rawOffset.coerceIn(0, n - 1)

        if (!isWordChar(text[idx])) {
            // Look slightly left then right for an adjacent word character
            var left = idx - 1
            while (left >= 0 && !isWordChar(text[left]) && idx - left <= 3) left--
            var right = idx + 1
            while (right < n && !isWordChar(text[right]) && right - idx <= 3) right++
            idx = when {
                left >= 0 && isWordChar(text[left]) -> left
                right < n && isWordChar(text[right]) -> right
                else -> idx
            }
        }

        if (!isWordChar(text[idx])) {
            return CharSpan(idx, (idx + 1).coerceAtMost(n))
        }

        var start = idx
        while (start > 0 && isWordChar(text[start - 1])) start--
        var end = idx + 1
        while (end < n && isWordChar(text[end])) end++
        return CharSpan(start, end)
    }

    /**
     * Computes a word-snapped selection spanning from [anchorOffset] to [focusOffset],
     * regardless of forward or backward drag direction.
     */
    fun wordSnappedRange(text: String, anchorOffset: Int, focusOffset: Int): CharSpan {
        if (text.isEmpty()) return CharSpan(0, 0)
        val a = wordSpanAt(text, anchorOffset)
        val b = wordSpanAt(text, focusOffset)
        return CharSpan(
            start = minOf(a.start, b.start).coerceIn(0, text.length),
            end = maxOf(a.end, b.end).coerceIn(0, text.length),
        )
    }

    /**
     * Expands the current selection [start..end] to the enclosing sentence boundaries,
     * respecting both Arabic (؟ ! . ؛ \n) and Latin (. ! ? \n) terminators while avoiding
     * breaking common short abbreviations.
     */
    fun sentenceSpanFor(text: String, start: Int, end: Int): CharSpan {
        if (text.isEmpty()) return CharSpan(0, 0)
        val n = text.length
        val safeStart = start.coerceIn(0, n - 1)
        val safeEnd = end.coerceIn(safeStart + 1, n)

        var s = safeStart
        while (s > 0) {
            val prev = text[s - 1]
            if (isSentenceTerminator(prev) && !isAbbreviationDot(text, s - 1)) {
                break
            }
            s--
        }
        while (s < safeStart && text[s].isWhitespace()) s++

        var e = safeEnd
        while (e < n) {
            val ch = text[e]
            if (isSentenceTerminator(ch) && !isAbbreviationDot(text, e)) {
                e++
                // Include immediate closing quote/bracket if attached
                while (e < n && isClosingQuote(text[e])) e++
                break
            }
            e++
        }
        while (e > s && text[e - 1].isWhitespace()) e--
        return CharSpan(s.coerceIn(0, n), e.coerceIn(s, n))
    }

    fun normalizeSpan(text: String, start: Int, end: Int): CharSpan {
        if (text.isEmpty()) return CharSpan(0, 0)
        val s = minOf(start, end).coerceIn(0, text.length)
        val e = maxOf(start, end).coerceIn(s, text.length)
        return CharSpan(s, e)
    }

    private fun isWordChar(ch: Char): Boolean {
        if (ch.isLetterOrDigit()) return true
        val type = Character.getType(ch)
        // Include Arabic combining diacritics (harakat), non-spacing marks, tatweel, and apostrophes
        if (type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.FORMAT.toInt()
        ) return true
        return ch == '\u0640' || ch == '\'' || ch == '\u2019' || ch == '-'
    }

    private fun isSentenceTerminator(ch: Char): Boolean =
        ch == '.' || ch == '!' || ch == '?' || ch == '؟' || ch == '!' || ch == '؛' || ch == '\n'

    private fun isClosingQuote(ch: Char): Boolean =
        ch == '"' || ch == '\'' || ch == '\u201D' || ch == '\u00BB' || ch == ')' || ch == ']'

    private fun isAbbreviationDot(text: String, dotIndex: Int): Boolean {
        if (text[dotIndex] != '.') return false
        // Avoid splitting on ellipsis "..." or decimal numbers like "1.5"
        if (dotIndex > 0 && dotIndex + 1 < text.length &&
            text[dotIndex - 1].isDigit() && text[dotIndex + 1].isDigit()
        ) return true
        if (dotIndex + 1 < text.length && text[dotIndex + 1] == '.') return true
        if (dotIndex > 0 && text[dotIndex - 1] == '.') return true
        return false
    }
}
