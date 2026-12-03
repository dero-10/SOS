package com.sos.studentonstudy.ui.request

import com.sos.studentonstudy.data.local.RequestEntity
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.RequestWithMeta
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which answer-flow actions the request detail offers at each step. */
class RequestDetailUiStateTest {
    private fun state(
        isOwn: Boolean,
        status: String = RequestStatus.OPEN,
        helperId: Long? = null,
        assignedToMe: Boolean = false
    ) = RequestDetailUiState(
        item = RequestWithMeta(
            RequestEntity(
                id = 1, userId = 1, title = "Help with calculus", details = "Integrals by parts", tags = "Math",
                estimatedTime = 0, deadline = 0, budget = 50_000, helperId = helperId, status = status, assignedToMe = assignedToMe
            ),
            authorName = "Ana",
            replyCount = 2
        ),
        isOwn = isOwn,
        loading = false
    )

    @Test fun `author of an open request can accept a helper and edit`() {
        val s = state(isOwn = true)
        assertTrue(s.canAccept)
        assertTrue(s.canEdit)
        assertFalse(s.canReply)
    }

    @Test fun `once a helper is accepted the author can no longer accept or edit`() {
        val s = state(isOwn = true, status = RequestStatus.IN_PROGRESS, helperId = 7)
        assertFalse(s.canAccept)
        assertFalse(s.canEdit)
    }

    @Test fun `other students can reply only while the request is open`() {
        assertTrue(state(isOwn = false).canReply)
        assertFalse(state(isOwn = false, status = RequestStatus.DONE).canReply)
    }

    @Test fun `the assigned helper answers through To Do, not the reply bar`() {
        val s = state(isOwn = false, status = RequestStatus.IN_PROGRESS, assignedToMe = true)
        assertTrue(s.isAssignedToMe)
        assertFalse(s.canReply)
        assertFalse(s.canAccept)
    }
}
