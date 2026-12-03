package com.sos.studentonstudy.ui.request

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.local.AnswerEntity
import com.sos.studentonstudy.data.local.ReplyWithAuthor
import com.sos.studentonstudy.data.local.RequestWithMeta
import com.sos.studentonstudy.data.repository.AnswerRepository
import com.sos.studentonstudy.data.repository.ReplyRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi

private data class ReplyDraft(val text: String = "", val attachmentName: String? = null)

data class RequestDetailUiState(
    val item: RequestWithMeta? = null,
    /** True when the logged-in user wrote the request; own requests get the teal header and no reply bar. */
    val isOwn: Boolean = false,
    val replies: List<ReplyWithAuthor> = emptyList(),
    val replyText: String = "",
    val replyAttachment: String? = null,
    val loading: Boolean = true,
    /** Answers to this request: all of them for the owner, only the user's own for a helper. */
    val answers: List<AnswerEntity> = emptyList(),
    val myRemoteId: String? = null,
    /** False in offline mode, where answers are not available. */
    val answersOnline: Boolean = true
) {
    val canSend: Boolean get() = replyText.isNotBlank()

    /** The answer the logged-in user wrote to someone else's request, if any. */
    val myAnswer: AnswerEntity? get() = answers.firstOrNull { it.helperRemoteId == myRemoteId }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RequestDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val requests: RequestRepository,
    private val replies: ReplyRepository,
    private val answers: AnswerRepository
) : ViewModel() {
    private val requestId: Long = savedStateHandle.get<Long>(REQUEST_ID_ARG) ?: -1L
    private val draft = MutableStateFlow(ReplyDraft())

    /** Answers are stored by the request's Supabase id, which only online requests have. */
    private val answerList = requests.observe(requestId)
        .map { it?.request?.remoteId }
        .distinctUntilChanged()
        .flatMapLatest { remoteId -> if (remoteId == null) flowOf(emptyList()) else answers.answersFor(remoteId) }

    val uiState: StateFlow<RequestDetailUiState> = combine(
        requests.observe(requestId),
        replies.replies(requestId),
        draft,
        answerList,
        answers.myRemoteId
    ) { item, replyList, draft, answerList, myRemoteId ->
        RequestDetailUiState(
            item = item,
            isOwn = item != null && item.request.userId == requests.currentUserId,
            replies = replyList,
            replyText = draft.text,
            replyAttachment = draft.attachmentName,
            loading = false,
            answers = answerList,
            myRemoteId = myRemoteId,
            answersOnline = answers.isOnline
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RequestDetailUiState())

    init {
        refreshAnswers()
    }

    /** Loads the latest answers from Supabase (also called when the screen is shown again). */
    fun refreshAnswers() {
        viewModelScope.launch {
            requests.get(requestId)?.remoteId?.let { answers.refreshForRequest(it) }
        }
    }

    fun onReplyChange(value: String) = draft.update { it.copy(text = value.take(REPLY_MAX)) }
    fun onAttachmentChange(name: String?) = draft.update { it.copy(attachmentName = name) }

    fun postReply() {
        val current = draft.value
        if (current.text.isBlank()) return
        draft.value = ReplyDraft()
        viewModelScope.launch { replies.post(requestId, current.text, current.attachmentName) }
    }

    companion object {
        const val REQUEST_ID_ARG = "requestId"
        private const val REPLY_MAX = 300
    }
}
