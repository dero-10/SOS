package com.sos.studentonstudy.data.remote

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Decodes sample rows shaped like the real PostgREST responses of the Supabase project. */
class SocialDtosTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test fun `helper profile row decodes with skills and last seen`() {
        val dto = json.decodeFromString<HelperProfileDto>(
            """{"id":"c38c29e6-daad-4252-8f65-cda1cee9286e","name":"Chris","major":"Product Design",
            "university":"Universitas Pelita Harapan","linkedin_url":"https://www.linkedin.com",
            "skills":["Design","UI/UX"],"portfolio":"PortfolioChris.com","last_seen_at":"2099-01-01T00:00:00+00:00"}"""
        )
        assertEquals("Chris", dto.name)
        assertEquals(listOf("Design", "UI/UX"), dto.skills)
        assertEquals(4_070_908_800_000L, dto.lastSeenAt.toEpochMilliseconds())
    }

    @Test fun `helper stats accept whole-number ratings and counts`() {
        val dto = json.decodeFromString<HelperStatsDto>(
            """{"helper_id":"0f066908-f4da-427f-aec2-5ed0740beeda","rating":5,"reviews":1,"helps":1,"requests":1}"""
        )
        assertEquals(5.0, dto.rating, 0.0)
        assertEquals(1L, dto.helps)
    }

    @Test fun `review row decodes title and tags`() {
        val dto = json.decodeFromString<ReviewDto>(
            """{"helper_id":"c38c29e6","stars":5,"title":"Modern Landing Page Design",
            "tags":["Design","UI/UX"],"created_at":"2026-11-17T00:43:30.472252+00:00"}"""
        )
        assertEquals("Modern Landing Page Design", dto.title)
        assertEquals(2, dto.tags.size)
    }

    @Test fun `reply row decodes with its embedded author`() {
        val dto = json.decodeFromString<ReplyDto>(
            """{"id":1,"request_id":1,"author_id":"c38c29e6","message":"Hi","link":null,
            "created_at":"2026-11-18T19:53:30.472252+00:00",
            "author":{"id":"c38c29e6","name":"Chris","email":"chris@seed.sos.invalid","major":"x","university":"y","linkedin_url":""}}"""
        )
        assertEquals("Chris", dto.author?.name)
        assertNull(dto.link)
    }

    @Test fun `message row decodes with and without a request link`() {
        val plain = json.decodeFromString<MessageDto>(
            """{"id":7,"sender_id":"a","receiver_id":"b","text":"hello","attachment_name":null,"request_id":null,
            "created_at":"2026-11-19T00:00:00+00:00"}"""
        )
        val request = json.decodeFromString<MessageDto>(
            """{"id":8,"sender_id":"a","receiver_id":"b","text":"req","request_id":12,"created_at":"2026-11-19T00:00:01Z"}"""
        )
        assertNull(plain.requestId)
        assertEquals(12L, request.requestId)
    }
}
