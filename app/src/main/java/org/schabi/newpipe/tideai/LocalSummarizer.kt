/*
 * SPDX-FileCopyrightText: 2026 TidePipe contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 *
 * On-device, offline text tools for TidePipe AI.
 *
 * These are deliberately dependency-free, deterministic algorithms (pure
 * Kotlin, no network, no model downloads, no ML libraries): an extractive
 * summarizer (sentence scoring by word frequency) and a keyword extractor.
 * They are NOT a generative LLM and are never presented as one; see
 * docs/AI.md for the honest scope.
 */

package org.schabi.newpipe.tideai

object LocalSummarizer {

    private val stopwords = setOf(
        "the", "a", "an", "and", "or", "but", "if", "then", "else", "when",
        "at", "by", "for", "with", "about", "against", "between", "into",
        "through", "during", "before", "after", "above", "below", "to", "from",
        "up", "down", "in", "out", "on", "off", "over", "under", "again",
        "further", "once", "here", "there", "all", "any", "both", "each",
        "few", "more", "most", "other", "some", "such", "no", "nor", "not",
        "only", "own", "same", "so", "than", "too", "very", "can", "will",
        "just", "is", "are", "was", "were", "be", "been", "being", "have",
        "has", "had", "having", "do", "does", "did", "doing", "would",
        "should", "could", "ought", "i", "you", "he", "she", "it", "we",
        "they", "them", "his", "her", "its", "our", "their", "this", "that",
        "these", "those", "am", "as", "of", "https", "http", "www", "com"
    )

    private val urlRegex = Regex("""https?://\S+|www\.\S+""")
    private val wordRegex = Regex("""[a-zA-Z][a-zA-Z0-9'-]{2,}""")
    private val sentenceSplitRegex = Regex("""(?<=[.!?])\s+""")

    /** Cleans text for analysis: strips URLs and collapses whitespace. */
    fun clean(text: String): String =
        urlRegex.replace(text, " ").replace(Regex("""\s+"""), " ").trim()

    /**
     * Extractive summary: returns up to [maxSentences] sentences from [text]
     * with the highest frequency-based score, in their original order.
     * Returns the cleaned text unchanged if it is short.
     */
    fun summarize(text: String, maxSentences: Int = 5): String {
        val cleaned = clean(text)
        if (cleaned.isEmpty()) return ""
        val sentences = cleaned.split(sentenceSplitRegex)
            .map { it.trim() }
            .filter { it.length > 20 }
        if (sentences.size <= maxSentences) return cleaned

        val frequencies = wordFrequencies(cleaned)
        val scored = sentences.mapIndexed { index, sentence ->
            val words = wordRegex.findAll(sentence.lowercase()).map { it.value }.toList()
            val score = if (words.isEmpty()) {
                0.0
            } else {
                words.sumOf { frequencies[it] ?: 0 } / words.size.toDouble()
            }
            // Small bonus for early sentences (often topic sentences).
            index to (score * (1.0 + 1.0 / (index + 1)))
        }
        val chosenIndexes = scored
            .sortedByDescending { it.second }
            .take(maxSentences)
            .map { it.first }
            .sorted()
        return chosenIndexes.joinToString(" ") { sentences[it] }
    }

    /** Most frequent content words of [text], lower-cased, best first. */
    fun keywords(text: String, maxKeywords: Int = 12): List<String> =
        wordFrequencies(clean(text))
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }
                .thenBy { it.key })
            .take(maxKeywords)
            .map { it.key }

    private fun wordFrequencies(text: String): Map<String, Int> =
        wordRegex.findAll(text.lowercase())
            .map { it.value.trim('\'', '-') }
            .filter { it.length >= 4 && it !in stopwords }
            .groupingBy { it }
            .eachCount()
}
