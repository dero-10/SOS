package com.sos.studentonstudy.ui.request

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.ReplyWithAuthor
import com.sos.studentonstudy.data.local.RequestStatus
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.data.repository.FlowResult
import com.sos.studentonstudy.data.repository.ReplyRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import com.sos.studentonstudy.ui.formatIdr
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private data class ReplyDraft(val text: String = "", val attachmentName: String? = null)

/** Everything the answer flow keeps between recompositions: drafts, open dialogs and the snackbar text. */
data class AnswerFlowState(
    /** Reply whose author the user is about to accept ("Accept Help" confirm dialog). */
    val acceptTarget: ReplyWithAuthor? = null,
    /** Helper side: the answer being written under To Do. */
    val answerText: String = "",
    val answerLink: String = "",
    val answerError: String? = null,
    /** Author side: non-null while the "Revise" dialog is open; the note for the helper. */
    val reviseNote: String? = null,
    val confirmVerify: Boolean = false,
    /** Author side, after verifying: 0 until a star is picked. */
    val stars: Int = 0,
    val ratingComment: String = "",
    val busy: Boolean = false,
    val message: String? = null
)

data class RequestDetailUiState(
    val item: RequestWithMeta? = null,
    /** True when the logged-in user wrote the request; own requests get the teal header and no reply bar. */
    val isOwn: Boolean = false,
    val replies: List<ReplyWithAuthor> = emptyList(),
    val replyText: String = "",
    val replyAttachment: String? = null,
    val loading: Boolean = true,
    val flow: AnswerFlowState = AnswerFlowState()
) {
    val canSend: Boolean get() = replyText.isNotBlank()
    private val status: String get() = item?.request?.status ?: RequestStatus.OPEN

    /** The logged-in user is the helper working on this request (History → To Do). */
    val isAssignedToMe: Boolean get() = item?.request?.assignedToMe == true

    /** Only open public requests take new replies, and the helper doing the work answers through To Do instead. */
    val canReply: Boolean get() = !isOwn && !isAssignedToMe && status == RequestStatus.OPEN

    /** Editing stops once a helper is on it. */
    val canEdit: Boolean get() = isOwn && status == RequestStatus.OPEN && item?.request?.helperId == null

    /** "Accept Help" shows on helper replies while the author has not picked anyone yet. */
    val canAccept: Boolean get() = canEdit
}

