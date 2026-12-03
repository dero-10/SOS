package com.sos.studentonstudy.ui.profile

import com.sos.studentonstudy.data.local.AnswerStatus
import com.sos.studentonstudy.testutil.answer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReputationTest {
    @Test fun `no answers gives an empty reputation`() {
        assertEquals(Reputation(), reputationOf(emptyList()))
    }

    @Test fun `counts answers, averages ratings and adds up accepted budgets`() {
        val answers = listOf(
            answer(1, status = AnswerStatus.ACCEPTED).copy(rating = 5, requestBudget = 50_000),
            answer(2, status = AnswerStatus.ACCEPTED).copy(rating = 4, requestBudget = 20_000),
            answer(3, status = AnswerStatus.SUBMITTED),
            answer(4, status = AnswerStatus.REVISION)
        )

        val reputation = reputationOf(answers)

        assertEquals(4, reputation.questionsAnswered)
        assertEquals(4.5, reputation.rating!!, 0.001)
        assertEquals(70_000L, reputation.totalEarnings)
        assertEquals(50, reputation.successRate)
    }

    @Test fun `answers that were never accepted have no rating and earn nothing`() {
        val reputation = reputationOf(listOf(answer(1), answer(2, status = AnswerStatus.REVISION)))

        assertNull(reputation.rating)
        assertEquals(0L, reputation.totalEarnings)
        assertEquals(0, reputation.successRate)
    }
}
