package com.sos.studentonstudy.data.repository

import com.sos.studentonstudy.data.remote.HelperFlagUpdateDto
import com.sos.studentonstudy.data.remote.ProfileDto
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** "Who are you?" → Mentor/Teacher must turn the account into a helper on Supabase. */
class RolesTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test fun `mentor and teacher are helper roles, student is not`() {
        assertTrue(isHelperRole(ROLE_MENTOR))
        assertTrue(isHelperRole(ROLE_TEACHER))
        assertFalse(isHelperRole(ROLE_STUDENT))
        assertFalse(isHelperRole(""))
    }

    @Test fun `helper flag is sent as is_helper`() {
        assertEquals("""{"is_helper":true}""", json.encodeToString(HelperFlagUpdateDto(isHelperRole(ROLE_TEACHER))))
    }

    @Test fun `profile row decodes is_helper and skills`() {
        val dto = json.decodeFromString<ProfileDto>(
            """{"id":"c38c29e6","name":"Chris","email":"chris@sos.com","balance":250000,
            "is_helper":true,"skills":["UI/UX","Figma"]}"""
        )
        assertTrue(dto.isHelper)
        assertEquals(listOf("UI/UX", "Figma"), dto.skills)
    }

    @Test fun `profile row without helper columns defaults to a student`() {
        val dto = json.decodeFromString<ProfileDto>("""{"id":"c38c29e6","name":"Ana","email":"ana@sos.com"}""")
        assertFalse(dto.isHelper)
        assertTrue(dto.skills.isEmpty())
    }
}
