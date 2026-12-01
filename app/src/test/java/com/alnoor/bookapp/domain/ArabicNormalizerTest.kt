package com.alnoor.bookapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArabicNormalizerTest {

    @Test
    fun normalizeForSearch_stripsDiacriticsAndUnifiesAlefAndTehMarbuta() {
        val vocalized = "سِيرَةُ الْمُصْطَفَى ﷺ الأَمِينِ والحمد لله رب العالمين"
        val normalized = ArabicNormalizer.normalizeForSearch(vocalized)
        assertTrue(normalized.contains("سيره"))
        assertTrue(normalized.contains("المصطفي"))
        assertTrue(normalized.contains("الامين"))
        assertTrue(normalized.contains("صلي الله عليه وسلم"))
        assertTrue(normalized.contains("والحمد الله"))
        assertTrue(!normalized.contains("االله"))
    }

    @Test
    fun buildFtsQuery_createsSafePrefixExpression() {
        assertEquals("النور* الخالد*", ArabicNormalizer.buildFtsQuery("النور الخالد"))
        assertEquals("سيره* الامين*", ArabicNormalizer.buildFtsQuery("سِيرَة الأمين!!"))
        assertNull(ArabicNormalizer.buildFtsQuery("   ...   "))
    }

    @Test
    fun findMatchRanges_mapsBackToVocalizedOriginalIndices() {
        val vocalized = "إِنَّ الصِّدْقَ يَهْدِي إِلَى الْبِرِّ"
        val ranges = ArabicNormalizer.findMatchRanges(vocalized, "الصدق")
        assertEquals(1, ranges.size)
        val matched = vocalized.substring(ranges.first().first, ranges.first().last + 1)
        assertEquals("الصِّدْقَ", matched)
    }
}
