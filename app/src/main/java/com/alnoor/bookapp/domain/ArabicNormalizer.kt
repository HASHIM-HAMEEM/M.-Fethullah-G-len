package com.alnoor.bookapp.domain

/**
 * Deterministic Arabic text normalizer & highlight locator.
 *
 * Matches the build-time Python normalization pipeline 1:1 so offline FTS5
 * searches work regardless of harakat (tashkeel), tatweel, hamza forms, or
 * teh marbuta / alef maksura variations.
 */
object ArabicNormalizer {

    private fun isDiacriticOrTatweel(ch: Char): Boolean {
        val code = ch.code
        return (code in 0x0610..0x061A) ||
            (code in 0x064B..0x065F) ||
            code == 0x0670 ||
            (code in 0x06D6..0x06DC) ||
            (code in 0x06DF..0x06E4) ||
            code == 0x06E7 ||
            code == 0x06E8 ||
            (code in 0x06EA..0x06ED) ||
            code == 0x0640
    }

    private fun normalizeChar(ch: Char): Char = when (ch) {
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ة' -> 'ه'
        'ى' -> 'ي'
        'ؤ' -> 'و'
        'ئ' -> 'ي'
        else -> ch.lowercaseChar()
    }

    private fun isSearchableChar(ch: Char): Boolean {
        return ch.isLetterOrDigit() || ch.code in 0x0600..0x06FF
    }

    fun normalizeForSearch(raw: String): String {
        val expanded = raw
            .replace("ﷺ", " صلى الله عليه وسلم ")
            .replace("ﷻ", " جل جلاله ")
            .replace("اللّٰه", "الله")
            .replace(Regex("(?<![\\u0621-\\u064A])لله"), "الله")

        val out = StringBuilder(expanded.length)
        var lastWasSpace = true
        for (ch in expanded) {
            if (isDiacriticOrTatweel(ch)) continue
            val norm = normalizeChar(ch)
            if (isSearchableChar(norm)) {
                out.append(norm)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                out.append(' ')
                lastWasSpace = true
            }
        }
        return out.toString().trim()
    }

    /**
     * Converts a raw user search query into a safe SQLite FTS5 MATCH expression.
     * Supports multi-word prefix matching (e.g., "سيره المصط" -> "سيره* المصط*").
     */
    fun buildFtsQuery(rawQuery: String): String? {
        val normalized = normalizeForSearch(rawQuery)
        if (normalized.isEmpty()) return null
        val tokens = normalized.split(' ').filter { it.isNotBlank() }.take(8)
        if (tokens.isEmpty()) return null
        return tokens.joinToString(" ") { token ->
            val safe = token.replace("\"", "")
            if (safe.length >= 2) "$safe*" else safe
        }
    }

    /**
     * Maps normalized query terms back to exact character ranges in the original
     * (potentially vocalized) Arabic text for crisp UI highlighting.
     */
    fun findMatchRanges(originalText: String, rawQuery: String): List<IntRange> {
        val terms = normalizeForSearch(rawQuery)
            .split(' ')
            .filter { it.length >= 2 }
            .distinct()
        if (terms.isEmpty() || originalText.isEmpty()) return emptyList()

        // Build normalized text while tracking each normalized character's original index
        val normChars = StringBuilder(originalText.length)
        val indexMap = IntArray(originalText.length)
        var normLen = 0

        for (i in originalText.indices) {
            val ch = originalText[i]
            if (isDiacriticOrTatweel(ch)) continue
            val norm = normalizeChar(ch)
            normChars.append(norm)
            indexMap[normLen] = i
            normLen++
        }

        val normalizedText = normChars.toString()
        val ranges = mutableListOf<IntRange>()

        for (term in terms) {
            var searchFrom = 0
            while (searchFrom < normalizedText.length) {
                val found = normalizedText.indexOf(term, searchFrom)
                if (found < 0) break
                val startOrig = indexMap[found]
                var endOrig = indexMap[found + term.length - 1]
                // Include any trailing diacritics attached to the final matched letter
                while (endOrig + 1 < originalText.length && isDiacriticOrTatweel(originalText[endOrig + 1])) {
                    endOrig++
                }
                ranges.add(startOrig..endOrig)
                searchFrom = found + term.length
            }
        }

        if (ranges.size <= 1) return ranges
        ranges.sortBy { it.first }
        val merged = mutableListOf<IntRange>()
        for (r in ranges) {
            val prev = merged.lastOrNull()
            if (prev != null && r.first <= prev.last + 1) {
                merged[merged.lastIndex] = prev.first..maxOf(prev.last, r.last)
            } else {
                merged.add(r)
            }
        }
        return merged
    }
}
