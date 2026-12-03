package com.sos.studentonstudy.ui.request

/**
 * Keeps requests about study help: finds words that do not belong on SOS (cheating services,
 * gambling, adult content, insults). The same list is checked again by the
 * `requests_content_check` trigger in `supabase/schema.sql`, so it can't be skipped by calling
 * the API directly. Keep both lists the same.
 */
object ContentFilter {
    val blockedWords = listOf(
        // Cheating: someone else sits the exam or writes the thesis.
        "joki", "bocoran soal", "kunci jawaban ujian", "gantikan ujian", "kerjakan ujian",
        // Gambling.
        "judi", "slot gacor", "togel", "taruhan", "casino",
        // Drugs and adult content. Words that also appear in coursework (like "sex" in biology) are left out.
        "narkoba", "sabu", "bokep", "porn",
        // Insults.
        "bangsat", "kontol", "memek", "fuck", "shit"
    )

    private val patterns = blockedWords.map { word ->
        // Whole words only, so "judi" is caught but "judicial" is not.
        word to Regex("(?<![\\p{L}\\p{N}])" + Regex.escape(word) + "(?![\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
    }

    /** Returns the first blocked word found in [text], or null when the text is fine. */
    fun findBlockedWord(text: String): String? =
        patterns.firstOrNull { (_, pattern) -> pattern.containsMatchIn(text) }?.first
}
