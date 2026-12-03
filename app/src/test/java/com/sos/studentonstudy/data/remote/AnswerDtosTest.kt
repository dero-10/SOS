package com.sos.studentonstudy.data.remote

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerDtosTest {
    /** Like supabase-kt, a plain Json leaves out fields that still have their default value. */
    @Test fun `resubmitting sends the status to the server`() {
        val json = Json.encodeToString(AnswerResubmitDto("New answer text", null, "submitted"))
        assertTrue(json, json.contains("\"status\":\"submitted\""))
    }
}
