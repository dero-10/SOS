package com.sos.studentonstudy.ui.answer

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sos.studentonstudy.data.repository.AnswerRepository
import com.sos.studentonstudy.data.repository.RequestRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AnswerFormUiState(
    val requestTitle: String = "",
    /** The requester's note; non-null when the helper is revising an answer that was sent back. */
    val revisionNote: String? = null,
    val content: String = "",
    val attachmentName: String? = null,
    val contentError: String? = null,
    val message: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val isOnline: Boolean = true
) {
    val isRevision: Boolean get() = revisionNote != null
}

/** Checks the answer text; returns the error to show, or null when it is fine. */
internal fun validateAnswer(content: String): String? = when {
    content.isBlank() -> "Write your answer"
    content.trim().length < AnswerFormViewModel.CONTENT_MIN -> "Answer must be at least 10 characters"
    else -> null
}

/**
 * Submit Answer (Figma). Opened with a request id to answer it, or with an answer id to revise an
 * answer the requester sent back.
 */
@HiltViewModel
class AnswerFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val requests: RequestRepository,
    private val answers: AnswerRepository
) : ViewModel() {
    private val requestId: Long = savedStateHandle.get<Long>(REQUEST_ID_ARG) ?: NONE
    private val answerId: Long = savedStateHandle.get<Long>(ANSWER_ID_ARG) ?: NONE
    private var requestRemoteId: Long? = null

    private val _uiState = MutableStateFlow(AnswerFormUiState(isOnline = answers.isOnline))
    val uiState: StateFlow<AnswerFormUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (answerId != NONE) {
                val answer = answers.observe(answerId).first() ?: return@launch
                requestRemoteId = answer.requestRemoteId
                _uiState.update {
                    it.copy(
                        requestTitle = answer.requestTitle,
                        revisionNote = answer.revisionNote.orEmpty(),
                        content = answer.content,
                        attachmentName = answer.attachmentName
                    )
                }
            } else {
                val request = requests.get(requestId) ?: return@launch
                requestRemoteId = request.remoteId
                _uiState.update { it.copy(requestTitle = request.title) }
            }
        }
    }

    fun onContentChange(value: String) = _uiState.update { it.copy(content = value.take(CONTENT_MAX), contentError = null, message = null) }
    fun onAttachmentChange(name: String?) = _uiState.update { it.copy(attachmentName = name) }

    fun submit() {
        val state = _uiState.value
        if (state.saving) return
        val error = validateAnswer(state.content)
        if (error != null) {
            _uiState.update { it.copy(contentError = error) }
            return
        }
        val remoteId = requestRemoteId
        if (!answers.isOnline || remoteId == null) {
            _uiState.update { it.copy(message = "Answers need an internet connection") }
            return
        }
        _uiState.update { it.copy(saving = true, message = null) }
        viewModelScope.launch {
            val ok = if (answerId != NONE) {
                answers.resubmit(answerId, state.content, state.attachmentName)
            } else {
                answers.submit(remoteId, state.content, state.attachmentName)
            }
            _uiState.update {
                if (ok) it.copy(saving = false, saved = true)
                else it.copy(saving = false, message = "Could not send your answer. Check your connection and try again")
            }
        }
    }

    companion object {
        const val REQUEST_ID_ARG = "requestId"
        const val ANSWER_ID_ARG = "answerId"
        const val NONE = -1L
        const val CONTENT_MIN = 10
        const val CONTENT_MAX = 2000
    }
}
