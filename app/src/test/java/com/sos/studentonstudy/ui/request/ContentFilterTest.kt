package com.sos.studentonstudy.ui.request

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Unit test untuk fungsi murni ContentFilter.findBlockedWord (penyaring isi request). */
class ContentFilterTest {

    @Test fun `normal study request passes`() {
        assertNull(ContentFilter.findBlockedWord("Help me understand Hilt dependency injection"))
        assertNull(ContentFilter.findBlockedWord("Tolong jelaskan integral parsial untuk kuis kalkulus"))
    }

    @Test fun `blocked word is found regardless of letter case`() {
        assertEquals("joki", ContentFilter.findBlockedWord("Cari JOKI tugas akhir"))
        assertEquals("judi", ContentFilter.findBlockedWord("Main Judi online"))
    }

    @Test fun `blocked phrase with several words is found`() {
        assertEquals("kerjakan ujian", ContentFilter.findBlockedWord("Tolong kerjakan ujian saya besok"))
    }

    @Test fun `blocked word next to punctuation is found`() {
        assertEquals("togel", ContentFilter.findBlockedWord("angka togel, hari ini?"))
    }

    @Test fun `word that only contains a blocked word passes`() {
        // "judi" ada di dalam "judicial", tetapi bukan kata utuh.
        assertNull(ContentFilter.findBlockedWord("Summarize the judicial review chapter"))
    }

    @Test fun `empty text passes`() {
        assertNull(ContentFilter.findBlockedWord(""))
    }
}
