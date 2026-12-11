package org.schabi.newpipe.tideai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalSummarizerTest {

    @Test
    fun shortTextIsReturnedCleaned() {
        val input = "  Hello   world.  See https://example.com/x for details. "
        assertEquals("Hello world. See for details.", LocalSummarizer.summarize(input))
    }

    @Test
    fun emptyTextSummarizesToEmpty() {
        assertEquals("", LocalSummarizer.summarize("   "))
        assertEquals(emptyList<String>(), LocalSummarizer.keywords("   "))
    }

    @Test
    fun summaryPicksFrequentSentencesAndStripsUrls() {
        val text = buildString {
            repeat(6) { i ->
                append("Cats sleep in warm sunny spots every day number $i. ")
                append("Dogs bark loudly at passing bicycles near the park gate. ")
                append("Quantum computers use qubits for parallel calculations. ")
            }
            append("Visit https://example.com/cats for more.")
        }
        val summary = LocalSummarizer.summarize(text, maxSentences = 3)
        assertTrue(summary.isNotBlank())
        assertTrue("URLs must be stripped", !summary.contains("example.com"))
        assertTrue(
            "summary should favor the repeated cat/dog sentences",
            summary.contains("Cats sleep") || summary.contains("Dogs bark")
        )
    }

    @Test
    fun keywordsExcludeStopwordsAndShortWords() {
        val keywords = LocalSummarizer.keywords(
            "The ocean ocean ocean waves waves and the deep sea floor"
        )
        assertEquals(listOf("ocean", "waves"), keywords.take(2))
        assertTrue(keywords.none { it == "the" || it == "and" })
    }
}
