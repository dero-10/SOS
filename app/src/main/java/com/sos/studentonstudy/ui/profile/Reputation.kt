package com.sos.studentonstudy.ui.profile

import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.AnswerStatus

/** The "Reputation" numbers from the Figma user flow, for answers the user wrote as a helper. */
data class Reputation(
    val questionsAnswered: Int = 0,
    /** Average stars of the accepted answers, or null when none was rated yet. */
    val rating: Double? = null,
    val totalEarnings: Long = 0,
    /** Accepted answers as a percentage of all answers sent (0–100). */
    val successRate: Int = 0
)

/** Works out the reputation from the user's own answers (a plain function, so it is easy to test). */
internal fun reputationOf(answers: List<AnswerEntity>): Reputation {
    if (answers.isEmpty()) return Reputation()
    val accepted = answers.filter { it.status == AnswerStatus.ACCEPTED }
    val ratings = accepted.mapNotNull { it.rating }
    return Reputation(
        questionsAnswered = answers.size,
        rating = if (ratings.isEmpty()) null else ratings.average(),
        // The helper receives the whole budget of a request whose answer is accepted.
        totalEarnings = accepted.sumOf { it.requestBudget },
        successRate = accepted.size * 100 / answers.size
    )
}