@HiltViewModel
class RequestDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val requests: RequestRepository,
    private val replies: ReplyRepository
) : ViewModel() {
    private val requestId: Long = savedStateHandle.get<Long>(REQUEST_ID_ARG) ?: -1L
    private val draft = MutableStateFlow(ReplyDraft())
    private val flow = MutableStateFlow(AnswerFlowState())

    val uiState: StateFlow<RequestDetailUiState> = combine(
        requests.observe(requestId),
        replies.replies(requestId),
        draft,
        flow
    ) { item, replyList, draft, flow ->
        RequestDetailUiState(
            item = item,
            isOwn = item != null && item.request.userId == requests.currentUserId,
            replies = replyList,
            replyText = draft.text,
            replyAttachment = draft.attachmentName,
            loading = false,
            flow = flow
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RequestDetailUiState())

    fun onReplyChange(value: String) = draft.update { it.copy(text = value.take(REPLY_MAX)) }
    fun onAttachmentChange(name: String?) = draft.update { it.copy(attachmentName = name) }

    fun postReply() {
        val current = draft.value
        if (current.text.isBlank()) return
        draft.value = ReplyDraft()
        viewModelScope.launch { replies.post(requestId, current.text, current.attachmentName) }
    }

    // --- Accept Help ---------------------------------------------------------------------------

    fun askAccept(reply: ReplyWithAuthor) = flow.update { it.copy(acceptTarget = reply) }
    fun dismissAccept() = flow.update { it.copy(acceptTarget = null) }

    fun confirmAccept() {
        val target = flow.value.acceptTarget ?: return
        val helperId = target.helperId ?: return
        step({ copy(acceptTarget = null) }) {
            when (requests.acceptHelp(requestId, helperId)) {
                FlowResult.Ok -> "${target.authorName} is now working on your request"
                FlowResult.AlreadyTaken -> "You already accepted a helper for this request"
                else -> null
            }
        }
    }

    // --- Helper: Submit Answer -----------------------------------------------------------------

    fun onAnswerChange(value: String) = flow.update { it.copy(answerText = value.take(ANSWER_MAX), answerError = null) }
    fun onAnswerLinkChange(value: String) = flow.update { it.copy(answerLink = value.take(LINK_MAX)) }

    fun submitAnswer() {
        val current = flow.value
        if (current.answerText.isBlank()) {
            flow.update { it.copy(answerError = "Write your answer first") }
            return
        }
        step({ this }) {
            when (requests.submitAnswer(requestId, current.answerText, current.answerLink.ifBlank { null })) {
                FlowResult.Ok -> {
                    flow.update { it.copy(answerText = "", answerLink = "") }
                    "Answer sent. The student will verify it"
                }
                FlowResult.EmptyAnswer -> "Write your answer first"
                else -> null
            }
        }
    }

    // --- Author: Verify / Revise ---------------------------------------------------------------

    fun askVerify() = flow.update { it.copy(confirmVerify = true) }
    fun dismissVerify() = flow.update { it.copy(confirmVerify = false) }

    fun confirmVerify() {
        val budget = uiState.value.item?.request?.budget ?: 0L
        step({ copy(confirmVerify = false) }) {
            when (requests.reviewAnswer(requestId, accept = true, note = "")) {
                FlowResult.Ok -> if (budget > 0) "Verified. ${formatIdr(budget)} was paid to the helper" else "Verified"
                FlowResult.InsufficientBalance -> "Your balance is too low to pay ${formatIdr(budget)}. Buy credits first"
                else -> null
            }
        }
    }

    fun openRevise() = flow.update { it.copy(reviseNote = "") }
    fun dismissRevise() = flow.update { it.copy(reviseNote = null) }
    fun onReviseNoteChange(value: String) = flow.update { it.copy(reviseNote = value.take(ANSWER_MAX)) }

    fun confirmRevise() {
        val note = flow.value.reviseNote ?: return
        step({ copy(reviseNote = null) }) {
            when (requests.reviewAnswer(requestId, accept = false, note = note)) {
                FlowResult.Revised -> "Sent back to the helper for revision"
                else -> null
            }
        }
    }

    // --- Author: rate the helper ---------------------------------------------------------------

    fun onStarsChange(stars: Int) = flow.update { it.copy(stars = stars.coerceIn(1, 5)) }
    fun onRatingCommentChange(value: String) = flow.update { it.copy(ratingComment = value.take(REPLY_MAX)) }

    fun submitRating() {
        val current = flow.value
        if (current.stars == 0) {
            flow.update { it.copy(message = "Pick 1 to 5 stars") }
            return
        }
        step({ this }) {
            when (requests.rateHelper(requestId, current.stars, current.ratingComment)) {
                FlowResult.Ok -> "Thanks for rating your helper"
                else -> null
            }
        }
    }

    fun messageShown() = flow.update { it.copy(message = null) }

    /**
     * Runs one answer-flow step: [close] tidies the dialog state at once, then [block] returns the
     * snackbar text (null means a generic failure message).
     */
    private fun step(close: AnswerFlowState.() -> AnswerFlowState, block: suspend () -> String?) {
        if (flow.value.busy) return
        flow.update { it.close().copy(busy = true) }
        viewModelScope.launch {
            val text = runCatching { block() }.getOrNull() ?: FAILED
            flow.update { it.copy(busy = false, message = text) }
        }
    }

    companion object {
        const val REQUEST_ID_ARG = "requestId"
        private const val REPLY_MAX = 300
        private const val ANSWER_MAX = 2000
        private const val LINK_MAX = 200
        private const val FAILED = "Something went wrong. Check your connection and try again"
    }
}
