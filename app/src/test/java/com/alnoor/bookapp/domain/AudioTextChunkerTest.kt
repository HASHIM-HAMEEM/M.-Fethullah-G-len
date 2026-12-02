package com.alnoor.bookapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioTextChunkerTest {

    @Test
    fun chunkParagraph_preservesExactCharacterOffsetsForEveryChunk() {
        val text = "   الحمد لله رب العالمين، والصلاة والسلام على سيدنا محمد صلى الله عليه وسلم. " +
            "إن الإيمان الحق يملأ القلب نوراً وسكينة، ويدفع الإنسان إلى خدمة البشرية بالرحمة والعدل؟ " +
            "نعم! فالمؤمن كالغيث أينما وقع نفع، يزرع الأمل في النفوس، ويضيء دروب الحائرين بالحكمة والموعظة الحسنة؛ " +
            "وهكذا تتحقق رسالة الإنسان في هذا الوجود الرحيب.   "

        val chunks = AudioTextChunker.chunkParagraph(text, maxChunkChars = 110)

        assertTrue("Expected multiple chunks for long paragraph", chunks.size >= 3)
        chunks.forEach { chunk ->
            assertTrue("Chunk text must not be blank", chunk.text.isNotBlank())
            val slice = text.substring(chunk.baseCharOffset, chunk.baseCharOffset + chunk.text.length)
            assertEquals("baseCharOffset must map 1:1 back to original paragraph text", chunk.text, slice)
        }
        // Offsets must be strictly increasing and non-overlapping
        for (i in 1 until chunks.size) {
            val prevEnd = chunks[i - 1].baseCharOffset + chunks[i - 1].text.length
            assertTrue(chunks[i].baseCharOffset >= prevEnd)
        }
    }

    @Test
    fun chunkParagraph_prefersSentenceBoundariesAndNeverSplitsInsideWords() {
        val sentence1 = "هذا نص عربي طويل يصف معاني الرحمة والهداية والتأمل في آفاق الكون الفسيح."
        val sentence2 = "وهذه جملة ثانية مستقلة تأتي بعدها مباشرة لتختبر انقسام النص عند علامة الوقف المناسبة."
        val combined = "$sentence1 $sentence2"

        val chunks = AudioTextChunker.chunkParagraph(combined, maxChunkChars = 95)

        assertEquals(2, chunks.size)
        assertEquals(sentence1, chunks[0].text)
        assertEquals(0, chunks[0].baseCharOffset)
        assertEquals(sentence2, chunks[1].text)
        assertEquals(sentence1.length + 1, chunks[1].baseCharOffset)
    }

    @Test
    fun chunkParagraph_whitespaceFallbackDoesNotBreakWordsWhenNoPunctuation() {
        val text = (1..30).joinToString(" ") { "كلمة$it" }
        val chunks = AudioTextChunker.chunkParagraph(text, maxChunkChars = 90)

        assertTrue(chunks.size >= 2)
        chunks.forEach { chunk ->
            val endIdx = chunk.baseCharOffset + chunk.text.length
            // Ensure neither start nor end splits inside a word
            if (chunk.baseCharOffset > 0) {
                assertTrue(text[chunk.baseCharOffset - 1].isWhitespace())
            }
            if (endIdx < text.length) {
                assertTrue(text[endIdx].isWhitespace())
            }
            assertFalse(chunk.text.first().isWhitespace())
            assertFalse(chunk.text.last().isWhitespace())
        }
    }

    @Test
    fun chunkParagraph_blankInputReturnsEmptyList() {
        assertTrue(AudioTextChunker.chunkParagraph("").isEmpty())
        assertTrue(AudioTextChunker.chunkParagraph("   \n\t  ").isEmpty())
    }

    @Test
    fun sliceChunkFromOffset_snapsToWordStartAndPreservesAbsoluteParagraphOffsets() {
        val fullParagraph = "مقدمة قصيرة: إن الإيمان يضيء القلوب بنور الرحمة والهداية في كل زمان."
        val baseOffset = 13 // starts at "إن الإيمان..."
        val chunk = SpeechChunk(text = fullParagraph.substring(baseOffset), baseCharOffset = baseOffset)

        // Suppose speed changes mid-word inside "القلوب"
        val midWordLocal = chunk.text.indexOf("القلوب") + 3
        val sliced = AudioTextChunker.sliceChunkFromOffset(chunk, midWordLocal)

        assertTrue(sliced.text.startsWith("القلوب"))
        assertEquals(
            sliced.text,
            fullParagraph.substring(sliced.baseCharOffset, sliced.baseCharOffset + sliced.text.length),
        )
    }
}
