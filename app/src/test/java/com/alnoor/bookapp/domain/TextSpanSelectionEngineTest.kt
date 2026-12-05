package com.alnoor.bookapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class TextSpanSelectionEngineTest {

    @Test
    fun wordSpanAt_handlesArabicWithDiacritics() {
        val text = "إِنَّ سِيرَةَ رَسُولِ اللهِ نُورٌ مُبِينٌ."
        val idx = text.indexOf("سِيرَةَ") + 2
        val span = TextSpanSelectionEngine.wordSpanAt(text, idx)
        assertEquals("سِيرَةَ", text.substring(span.start, span.end))
    }

    @Test
    fun wordSnappedRange_worksForwardAndBackward() {
        val text = "The calm reader invites deep reflection every day."
        val calmIdx = text.indexOf("calm") + 1
        val deepIdx = text.indexOf("deep") + 2
        val fwd = TextSpanSelectionEngine.wordSnappedRange(text, calmIdx, deepIdx)
        val bwd = TextSpanSelectionEngine.wordSnappedRange(text, deepIdx, calmIdx)
        assertEquals("calm reader invites deep", text.substring(fwd.start, fwd.end))
        assertEquals(fwd, bwd)
    }

    @Test
    fun sentenceSpanFor_expandsArabicAndLatinSentencesCleanly() {
        val arabic = "الجملة الأولى هنا. وهذه جملة ثانية للتأمل؟ ثم جملة ثالثة!"
        val mid = arabic.indexOf("ثانية")
        val arSent = TextSpanSelectionEngine.sentenceSpanFor(arabic, mid, mid + 3)
        assertEquals("وهذه جملة ثانية للتأمل؟", arabic.substring(arSent.start, arSent.end))

        val turkish = "İlk cümle 1.5 saat sürdü. İkinci cümle burada bitiyor! Üçüncü cümle."
        val trMid = turkish.indexOf("saat")
        val trSent = TextSpanSelectionEngine.sentenceSpanFor(turkish, trMid, trMid + 2)
        assertEquals("İlk cümle 1.5 saat sürdü.", turkish.substring(trSent.start, trSent.end))
    }
}
