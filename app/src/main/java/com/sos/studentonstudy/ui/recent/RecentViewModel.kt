package com.sos.studentonstudy.ui.recent

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.repository.HelperRepository
import com.sos.studentonstudy.data.repository.ReplyRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** A request the user posted (or sent privately to a helper), as shown under History → My Requests. */
data class HistoryRequest(
    val requestId: Long,
    val title: String,
    val answers: Int,
    /** Helper name when the request was sent privately; null for public requests. */
    val sentTo: String?,
    val createdAt: Long,
    /** "2 hours ago" style label, computed against the injected clock. */
    val timeAgo: String,
    /** Answer-flow step (see RequestStatus); "open" shows the Figma Answered / Floating pill. */
    val status: String = RequestStatus.OPEN
) {
    /** "Answered" once anyone replied, "Floating" while it still waits for an answer. */
    val answered: Boolean get() = answers > 0
}

/** A request the user is helping with, as shown under History → To Do. */
data class HistoryTodo(
    val requestId: Long,
    val title: String,
    val authorName: String,
    val budget: Long,
    val status: String,
    val timeAgo: String
)

/** A reply the user wrote, as shown under History → My Answers. */
data class HistoryAnswer(
    val replyId: Long,
    val requestId: Long,
    val requestTitle: String,
    val createdAt: Long,
    val timeAgo: String
)

data class RecentUiState(
    val myRequests: List<HistoryRequest> = emptyList(),
    val myAnswers: List<HistoryAnswer> = emptyList(),
    val todo: List<HistoryTodo> = emptyList(),
    val loading: Boolean = true
)

/** History tab: the user's own requests, their answers and (for Mentors/Teachers) the To Do list, from Room. */
@HiltViewModel
class RecentViewModel(
    requests: RequestRepository,
    replies: ReplyRepository,
    helpers: HelperRepository,
    /** Current time in millis; tests pass their own to pin "now". */
    private val now: () -> Long
) : ViewModel() {
    @Inject constructor(requests: RequestRepository, replies: ReplyRepository, helpers: HelperRepository) :
        this(requests, replies, helpers, System::currentTimeMillis)

    val uiState: StateFlow<RecentUiState> = combine(
        requests.myRequests,
        replies.myReplies,
        helpers.helpers,
        requests.assignedToMe
    ) { mine, myReplies, helperList, assigned ->
        val helperNames = helperList.associate { it.id to it.name }
        val nowMillis = now()
        RecentUiState(
            myRequests = mine
                .sortedByDescending { it.request.createdAt }
                .map { item ->
                    val request = item.request
                    HistoryRequest(
                        requestId = request.id,
                        title = request.title,
                        answers = item.replyCount,
                        sentTo = request.helperId?.let { helperNames[it] ?: "a helper" },
                        createdAt = request.createdAt,
                        timeAgo = formatRelativeTime(request.createdAt, nowMillis),
                        status = request.status
                    )
                },
            // Work still to do first, then finished ones.
            todo = assigned
                .sortedWith(compareBy({ it.request.status == RequestStatus.DONE }, { -it.request.createdAt }))
                .map {
                    HistoryTodo(
                        it.request.id, it.request.title, it.authorName, it.request.budget, it.request.status,
                        formatRelativeTime(it.request.createdAt, nowMillis)
                    )
                },
            myAnswers = myReplies
                .sortedByDescending { it.createdAt }
                .map { HistoryAnswer(it.replyId, it.requestId, it.requestTitle, it.createdAt, formatRelativeTime(it.createdAt, nowMillis)) },
            loading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecentUiState())
}

private const val MINUTE_MILLIS = 60 * 1000L
private const val HOUR_MILLIS = 60 * MINUTE_MILLIS
private const val DAY_MILLIS = 24 * HOUR_MILLIS
private const val WEEK_MILLIS = 7 * DAY_MILLIS

/** Long relative time from the History Figma: "Just now", "5 minutes ago", "2 hours ago", "1 day ago", "3 weeks ago". */
internal fun formatRelativeTime(millis: Long, now: Long): String {
    val diff = (now - millis).coerceAtLeast(0)
    fun unit(count: Long, name: String) = if (count == 1L) "1 $name ago" else "$count ${name}s ago"
    return when {
        diff < MINUTE_MILLIS -> "Just now"
        diff < HOUR_MILLIS -> unit(diff / MINUTE_MILLIS, "minute")
        diff < DAY_MILLIS -> unit(diff / HOUR_MILLIS, "hour")
        diff < WEEK_MILLIS -> unit(diff / DAY_MILLIS, "day")
        else -> unit(diff / WEEK_MILLIS, "week")
    }
}
